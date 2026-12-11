package com.chickenhub.identity.service;

import com.chickenhub.identity.domain.Role;
import com.chickenhub.identity.domain.RoleCode;
import com.chickenhub.identity.domain.User;
import com.chickenhub.identity.domain.UserStatus;
import com.chickenhub.identity.dto.AdminResetPasswordRequest;
import com.chickenhub.identity.dto.UserCreateRequest;
import com.chickenhub.identity.dto.UserResponse;
import com.chickenhub.identity.dto.UserUpdateRequest;
import com.chickenhub.identity.repository.RoleRepository;
import com.chickenhub.identity.repository.UserRepository;
import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.exception.ErrorCode;
import com.chickenhub.shared.pagination.PageResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public UserResponse createUser(UserCreateRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new BaseException(ErrorCode.RESOURCE_ALREADY_EXISTS, "Email này đã được sử dụng: " + email);
        }

        String encodedPassword = passwordEncoder.encode(request.getPassword());
        User user = new User(
                email,
                encodedPassword,
                request.getFullName(),
                request.getPhoneNumber(),
                request.getStoreId()
        );

        for (RoleCode code : request.getRoleCodes()) {
            Role role = roleRepository.findByCode(code)
                    .orElseThrow(() -> new BaseException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy vai trò: " + code));
            user.addRole(role);
        }

        User savedUser = userRepository.save(user);
        log.info("Created new user {} with roles {}", savedUser.getEmail(), savedUser.getRoleCodes());
        return UserResponse.fromEntity(savedUser);
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> getUsers(Pageable pageable) {
        Page<User> users = userRepository.findAll(pageable);
        return PageResponse.of(users.map(UserResponse::fromEntity));
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> getUsersByStore(Long storeId, Pageable pageable) {
        Page<User> users = userRepository.findByStoreId(storeId, pageable);
        return PageResponse.of(users.map(UserResponse::fromEntity));
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND));
        return UserResponse.fromEntity(user);
    }

    @Transactional
    public UserResponse updateStatus(Long id, UserStatus status) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND));
        if (status == UserStatus.ACTIVE) {
            user.activate();
        } else {
            user.deactivate();
        }
        return UserResponse.fromEntity(user);
    }

    @Transactional
    public void resetPassword(Long targetUserId, AdminResetPasswordRequest request, Long actorUserId) {
        User targetUser = userRepository.findById(targetUserId)
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND));

        // Hierarchy Protection: If actor is MANAGER, they cannot reset password of an ADMIN
        if (actorUserId != null) {
            User actor = userRepository.findById(actorUserId).orElse(null);
            if (actor != null && !actor.hasRole(RoleCode.ADMIN) && actor.hasRole(RoleCode.MANAGER)) {
                if (targetUser.hasRole(RoleCode.ADMIN)) {
                    throw new BaseException(ErrorCode.FORBIDDEN, "Quản lý (MANAGER) không có quyền đặt lại mật khẩu cho Quản trị viên (ADMIN)");
                }
            }
        }

        targetUser.changePassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(targetUser);

        log.info("Actor id={} reset password for user {} (id={})", actorUserId, targetUser.getEmail(), targetUser.getId());
    }

    @Transactional
    public UserResponse updateUser(Long id, UserUpdateRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND));
        user.updateProfile(request.getFullName(), request.getPhoneNumber());
        if (request.getStoreId() != null || !user.hasRole(RoleCode.STORE_STAFF)) {
            if (request.getStoreId() != null) {
                user.assignStore(request.getStoreId());
            }
        }
        User saved = userRepository.save(user);
        log.info("Updated user {} (id={})", saved.getEmail(), saved.getId());
        return UserResponse.fromEntity(saved);
    }

    @Transactional
    public UserResponse assignRole(Long id, RoleCode roleCode) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND));
        Role role = roleRepository.findByCode(roleCode)
                .orElseThrow(() -> new BaseException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy vai trò: " + roleCode));
        user.addRole(role);
        User saved = userRepository.save(user);
        log.info("Assigned role {} to user {} (id={})", roleCode, saved.getEmail(), saved.getId());
        return UserResponse.fromEntity(saved);
    }

    @Transactional
    public UserResponse removeRole(Long id, RoleCode roleCode) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND));
        Role role = roleRepository.findByCode(roleCode)
                .orElseThrow(() -> new BaseException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy vai trò: " + roleCode));
        if (user.getRoles().size() <= 1 && user.hasRole(roleCode)) {
            throw new DomainRuleViolationException("Người dùng phải có ít nhất một vai trò trong hệ thống");
        }
        user.removeRole(role);
        User saved = userRepository.save(user);
        log.info("Removed role {} from user {} (id={})", roleCode, saved.getEmail(), saved.getId());
        return UserResponse.fromEntity(saved);
    }
}
