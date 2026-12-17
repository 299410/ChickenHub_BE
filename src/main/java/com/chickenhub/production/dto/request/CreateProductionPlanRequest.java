package com.chickenhub.production.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Data
public class CreateProductionPlanRequest {

    @NotNull(message = "kitchenWarehouseId không được để trống")
    private Long kitchenWarehouseId;

    @NotNull(message = "productId không được để trống")
    private Long productId;

    @NotNull(message = "plannedQuantity không được để trống")
    @DecimalMin(value = "0.001", message = "Số lượng kế hoạch phải lớn hơn 0")
    private BigDecimal plannedQuantity;

    @NotNull(message = "plannedDate không được để trống")
    private LocalDate plannedDate;

    /**
     * Optional list of approved/fulfilling StoreOrderItems allocated to this ProductionPlan.
     */
    @Valid
    private List<PlanAllocationRequest> allocations = new ArrayList<>();

    /**
     * Mandatory only when MANAGER explicitly overrides the daily capacity guardrail (OBR-04).
     */
    private String capacityOverrideReason;

    private String note;
}
