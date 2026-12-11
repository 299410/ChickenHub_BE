package com.chickenhub.production.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DemandAllocationQueueItemResponse {
    private int effectiveRank;
    private Long orderId;
    private String orderNumber;
    private Long storeOrderItemId;
    private Long storeId;
    private Long productId;
    private String productCode;
    private String productName;
    private BigDecimal approvedQuantity;
    private BigDecimal proposedFgAllocation;
    private BigDecimal uncoveredShortfall;
    private LocalDate requestedDeliveryDate;
    private Instant approvedAt;
    private boolean priorityOverridden;
    private Integer overridePriorityRank;
    private String overrideReason;
    private String overrideByEmail;
    private Instant overrideAt;
}
