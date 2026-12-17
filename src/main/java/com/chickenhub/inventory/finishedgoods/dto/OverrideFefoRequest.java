package com.chickenhub.inventory.finishedgoods.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Controlled FEFO override request (OBR-06, FR-FGI-005, FR-FGI-006).
 * Only COORDINATOR / MANAGER may override FEFO; expired or MRSL-ineligible batches remain hard-blocked.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OverrideFefoRequest {

    @NotNull(message = "StoreOrderItem ID không được để trống")
    private Long storeOrderItemId;

    @NotNull(message = "FinishedGoodsBatch ID không được để trống")
    private Long finishedGoodsBatchId;

    @NotNull(message = "Số lượng phong tỏa không được để trống")
    @DecimalMin(value = "0.001", message = "Số lượng phong tỏa phải lớn hơn 0")
    private BigDecimal quantity;

    private LocalDate plannedDeliveryDate;

    @NotBlank(message = "Lý do ghi đè FEFO là bắt buộc (OBR-06)")
    private String reason;
}
