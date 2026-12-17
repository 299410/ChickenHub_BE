package com.chickenhub.security;

import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.ErrorCode;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

/**
 * Utility helper to extract current authenticated user identity and context.
 */
public final class CurrentUser {

    private CurrentUser() {
        // utility class
    }

    public static Optional<CustomUserDetails> get() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof CustomUserDetails userDetails) {
            return Optional.of(userDetails);
        }
        return Optional.empty();
    }

    public static CustomUserDetails getRequired() {
        return get().orElseThrow(() -> new BaseException(ErrorCode.UNAUTHORIZED, "Yêu cầu đăng nhập"));
    }

    public static Long getUserId() {
        return getRequired().getUserId();
    }

    public static String getEmail() {
        return getRequired().getEmail();
    }

    public static Optional<Long> getStoreId() {
        return Optional.ofNullable(getRequired().getStoreId());
    }

    public static boolean hasRole(String roleCode) {
        String roleWithPrefix = roleCode.startsWith("ROLE_") ? roleCode : "ROLE_" + roleCode;
        return get().map(user -> user.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equalsIgnoreCase(roleWithPrefix)))
                .orElse(false);
    }

    public static boolean isStoreStaff() {
        return hasRole("STORE_STAFF");
    }

    public static boolean isKitchenStaff() {
        return hasRole("KITCHEN_STAFF");
    }

    public static boolean isCoordinator() {
        return hasRole("COORDINATOR");
    }

    public static boolean isAdminOrManager() {
        return hasRole("ADMIN") || hasRole("MANAGER");
    }
}
