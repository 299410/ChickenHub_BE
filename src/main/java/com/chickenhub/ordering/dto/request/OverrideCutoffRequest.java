package com.chickenhub.ordering.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Coordinator/Manager request to override order cut-off policy with mandatory audit reason (OBR-02, BR-ORD-11).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OverrideCutoffRequest {

    @NotNull(message = "Ngày giao hàng mong muốn không được để trống")
    private LocalDate requestedDeliveryDate;

    @NotBlank(message = "Lý do ghi đè giờ chốt đơn (cut-off override) là bắt buộc")
    private String reason;
}
