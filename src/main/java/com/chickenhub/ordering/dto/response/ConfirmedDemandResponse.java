package com.chickenhub.ordering.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConfirmedDemandResponse {

    private LocalDate deliveryDate;
    private Long productId;
    private String productCode;
    private String productName;
    private Long uomId;
    private String uomCode;
    private BigDecimal totalConfirmedQuantity;
}
