package com.chickenhub.inventory.material.domain;

import com.chickenhub.shared.util.MoneyUtils;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Append-only audit ledger for all Material inventory movements.
 */
@Entity
@Table(name = "material_inventory_movements")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MaterialInventoryMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "material_batch_id", nullable = false)
    private Long materialBatchId;

    @Enumerated(EnumType.STRING)
    @Column(name = "movement_type", nullable = false, length = 30)
    private MaterialMovementType movementType;

    @Column(name = "quantity", nullable = false, precision = 18, scale = 3)
    private BigDecimal quantity;

    @Column(name = "production_plan_id")
    private Long productionPlanId;

    @Column(name = "performed_by", nullable = false)
    private Long performedBy;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt = Instant.now();

    @Column(name = "note", length = 500)
    private String note;

    public MaterialInventoryMovement(Long materialBatchId, MaterialMovementType movementType,
                                     BigDecimal quantity, Long productionPlanId, Long performedBy, String note) {
        this.materialBatchId = materialBatchId;
        this.movementType = movementType;
        this.quantity = MoneyUtils.roundQuantity(quantity);
        this.productionPlanId = productionPlanId;
        this.performedBy = performedBy;
        this.occurredAt = Instant.now();
        this.note = note;
    }
}
