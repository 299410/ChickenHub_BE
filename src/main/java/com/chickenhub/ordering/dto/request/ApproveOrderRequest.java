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
}
