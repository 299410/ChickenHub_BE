package com.chickenhub.identity.service;

import com.chickenhub.identity.domain.User;
import com.chickenhub.identity.dto.AuthResponse;
import com.chickenhub.identity.dto.ChangePasswordRequest;
import com.chickenhub.identity.dto.LoginRequest;
import com.chickenhub.identity.dto.RefreshTokenRequest;
import com.chickenhub.identity.repository.UserRepository;
import com.chickenhub.security.JwtTokenProvider;
import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BaseException(ErrorCode.INVALID_CREDENTIALS));

        if (!user.isActive()) {
            throw new BaseException(ErrorCode.FORBIDDEN, "Tài khoản của bạn đang bị tạm khóa");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BaseException(ErrorCode.INVALID_CREDENTIALS);
        }

        String accessToken = tokenProvider.generateAccessToken(
                user.getId(),
                user.getEmail(),
                user.getStoreId(),
                user.getRoleCodes()
        );

        String refreshToken = tokenProvider.generateRefreshToken(user.getId(), user.getEmail());

        log.info("User {} logged in successfully with roles {}", user.getEmail(), user.getRoleCodes());

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .userId(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .storeId(user.getStoreId())
                .roles(user.getRoleCodes())
                .build();
    }

    @Transactional(readOnly = true)
    public AuthResponse refreshToken(RefreshTokenRequest request) {
        String token = request.getRefreshToken();
        if (!tokenProvider.validateToken(token)) {
            throw new BaseException(ErrorCode.TOKEN_INVALID, "Refresh token không hợp lệ hoặc đã hết hạn");
        }

        Long userId = tokenProvider.extractUserId(token);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND));

        if (!user.isActive()) {
            throw new BaseException(ErrorCode.FORBIDDEN, "Tài khoản đã bị tạm khóa");
        }

        String newAccessToken = tokenProvider.generateAccessToken(
                user.getId(),
                user.getEmail(),
                user.getStoreId(),
                user.getRoleCodes()
        );

        return AuthResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(token)
                .userId(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .storeId(user.getStoreId())
                .roles(user.getRoleCodes())
                .build();
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new DomainRuleViolationException("Mật khẩu xác nhận không khớp");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND));

        if (!user.isActive()) {
            throw new BaseException(ErrorCode.FORBIDDEN, "Tài khoản của bạn đang bị tạm khóa");
        }

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new BaseException(ErrorCode.INVALID_CREDENTIALS, "Mật khẩu hiện tại không chính xác");
        }

        if (passwordEncoder.matches(request.getNewPassword(), user.getPasswordHash())) {
            throw new DomainRuleViolationException("Mật khẩu mới không được trùng với mật khẩu hiện tại");
        }

        user.changePassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        log.info("User {} (id={}) changed password successfully", user.getEmail(), user.getId());
    }
}
