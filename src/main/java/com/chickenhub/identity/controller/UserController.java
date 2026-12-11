package com.chickenhub.identity.controller;

import com.chickenhub.identity.domain.RoleCode;
import com.chickenhub.identity.domain.UserStatus;
import com.chickenhub.identity.dto.AdminResetPasswordRequest;
import com.chickenhub.identity.dto.AssignRoleRequest;
import com.chickenhub.identity.dto.UserCreateRequest;
import com.chickenhub.identity.dto.UserResponse;
import com.chickenhub.identity.dto.UserUpdateRequest;
import com.chickenhub.identity.service.UserService;
import com.chickenhub.security.CurrentUser;
import com.chickenhub.shared.dto.ApiResponse;
import com.chickenhub.shared.pagination.PageRequestDto;
import com.chickenhub.shared.pagination.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "User Management", description = "APIs for Employee & Store Staff Management")
public class UserController {

    private final UserService userService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Tạo mới tài khoản người dùng (Admin only)")
    public ApiResponse<UserResponse> createUser(@Valid @RequestBody UserCreateRequest request) {
        UserResponse response = userService.createUser(request);
        return ApiResponse.success("Tạo tài khoản thành công", response);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'COORDINATOR')")
    @Operation(summary = "Lấy danh sách người dùng phân trang")
    public ApiResponse<PageResponse<UserResponse>> getUsers(@Valid PageRequestDto pageRequest) {
        PageResponse<UserResponse> response = userService.getUsers(pageRequest.toPageable());
        return ApiResponse.success(response);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'COORDINATOR')")
    @Operation(summary = "Xem chi tiết thông tin người dùng")
    public ApiResponse<UserResponse> getUserById(@PathVariable Long id) {
        UserResponse response = userService.getUserById(id);
        return ApiResponse.success(response);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Kích hoạt hoặc khóa tài khoản (Admin only)")
    public ApiResponse<UserResponse> updateStatus(@PathVariable Long id, @RequestParam UserStatus status) {
        UserResponse response = userService.updateStatus(id, status);
        return ApiResponse.success("Cập nhật trạng thái thành công", response);
    }

    @PostMapping("/{id}/reset-password")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Quản trị viên đặt lại mật khẩu cho người dùng (Admin only)")
    public ApiResponse<Void> resetPassword(@PathVariable Long id, @Valid @RequestBody AdminResetPasswordRequest request) {
        Long actorUserId = CurrentUser.getUserId();
        userService.resetPassword(id, request, actorUserId);
        return ApiResponse.success("Đặt lại mật khẩu cho người dùng thành công", null);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Cập nhật thông tin hồ sơ người dùng (Admin only, FR-IAM-003)")
    public ApiResponse<UserResponse> updateUser(@PathVariable Long id, @Valid @RequestBody UserUpdateRequest request) {
        UserResponse response = userService.updateUser(id, request);
        return ApiResponse.success("Cập nhật người dùng thành công", response);
    }

    @PostMapping("/{id}/roles")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Gán thêm vai trò cho người dùng (Admin only, FR-IAM-004)")
    public ApiResponse<UserResponse> assignRole(@PathVariable Long id, @Valid @RequestBody AssignRoleRequest request) {
        UserResponse response = userService.assignRole(id, request.getRoleCode());
        return ApiResponse.success("Gán vai trò thành công", response);
    }

    @DeleteMapping("/{id}/roles/{roleCode}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Gỡ vai trò khỏi người dùng (Admin only, FR-IAM-004)")
    public ApiResponse<UserResponse> removeRole(@PathVariable Long id, @PathVariable RoleCode roleCode) {
        UserResponse response = userService.removeRole(id, roleCode);
        return ApiResponse.success("Gỡ vai trò thành công", response);
    }
}
