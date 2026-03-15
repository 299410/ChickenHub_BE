package com.swp.ckms.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KitchenInventorySummaryResponse {
    private String itemName;
    private BigDecimal totalQuantity;
    private String unit;
    private String itemType; // "MATERIAL" or "PRODUCT"
}
