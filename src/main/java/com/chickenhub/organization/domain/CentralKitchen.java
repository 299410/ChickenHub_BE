package com.chickenhub.organization.domain;

import com.chickenhub.shared.auditing.BaseAuditableEntity;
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
        if (name != null) this.name = name.trim();
        if (address != null) this.address = address.trim();
        this.latitude = latitude;
        this.longitude = longitude;
        if (phoneNumber != null) this.phoneNumber = phoneNumber.trim();
    }
}
