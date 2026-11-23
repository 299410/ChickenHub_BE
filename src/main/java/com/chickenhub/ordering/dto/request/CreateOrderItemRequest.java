package com.chickenhub.ordering.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateOrderItemRequest {

    @NotNull(message = "Product ID is required")
    private Long productId;

    @NotNull(message = "UoM ID is required")
    private Long uomId;

    @NotNull(message = "Requested quantity is required")
    @DecimalMin(value = "0.001", message = "Requested quantity must be greater than zero")
    private BigDecimal requestedQuantity;
}
