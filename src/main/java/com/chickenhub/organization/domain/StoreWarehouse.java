package com.chickenhub.organization.domain;

import com.chickenhub.shared.auditing.BaseAuditableEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "store_warehouses")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StoreWarehouse extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "store_id", nullable = false)
    private Long storeId;

    @Column(name = "warehouse_code", nullable = false, unique = true, length = 50)
    private String warehouseCode;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "ACTIVE";

    public StoreWarehouse(Long storeId, String warehouseCode, String name) {
        this.storeId = storeId;
        this.warehouseCode = warehouseCode.trim().toUpperCase();
        this.name = name.trim();
        this.status = "ACTIVE";
    }
}
