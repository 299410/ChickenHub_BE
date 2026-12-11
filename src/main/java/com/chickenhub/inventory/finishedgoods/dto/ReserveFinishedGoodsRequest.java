package com.chickenhub.inventory.finishedgoods.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReserveFinishedGoodsRequest {

    @NotNull(message = "Kho bếp không được để trống")
    private Long kitchenWarehouseId;

    @NotNull(message = "Số lượng đặt chỗ không được để trống")
    @DecimalMin(value = "0.001", message = "Số lượng đặt chỗ phải lớn hơn 0")
    private BigDecimal quantity;

    private LocalDate plannedDeliveryDate;
}
