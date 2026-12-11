package com.chickenhub.inventory.store.dto;

import com.chickenhub.inventory.store.domain.StoreInventoryBatch;
import com.chickenhub.inventory.store.domain.StoreInventoryMovement;
import com.chickenhub.inventory.store.domain.StoreMovementType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public class StoreInventoryDto {

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BatchResponse {
        private Long id;
        private Long storeId;
        private Long storeWarehouseId;
        private Long sourceFinishedGoodsBatchId;
        private Long productId;
        private String batchNumber;
        private LocalDate expiryDate;
        private BigDecimal onHandQuantity;
        private Instant createdAt;
        private Instant updatedAt;

        public static BatchResponse fromEntity(StoreInventoryBatch b) {
            return BatchResponse.builder()
                    .id(b.getId())
                    .storeId(b.getStoreId())
                    .storeWarehouseId(b.getStoreWarehouseId())
                    .sourceFinishedGoodsBatchId(b.getSourceFinishedGoodsBatchId())
                    .productId(b.getProductId())
                    .batchNumber(b.getBatchNumber())
                    .expiryDate(b.getExpiryDate())
                    .onHandQuantity(b.getOnHandQuantity())
                    .createdAt(b.getCreatedAt())
                    .updatedAt(b.getUpdatedAt())
                    .build();
        }
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MovementResponse {
        private Long id;
        private Long storeInventoryBatchId;
        private StoreMovementType movementType;
        private BigDecimal quantity;
        private Long receivingItemId;
        private Long discrepancyId;
        private Long performedBy;
        private Instant occurredAt;
        private String note;

        public static MovementResponse fromEntity(StoreInventoryMovement m) {
            return MovementResponse.builder()
                    .id(m.getId())
                    .storeInventoryBatchId(m.getStoreInventoryBatchId())
                    .movementType(m.getMovementType())
                    .quantity(m.getQuantity())
                    .receivingItemId(m.getReceivingItemId())
                    .discrepancyId(m.getDiscrepancyId())
                    .performedBy(m.getPerformedBy())
                    .occurredAt(m.getOccurredAt())
                    .note(m.getNote())
                    .build();
        }
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AdjustmentRequest {
        @NotNull(message = "Loại điều chỉnh không được để trống")
        private StoreMovementType movementType;

        @NotNull(message = "Số lượng điều chỉnh không được để trống")
        @DecimalMin(value = "0.001", message = "Số lượng điều chỉnh phải lớn hơn 0")
        private BigDecimal quantity;

        @NotBlank(message = "Lý do điều chỉnh kho cửa hàng là bắt buộc")
        private String reason;
    }
}
