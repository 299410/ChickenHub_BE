package com.chickenhub.production.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Order Feasibility Summary for Coordinator review (FR-COO-002).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderFeasibilityResponse {
    private Long orderId;
    private String orderNumber;
    private LocalDate requestedDeliveryDate;
    private Long kitchenWarehouseId;
    private boolean overallFeasible;
    private List<ItemFeasibility> items;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ItemFeasibility {
        private Long productId;
        private String productCode;
        private String productName;
        private BigDecimal requestedQuantity;
        private BigDecimal availableUnreservedFg;
        private BigDecimal shortfallToProduce;
        private boolean hasActiveRecipe;
        private BigDecimal dailyCapacityLimit;
        private BigDecimal existingPlannedQuantity;
        private BigDecimal remainingDailyCapacity;
        private boolean feasible;
        private String note;
    }
}
