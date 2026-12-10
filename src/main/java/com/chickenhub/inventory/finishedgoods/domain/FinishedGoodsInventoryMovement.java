package com.chickenhub.inventory.finishedgoods.domain;

import com.chickenhub.shared.util.MoneyUtils;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Append-only audit ledger for Finished Goods inventory movements.
 */
@Entity
@Table(name = "finished_goods_inventory_movements")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class FinishedGoodsInventoryMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "finished_goods_batch_id", nullable = false)
    private Long finishedGoodsBatchId;

    @Enumerated(EnumType.STRING)
    @Column(name = "movement_type", nullable = false, length = 30)
    private FinishedGoodsMovementType movementType;

    @Column(name = "quantity", nullable = false, precision = 18, scale = 3)
    private BigDecimal quantity;

    @Column(name = "shipment_id")
    private Long shipmentId;

    @Column(name = "performed_by", nullable = false)
    private Long performedBy;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt = Instant.now();

    @Column(name = "note", length = 500)
    private String note;

    public FinishedGoodsInventoryMovement(Long finishedGoodsBatchId, FinishedGoodsMovementType movementType,
                                          BigDecimal quantity, Long shipmentId, Long performedBy, String note) {
        this.finishedGoodsBatchId = finishedGoodsBatchId;
        this.movementType = movementType;
        this.quantity = MoneyUtils.roundQuantity(quantity);
        this.shipmentId = shipmentId;
        this.performedBy = performedBy;
        this.occurredAt = Instant.now();
        this.note = note;
    }
}
