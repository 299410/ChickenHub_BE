package com.chickenhub.ordering.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateStoreOrderRequest {

    @NotNull(message = "Requested delivery date is required")
    @FutureOrPresent(message = "Requested delivery date cannot be in the past")
    private LocalDate requestedDeliveryDate;

    private String note;

    @NotEmpty(message = "Order must have at least one line item")
    @Valid
    private List<CreateOrderItemRequest> items;
}
