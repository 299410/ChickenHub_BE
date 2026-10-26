package com.chickenhub.identity;

import com.chickenhub.identity.domain.Role;
import com.chickenhub.identity.domain.RoleCode;
import com.chickenhub.identity.domain.User;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserDomainTest {

    @Test
    @DisplayName("Tạo user thành công và có thể thêm Role Admin")
    void testCreateUserSuccess() {
        User user = new User("manager@chickenhub.vn", "hashedpass", "Lê Quản Lý", "0909000001", null);
        Role adminRole = new Role(RoleCode.ADMIN, "Admin", "Admin desc");

        user.addRole(adminRole);

        assertTrue(user.hasRole(RoleCode.ADMIN));
        assertTrue(user.isActive());
        assertEquals("manager@chickenhub.vn", user.getEmail());
    }

    @Test
    @DisplayName("Nhân viên cửa hàng (STORE_STAFF) bắt buộc phải có store_id, thiếu sẽ ném DomainRuleViolationException")
    void testStoreStaffRequiresStoreId() {
        User user = new User("staff@chickenhub.vn", "hashedpass", "Phạm Nhân Viên", "0909000002", null);
        Role storeStaffRole = new Role(RoleCode.STORE_STAFF, "Store Staff", "Store staff desc");

        assertThrows(DomainRuleViolationException.class, () -> user.addRole(storeStaffRole));

        // Khi đã gán storeId thì gán role thành công
        user.assignStore(10L);
        assertDoesNotThrow(() -> user.addRole(storeStaffRole));
        assertTrue(user.hasRole(RoleCode.STORE_STAFF));
    }
}
