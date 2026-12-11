package com.chickenhub.inventory.finishedgoods.dto;

import com.chickenhub.inventory.finishedgoods.domain.FinishedGoodsInventoryMovement;
import com.chickenhub.inventory.finishedgoods.domain.FinishedGoodsMovementType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FinishedGoodsMovementResponse {
    private Long id;
    private Long finishedGoodsBatchId;
    private FinishedGoodsMovementType movementType;
    private BigDecimal quantity;
    private Long shipmentId;
    private Long performedBy;
    private Instant occurredAt;
    private String note;

    public static FinishedGoodsMovementResponse fromEntity(FinishedGoodsInventoryMovement m) {
        return FinishedGoodsMovementResponse.builder()
                .id(m.getId())
                .finishedGoodsBatchId(m.getFinishedGoodsBatchId())
                .movementType(m.getMovementType())
                .quantity(m.getQuantity())
                .shipmentId(m.getShipmentId())
                .performedBy(m.getPerformedBy())
                .occurredAt(m.getOccurredAt())
                .note(m.getNote())
                .build();
    }
}
