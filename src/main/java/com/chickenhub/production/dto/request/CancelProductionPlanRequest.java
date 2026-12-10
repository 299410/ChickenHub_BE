package com.chickenhub.production.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CancelProductionPlanRequest {

    @NotBlank(message = "Bắt buộc phải nhập lý do hủy kế hoạch sản xuất")
    private String reason;
}
