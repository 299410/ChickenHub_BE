package com.chickenhub.catalog.domain;

import com.chickenhub.shared.auditing.BaseAuditableEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "materials")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Material extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "material_code", nullable = false, unique = true, length = 50)
    private String materialCode;

    @Column(name = "uom_id", nullable = false)
    private Long uomId;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "ACTIVE";

    public Material(String materialCode, Long uomId, String name) {
        this.materialCode = materialCode.trim().toUpperCase();
        this.uomId = uomId;
        this.name = name.trim();
        this.status = "ACTIVE";
    }

    public void updateInfo(String name, Long uomId) {
        if (name != null && !name.isBlank()) this.name = name.trim();
        if (uomId != null) this.uomId = uomId;
    }

    public void updateStatus(String status) {
        if ("ACTIVE".equalsIgnoreCase(status) || "INACTIVE".equalsIgnoreCase(status)) {
            this.status = status.toUpperCase();
        }
    }
}
