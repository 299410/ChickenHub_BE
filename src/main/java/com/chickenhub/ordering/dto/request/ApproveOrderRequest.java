package com.chickenhub.ordering.dto.request;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApproveOrderRequest {

    /**
     * Optional item-level approved quantities.
     * If omitted or an item is excluded, its approved quantity defaults to its requested quantity.
     */
    @Valid
    private List<ApproveOrderItemRequest> items;

    /**
     * Required by BR-ORD-08 when any item has approvedQuantity < requestedQuantity
     * and the order has not gone through an explicit REVISION_REQUESTED cycle.
     */
    private String adjustmentAgreementNote;
}
