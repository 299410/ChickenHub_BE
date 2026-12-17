package com.chickenhub.organization.domain;

import com.chickenhub.shared.auditing.BaseAuditableEntity;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "franchise_stores")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class FranchiseStore extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "store_code", nullable = false, unique = true, length = 50)
    private String storeCode;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "address", nullable = false, length = 255)
    private String address;

    @Column(name = "phone_number", length = 30)
    private String phoneNumber;

    @Column(name = "email", length = 150)
    private String email;

    @Column(name = "latitude")
    private Double latitude;

    @Column(name = "longitude")
    private Double longitude;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "ACTIVE";

    public FranchiseStore(String storeCode, String name, String address, String phoneNumber, String email, Double latitude, Double longitude) {
        this.storeCode = storeCode.trim().toUpperCase();
        this.name = name.trim();
        this.address = address.trim();
        this.phoneNumber = phoneNumber;
        this.email = email != null ? email.trim().toLowerCase() : null;
        this.latitude = latitude;
        this.longitude = longitude;
        this.status = "ACTIVE";
    }

    public void updateInfo(String name, String address, String phoneNumber, String email, Double latitude, Double longitude) {
        if (name != null) {
            String trimmedName = name.trim();
            if (trimmedName.isEmpty()) {
                throw new DomainRuleViolationException("Tên cửa hàng không được để trống");
            }
            this.name = trimmedName;
        }
        if (address != null) {
            String trimmedAddress = address.trim();
            if (trimmedAddress.isEmpty()) {
                throw new DomainRuleViolationException("Địa chỉ cửa hàng không được để trống");
            }
            this.address = trimmedAddress;
        }
        if (phoneNumber != null) {
            String trimmedPhone = phoneNumber.trim();
            this.phoneNumber = trimmedPhone.isEmpty() ? null : trimmedPhone;
        }
        if (email != null) {
            String trimmedEmail = email.trim().toLowerCase();
            this.email = trimmedEmail.isEmpty() ? null : trimmedEmail;
        }
        if (latitude != null) {
            if (latitude < -90.0 || latitude > 90.0) {
                throw new DomainRuleViolationException("Vĩ độ phải nằm trong khoảng [-90, 90]");
            }
            this.latitude = latitude;
        }
        if (longitude != null) {
            if (longitude < -180.0 || longitude > 180.0) {
                throw new DomainRuleViolationException("Kinh độ phải nằm trong khoảng [-180, 180]");
            }
            this.longitude = longitude;
        }
    }

    public void updateStatus(String status) {
        if (status == null || status.trim().isEmpty()) {
            throw new DomainRuleViolationException("Trạng thái cửa hàng không được để trống");
        }
        String normalized = status.trim().toUpperCase();
        if (!"ACTIVE".equals(normalized) && !"INACTIVE".equals(normalized)) {
            throw new DomainRuleViolationException("Trạng thái cửa hàng chỉ chấp nhận ACTIVE hoặc INACTIVE");
        }
        this.status = normalized;
    }
}
