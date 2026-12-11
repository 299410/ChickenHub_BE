package com.chickenhub.identity.controller;

import com.chickenhub.identity.dto.AuthResponse;
import com.chickenhub.identity.dto.ChangePasswordRequest;
import com.chickenhub.identity.dto.LoginRequest;
import com.chickenhub.identity.dto.RefreshTokenRequest;
import com.chickenhub.identity.dto.UserResponse;
import com.chickenhub.identity.service.AuthService;
import com.chickenhub.identity.service.UserService;
import com.chickenhub.security.CurrentUser;
import com.chickenhub.shared.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "APIs for User Authentication & Token Refresh")
public class AuthController {

    private final AuthService authService;
    private final UserService userService;

    @PostMapping("/login")
    @Operation(summary = "Đăng nhập hệ thống bằng Email và Mật khẩu")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ApiResponse.success("Đăng nhập thành công", response);
    }

    @PostMapping("/refresh")
    @Operation(summary = "Cấp mới Access Token bằng Refresh Token")
    public ApiResponse<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        AuthResponse response = authService.refreshToken(request);
        return ApiResponse.success("Làm mới token thành công", response);
    }

    @GetMapping("/me")
    @Operation(summary = "Lấy thông tin tài khoản hiện tại đang đăng nhập")
    public ApiResponse<UserResponse> getCurrentUser() {
        Long userId = CurrentUser.getUserId();
        UserResponse response = userService.getUserById(userId);
        return ApiResponse.success(response);
    }

    @PostMapping("/change-password")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Người dùng tự thay đổi mật khẩu của chính mình")
    public ApiResponse<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        Long userId = CurrentUser.getUserId();
        authService.changePassword(userId, request);
        return ApiResponse.success("Đổi mật khẩu thành công", null);
    }

    @PostMapping("/logout")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Đăng xuất khỏi phiên làm việc hiện tại")
    public ApiResponse<Void> logout() {
        return ApiResponse.success("Đăng xuất thành công", null);
    }
}
