package com.chickenhub.shipment.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CancelShipmentRequest {

    @NotBlank(message = "Lý do hủy chuyến hàng là bắt buộc")
    private String reason;
}
