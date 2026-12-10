package com.chickenhub.inventory.finishedgoods.dto;

import com.chickenhub.inventory.finishedgoods.domain.FinishedGoodsBatch;
import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Value
@Builder
public class FinishedGoodsBatchResponse {
    Long id;
    Long kitchenWarehouseId;
    Long productionPlanId;
    Long productId;
    String batchNumber;
    LocalDate productionDate;
    LocalDate expiryDate;
    BigDecimal producedQuantity;
    BigDecimal onHandQuantity;
    BigDecimal reservedQuantity;
    BigDecimal availableQuantity;
    Instant createdAt;

    public static FinishedGoodsBatchResponse fromEntity(FinishedGoodsBatch batch) {
        return FinishedGoodsBatchResponse.builder()
                .id(batch.getId())
                .kitchenWarehouseId(batch.getKitchenWarehouseId())
                .productionPlanId(batch.getProductionPlanId())
                .productId(batch.getProductId())
                .batchNumber(batch.getBatchNumber())
                .productionDate(batch.getProductionDate())
                .expiryDate(batch.getExpiryDate())
                .producedQuantity(batch.getProducedQuantity())
                .onHandQuantity(batch.getOnHandQuantity())
                .reservedQuantity(batch.getReservedQuantity())
                .availableQuantity(batch.getAvailableQuantity())
                .createdAt(batch.getCreatedAt())
                .build();
    }
}
