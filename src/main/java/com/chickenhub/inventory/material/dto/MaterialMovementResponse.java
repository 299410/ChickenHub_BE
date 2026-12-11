package com.chickenhub.inventory.material.dto;

import com.chickenhub.inventory.material.domain.MaterialInventoryMovement;
import com.chickenhub.inventory.material.domain.MaterialMovementType;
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
public class MaterialMovementResponse {
    private Long id;
    private Long materialBatchId;
    private MaterialMovementType movementType;
    private BigDecimal quantity;
    private Long productionPlanId;
    private Long performedBy;
    private Instant occurredAt;
    private String note;

    public static MaterialMovementResponse fromEntity(MaterialInventoryMovement m) {
        return MaterialMovementResponse.builder()
                .id(m.getId())
                .materialBatchId(m.getMaterialBatchId())
                .movementType(m.getMovementType())
                .quantity(m.getQuantity())
                .productionPlanId(m.getProductionPlanId())
                .performedBy(m.getPerformedBy())
                .occurredAt(m.getOccurredAt())
                .note(m.getNote())
                .build();
    }
}
