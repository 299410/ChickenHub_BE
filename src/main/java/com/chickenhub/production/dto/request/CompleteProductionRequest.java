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
public class CompleteProductionRequest {

    @NotNull(message = "actualQuantity không được để trống")
    @DecimalMin(value = "0.001", message = "Sản lượng thực tế phải lớn hơn 0")
    private BigDecimal actualQuantity;

    /**
     * Optional production date for the resulting FinishedGoodsBatch (defaults to today).
     */
    private LocalDate productionDate;

    /**
     * Optional actual material consumptions for variance reconciliation (BR-MAT-04).
     */
    @Valid
    private List<MaterialConsumptionRequest> actualMaterialConsumptions = new ArrayList<>();
}
