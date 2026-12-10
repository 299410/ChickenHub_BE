package com.chickenhub.production.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class PlanAllocationRequest {

    @NotNull(message = "storeOrderItemId không được để trống")
    private Long storeOrderItemId;

    @NotNull(message = "allocatedQuantity không được để trống")
    @DecimalMin(value = "0.001", message = "Số lượng phân bổ phải lớn hơn 0")
    private BigDecimal allocatedQuantity;
}
