package com.chickenhub.production.dto.response;

import com.chickenhub.production.domain.ProductionPlanAllocation;
import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;

@Value
@Builder
public class ProductionPlanAllocationResponse {
    Long id;
    Long storeOrderItemId;
    BigDecimal allocatedQuantity;

    public static ProductionPlanAllocationResponse fromEntity(ProductionPlanAllocation allocation) {
        return ProductionPlanAllocationResponse.builder()
                .id(allocation.getId())
                .storeOrderItemId(allocation.getStoreOrderItemId())
                .allocatedQuantity(allocation.getAllocatedQuantity())
                .build();
    }
}
