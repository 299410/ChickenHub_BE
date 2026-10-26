package com.chickenhub.organization.domain;

import com.chickenhub.shared.auditing.BaseAuditableEntity;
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
        if (name != null) this.name = name.trim();
        if (address != null) this.address = address.trim();
        if (phoneNumber != null) this.phoneNumber = phoneNumber.trim();
        if (email != null) this.email = email.trim().toLowerCase();
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public void updateStatus(String status) {
        this.status = status;
    }
}
