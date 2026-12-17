package com.chickenhub.inventory.store.domain;

import com.chickenhub.shared.util.MoneyUtils;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Append-only audit ledger for Store Inventory movements (BR-SINV-03).
 */
@Entity
@Table(name = "store_inventory_movements")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StoreInventoryMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "store_inventory_batch_id", nullable = false)
    private Long storeInventoryBatchId;

    @Enumerated(EnumType.STRING)
    @Column(name = "movement_type", nullable = false, length = 30)
    private StoreMovementType movementType;

    @Column(name = "quantity", nullable = false, precision = 18, scale = 3)
    private BigDecimal quantity;

    @Column(name = "receiving_item_id")
    private Long receivingItemId;

    @Column(name = "discrepancy_id")
    private Long discrepancyId;

    @Column(name = "performed_by", nullable = false)
    private Long performedBy;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt = Instant.now();

    @Column(name = "note", length = 500)
    private String note;

    public StoreInventoryMovement(Long storeInventoryBatchId, StoreMovementType movementType, BigDecimal quantity,
                                  Long receivingItemId, Long discrepancyId, Long performedBy, String note) {
        this.storeInventoryBatchId = storeInventoryBatchId;
        this.movementType = movementType;
        this.quantity = MoneyUtils.roundQuantity(quantity);
        this.receivingItemId = receivingItemId;
        this.discrepancyId = discrepancyId;
        this.performedBy = performedBy;
        this.occurredAt = Instant.now();
        this.note = note;
    }
}
