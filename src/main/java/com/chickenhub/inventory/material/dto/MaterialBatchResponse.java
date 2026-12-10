package com.chickenhub.inventory.material.dto;

import com.chickenhub.inventory.material.domain.MaterialBatch;
import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Value
@Builder
public class MaterialBatchResponse {
    Long id;
    Long kitchenWarehouseId;
    Long materialId;
    String batchNumber;
    LocalDate receivedDate;
    LocalDate expiryDate;
    BigDecimal receivedQuantity;
    BigDecimal onHandQuantity;
    BigDecimal reservedQuantity;
    BigDecimal availableQuantity;
    Instant createdAt;

    public static MaterialBatchResponse fromEntity(MaterialBatch batch) {
        return MaterialBatchResponse.builder()
                .id(batch.getId())
                .kitchenWarehouseId(batch.getKitchenWarehouseId())
                .materialId(batch.getMaterialId())
                .batchNumber(batch.getBatchNumber())
                .receivedDate(batch.getReceivedDate())
                .expiryDate(batch.getExpiryDate())
                .receivedQuantity(batch.getReceivedQuantity())
                .onHandQuantity(batch.getOnHandQuantity())
                .reservedQuantity(batch.getReservedQuantity())
                .availableQuantity(batch.getAvailableQuantity())
                .createdAt(batch.getCreatedAt())
                .build();
    }
}
