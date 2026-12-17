package com.chickenhub.organization.domain;

import com.chickenhub.shared.auditing.BaseAuditableEntity;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "central_kitchens")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CentralKitchen extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "kitchen_code", nullable = false, unique = true, length = 50)
    private String kitchenCode;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "address", nullable = false, length = 255)
    private String address;

    @Column(name = "latitude")
    private Double latitude;

    @Column(name = "longitude")
    private Double longitude;

    @Column(name = "phone_number", length = 30)
    private String phoneNumber;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "ACTIVE";

    public CentralKitchen(String kitchenCode, String name, String address, Double latitude, Double longitude, String phoneNumber) {
        this.kitchenCode = kitchenCode.trim().toUpperCase();
        this.name = name.trim();
        this.address = address.trim();
        this.latitude = latitude;
        this.longitude = longitude;
        this.phoneNumber = phoneNumber;
        this.status = "ACTIVE";
    }

    public void updateInfo(String name, String address, Double latitude, Double longitude, String phoneNumber) {
        if (name != null) {
            String trimmedName = name.trim();
            if (trimmedName.isEmpty()) {
                throw new DomainRuleViolationException("Tên bếp không được để trống");
            }
            this.name = trimmedName;
        }
        if (address != null) {
            String trimmedAddress = address.trim();
            if (trimmedAddress.isEmpty()) {
                throw new DomainRuleViolationException("Địa chỉ bếp không được để trống");
            }
            this.address = trimmedAddress;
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
        if (phoneNumber != null) {
            String trimmedPhone = phoneNumber.trim();
            this.phoneNumber = trimmedPhone.isEmpty() ? null : trimmedPhone;
        }
    }

    public void updateStatus(String newStatus) {
        if (newStatus == null || newStatus.trim().isEmpty()) {
            throw new DomainRuleViolationException("Trạng thái bếp không được để trống");
        }
        String normalized = newStatus.trim().toUpperCase();
        if (!"ACTIVE".equals(normalized) && !"INACTIVE".equals(normalized)) {
            throw new DomainRuleViolationException("Trạng thái bếp chỉ chấp nhận ACTIVE hoặc INACTIVE");
        }
        this.status = normalized;
    }
}
