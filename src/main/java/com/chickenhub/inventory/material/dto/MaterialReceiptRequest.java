package com.chickenhub.inventory.material.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class MaterialReceiptRequest {

    @NotNull(message = "kitchenWarehouseId không được để trống")
    private Long kitchenWarehouseId;

    @NotNull(message = "materialId không được để trống")
    private Long materialId;

    @NotBlank(message = "batchNumber không được để trống")
    private String batchNumber;

    @NotNull(message = "receivedDate không được để trống")
    private LocalDate receivedDate;

    @NotNull(message = "expiryDate không được để trống")
    private LocalDate expiryDate;

    @NotNull(message = "receivedQuantity không được để trống")
    @DecimalMin(value = "0.001", message = "Số lượng nhập phải lớn hơn 0")
    private BigDecimal receivedQuantity;

    private String note;
}
