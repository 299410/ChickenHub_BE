package com.chickenhub.organization.domain;

import com.chickenhub.shared.auditing.BaseAuditableEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "kitchen_warehouses")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class KitchenWarehouse extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "central_kitchen_id", nullable = false)
    private Long centralKitchenId;

    @Column(name = "warehouse_code", nullable = false, unique = true, length = 50)
    private String warehouseCode;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "ACTIVE";

    public KitchenWarehouse(Long centralKitchenId, String warehouseCode, String name) {
        this.centralKitchenId = centralKitchenId;
        this.warehouseCode = warehouseCode.trim().toUpperCase();
        this.name = name.trim();
        this.status = "ACTIVE";
    }
}
