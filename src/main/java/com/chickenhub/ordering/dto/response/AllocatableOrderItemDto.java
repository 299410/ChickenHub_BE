package com.chickenhub.ordering.dto.response;

import com.chickenhub.ordering.domain.StoreOrderStatus;
import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Cross-module read-only projection of an approved/fulfilling StoreOrderItem
 * eligible for ProductionPlan allocation (BR-DEM-01).
 */
@Value
@Builder
public class AllocatableOrderItemDto {
    Long orderId;
    String orderNumber;
    Long storeOrderItemId;
    Long storeId;
    Long productId;
    BigDecimal approvedQuantity;
    BigDecimal unitPriceSnapshot;
    LocalDate requestedDeliveryDate;
    Instant approvedAt;
    StoreOrderStatus orderStatus;
}
