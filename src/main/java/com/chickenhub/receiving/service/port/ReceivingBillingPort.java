package com.chickenhub.receiving.service.port;

import java.math.BigDecimal;

/**
 * Hexagonal port isolating receiving from billing internals (ADR-002).
 * Invoked inside completeReceiving() and ACCEPT_EXTRA ACID transactions.
 */
public interface ReceivingBillingPort {

    void recordBillableTransaction(
            Long storeId,
            Long receivingId,
            Long receivingItemId,
            Long storeOrderItemId,
            Long discrepancyId,
            String sourceType,
            BigDecimal acceptedQuantity,
            BigDecimal unitPriceSnapshot
    );
}
