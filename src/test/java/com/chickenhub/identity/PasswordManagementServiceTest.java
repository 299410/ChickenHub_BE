package com.chickenhub.identity;

import com.chickenhub.identity.domain.Role;
import com.chickenhub.identity.domain.RoleCode;
import com.chickenhub.identity.domain.User;
import com.chickenhub.identity.dto.AdminResetPasswordRequest;
import com.chickenhub.identity.dto.ChangePasswordRequest;
import com.chickenhub.identity.repository.RoleRepository;
import com.chickenhub.identity.repository.UserRepository;
import com.chickenhub.identity.service.AuthService;
import com.chickenhub.identity.service.UserService;
import com.chickenhub.security.JwtTokenProvider;
import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PasswordManagementServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenProvider tokenProvider;

    private AuthService authService;
    private UserService userService;

    private User sampleUser;
    private User adminUser;
    private User managerUser;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, passwordEncoder, tokenProvider);
        userService = new UserService(userRepository, roleRepository, passwordEncoder);

        sampleUser = new User("staff@chickenhub.vn", "$2a$10$oldHash", "Staff A", "0909000111", 1L);
        Role staffRole = new Role(RoleCode.STORE_STAFF, "Store Staff", "");
        sampleUser.addRole(staffRole);

        adminUser = new User("admin@chickenhub.vn", "$2a$10$adminHash", "Super Admin", "0909000222", null);
        adminUser.addRole(new Role(RoleCode.ADMIN, "Admin", ""));

        managerUser = new User("manager@chickenhub.vn", "$2a$10$managerHash", "Manager B", "0909000333", null);
        managerUser.addRole(new Role(RoleCode.MANAGER, "Manager", ""));
    }

    @Test
    @DisplayName("Đổi mật khẩu thành công khi cung cấp đúng mật khẩu cũ và xác nhận khớp")
    void testChangePasswordSuccess() {
        ChangePasswordRequest request = ChangePasswordRequest.builder()
                .currentPassword("OldPass@123")
                .newPassword("NewPass@456")
                .confirmPassword("NewPass@456")
                .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(sampleUser));
        when(passwordEncoder.matches("OldPass@123", "$2a$10$oldHash")).thenReturn(true);
        when(passwordEncoder.matches("NewPass@456", "$2a$10$oldHash")).thenReturn(false);
        when(passwordEncoder.encode("NewPass@456")).thenReturn("$2a$10$newHash");

        authService.changePassword(1L, request);

        assertEquals("$2a$10$newHash", sampleUser.getPasswordHash());
        verify(userRepository, times(1)).save(sampleUser);
    }

    @Test
    @DisplayName("Đổi mật khẩu thất bại khi xác nhận mật khẩu không khớp")
    void testChangePasswordMismatchConfirm() {
        ChangePasswordRequest request = ChangePasswordRequest.builder()
                .currentPassword("OldPass@123")
                .newPassword("NewPass@456")
                .confirmPassword("DifferentPass@789")
                .build();

        assertThrows(DomainRuleViolationException.class, () -> authService.changePassword(1L, request));
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Đổi mật khẩu thất bại khi nhập sai mật khẩu hiện tại")
    void testChangePasswordIncorrectCurrentPassword() {
        ChangePasswordRequest request = ChangePasswordRequest.builder()
                .currentPassword("WrongPassword")
                .newPassword("NewPass@456")
                .confirmPassword("NewPass@456")
                .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(sampleUser));
        when(passwordEncoder.matches("WrongPassword", "$2a$10$oldHash")).thenReturn(false);

        BaseException ex = assertThrows(BaseException.class, () -> authService.changePassword(1L, request));
        assertEquals(ErrorCode.INVALID_CREDENTIALS, ex.getErrorCode());
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Đổi mật khẩu thất bại khi mật khẩu mới trùng với mật khẩu cũ")
    void testChangePasswordNewSameAsOld() {
        ChangePasswordRequest request = ChangePasswordRequest.builder()
                .currentPassword("OldPass@123")
                .newPassword("OldPass@123")
                .confirmPassword("OldPass@123")
                .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(sampleUser));
        when(passwordEncoder.matches("OldPass@123", "$2a$10$oldHash")).thenReturn(true);

        assertThrows(DomainRuleViolationException.class, () -> authService.changePassword(1L, request));
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Admin đặt lại mật khẩu cho nhân viên thành công")
    void testAdminResetPasswordSuccess() {
        AdminResetPasswordRequest request = AdminResetPasswordRequest.builder()
                .newPassword("ResetPass@123")
                .build();

        when(userRepository.findById(10L)).thenReturn(Optional.of(sampleUser));
        when(passwordEncoder.encode("ResetPass@123")).thenReturn("$2a$10$resetHash");

        userService.resetPassword(10L, request, 99L); // actor 99

        assertEquals("$2a$10$resetHash", sampleUser.getPasswordHash());
        verify(userRepository, times(1)).save(sampleUser);
    }

    @Test
    @DisplayName("Hierarchy protection: Manager không có quyền reset mật khẩu của Admin")
    void testManagerCannotResetAdminPassword() {
        AdminResetPasswordRequest request = AdminResetPasswordRequest.builder()
                .newPassword("HackAdminPass@123")
                .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(adminUser)); // target is admin
        when(userRepository.findById(2L)).thenReturn(Optional.of(managerUser)); // actor is manager

        BaseException ex = assertThrows(BaseException.class, () -> userService.resetPassword(1L, request, 2L));
        assertEquals(ErrorCode.FORBIDDEN, ex.getErrorCode());
        verify(userRepository, never()).save(any());
    }
}
