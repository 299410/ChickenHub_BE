package com.chickenhub.identity.service;

import com.chickenhub.identity.domain.Role;
import com.chickenhub.identity.domain.RoleCode;
import com.chickenhub.identity.domain.User;
import com.chickenhub.identity.domain.UserStatus;
import com.chickenhub.identity.dto.UserCreateRequest;
import com.chickenhub.identity.dto.UserResponse;
import com.chickenhub.identity.repository.RoleRepository;
import com.chickenhub.identity.repository.UserRepository;
import com.chickenhub.shared.exception.BaseException;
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
}
