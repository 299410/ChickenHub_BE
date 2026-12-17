package com.chickenhub.production.dto.response;

import com.chickenhub.production.domain.ProductionPlan;
import com.chickenhub.production.domain.ProductionPlanStatus;
import com.chickenhub.production.service.port.FinishedGoodsInventoryPort;
import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Value
@Builder
public class ProductionPlanResponse {
    Long id;
    String planNumber;
    Long kitchenWarehouseId;
    Long productId;
    Long recipeId;
    int recipeVersionSnapshot;
    BigDecimal plannedQuantity;
    BigDecimal actualQuantity;
    LocalDate plannedDate;
    ProductionPlanStatus status;
    boolean materialsReserved;
    Instant reservedAt;
    boolean capacityOverridden;
    String capacityOverrideReason;
    Long createdByUserId;
    Instant startedAt;
    Instant completedAt;
    Instant cancelledAt;
    String cancellationReason;
    String note;
    Long version;
    Instant createdAt;
    Instant updatedAt;
    List<ProductionPlanAllocationResponse> allocations;
    List<MaterialRequirementResponse> materialRequirements;
    FinishedGoodsInventoryPort.CreatedFinishedGoodsBatch createdFinishedGoodsBatch;

    public static ProductionPlanResponse fromEntity(ProductionPlan plan) {
        return fromEntity(plan, null);
    }

    public static ProductionPlanResponse fromEntity(
            ProductionPlan plan,
            FinishedGoodsInventoryPort.CreatedFinishedGoodsBatch createdBatch) {
        return ProductionPlanResponse.builder()
                .id(plan.getId())
                .planNumber(plan.getPlanNumber())
                .kitchenWarehouseId(plan.getKitchenWarehouseId())
                .productId(plan.getProductId())
                .recipeId(plan.getRecipeId())
                .recipeVersionSnapshot(plan.getRecipeVersionSnapshot())
                .plannedQuantity(plan.getPlannedQuantity())
                .actualQuantity(plan.getActualQuantity())
                .plannedDate(plan.getPlannedDate())
                .status(plan.getStatus())
                .materialsReserved(plan.isMaterialsReserved())
                .reservedAt(plan.getReservedAt())
                .capacityOverridden(plan.isCapacityOverridden())
                .capacityOverrideReason(plan.getCapacityOverrideReason())
                .createdByUserId(plan.getCreatedByUserId())
                .startedAt(plan.getStartedAt())
                .completedAt(plan.getCompletedAt())
                .cancelledAt(plan.getCancelledAt())
                .cancellationReason(plan.getCancellationReason())
                .note(plan.getNote())
                .version(plan.getVersion())
                .createdAt(plan.getCreatedAt())
                .updatedAt(plan.getUpdatedAt())
                .allocations(plan.getAllocations().stream()
                        .map(ProductionPlanAllocationResponse::fromEntity)
                        .toList())
                .materialRequirements(plan.getMaterialRequirements().stream()
                        .map(MaterialRequirementResponse::fromEntity)
                        .toList())
                .createdFinishedGoodsBatch(createdBatch)
                .build();
    }
}
