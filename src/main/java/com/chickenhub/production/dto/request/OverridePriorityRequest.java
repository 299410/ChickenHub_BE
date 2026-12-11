package com.chickenhub.production.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OverridePriorityRequest {

    @NotNull(message = "StoreOrderItem ID không được để trống")
    private Long storeOrderItemId;

    @Min(value = 1, message = "Thứ tự ưu tiên phải >= 1")
    private int priorityRank;

    @NotBlank(message = "Lý do ghi đè thứ tự ưu tiên là bắt buộc (OBR-01)")
    private String reason;
}
