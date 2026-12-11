package com.chickenhub.production.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Suggested Net Production Requirement DTO per OBR-03 & BR-PRD-06:
 * Net Production Requirement = max(0, Uncovered Approved Demand + Target Safety Stock - Available Unreserved FG).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SuggestedProductionRequirementResponse {
    private LocalDate deliveryDate;
    private Long kitchenWarehouseId;
    private Long productId;
    private String productCode;
    private String productName;
    private String uomCode;
    private BigDecimal confirmedDemand;
    private BigDecimal existingPlannedQuantity;
    private BigDecimal uncoveredApprovedDemand;
    private BigDecimal targetSafetyStock;
    private BigDecimal availableUnreservedFg;
    private BigDecimal suggestedNetProductionRequirement;
    private BigDecimal dailyCapacityLimit;
}
