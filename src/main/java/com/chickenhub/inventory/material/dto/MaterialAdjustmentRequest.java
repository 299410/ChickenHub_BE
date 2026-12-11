package com.chickenhub.inventory.material.dto;

import com.chickenhub.inventory.material.domain.MaterialMovementType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MaterialAdjustmentRequest {

    @NotNull(message = "Loại điều chỉnh (ADJUSTMENT_IN, ADJUSTMENT_OUT, DISPOSAL) không được để trống")
    private MaterialMovementType movementType;

    @NotNull(message = "Số lượng điều chỉnh không được để trống")
    @DecimalMin(value = "0.001", message = "Số lượng điều chỉnh phải lớn hơn 0")
    private BigDecimal quantity;

    @NotBlank(message = "Lý do điều chỉnh/hủy tồn kho là bắt buộc")
    private String reason;
}
