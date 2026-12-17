package com.chickenhub.ordering.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StoreOrderItemResponse {

    private Long id;
    private Long productId;
    private String productCode;
    private String productName;
    private Long uomId;
    private String uomCode;
    private BigDecimal requestedQuantity;
    private BigDecimal approvedQuantity;
    private BigDecimal unitPriceSnapshot;
    private BigDecimal lineTotal;
    private Instant createdAt;
    private Instant updatedAt;
}
