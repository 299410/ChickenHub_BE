package com.chickenhub.identity.domain;

import com.chickenhub.shared.auditing.BaseAuditableEntity;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * User aggregate root representing system actors.
 * Implements strict domain encapsulation without public setters.
 */
@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "email", nullable = false, unique = true, length = 150)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Column(name = "phone_number", length = 30)
    private String phoneNumber;

    @Column(name = "store_id")
    private Long storeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private UserStatus status = UserStatus.ACTIVE;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    private Set<Role> roles = new HashSet<>();

    public User(String email, String passwordHash, String fullName, String phoneNumber, Long storeId) {
        if (email == null || email.isBlank()) {
            throw new DomainRuleViolationException("Email không được để trống");
        }
        this.email = email.trim().toLowerCase();
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.phoneNumber = phoneNumber;
        this.storeId = storeId;
        this.status = UserStatus.ACTIVE;
    }

    public void addRole(Role role) {
        if (role != null) {
            this.roles.add(role);
            validateStoreAssignment();
        }
    }

    public void removeRole(Role role) {
        if (role != null) {
            this.roles.remove(role);
        }
    }

    public void assignStore(Long storeId) {
        this.storeId = storeId;
        validateStoreAssignment();
    }

    public void changePassword(String newPasswordHash) {
        if (newPasswordHash == null || newPasswordHash.isBlank()) {
            throw new DomainRuleViolationException("Mật khẩu mới không hợp lệ");
        }
        this.passwordHash = newPasswordHash;
    }

    public void updateProfile(String fullName, String phoneNumber) {
        if (fullName != null && !fullName.isBlank()) {
            this.fullName = fullName.trim();
        }
        if (phoneNumber != null) {
            this.phoneNumber = phoneNumber.trim();
        }
    }

    public void activate() {
        this.status = UserStatus.ACTIVE;
    }

    public void deactivate() {
        this.status = UserStatus.INACTIVE;
    }

    public boolean isActive() {
        return this.status == UserStatus.ACTIVE;
    }

    public boolean hasRole(RoleCode roleCode) {
        return roles.stream().anyMatch(r -> r.getCode() == roleCode);
    }

    public List<String> getRoleCodes() {
        return roles.stream()
                .map(r -> r.getCode().name())
                .collect(Collectors.toList());
    }

    private void validateStoreAssignment() {
        if (hasRole(RoleCode.STORE_STAFF) && this.storeId == null) {
            throw new DomainRuleViolationException("Nhân viên cửa hàng (STORE_STAFF) bắt buộc phải được gán vào một Cửa hàng cụ thể");
        }
    }
}
