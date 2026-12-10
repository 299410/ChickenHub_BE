package com.chickenhub.production.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class MaterialConsumptionRequest {

    @NotNull(message = "materialId không được để trống")
    private Long materialId;

    @NotNull(message = "actualConsumedQuantity không được để trống")
    @DecimalMin(value = "0.000", message = "Số lượng tiêu hao thực tế không được âm")
    private BigDecimal actualConsumedQuantity;
}
