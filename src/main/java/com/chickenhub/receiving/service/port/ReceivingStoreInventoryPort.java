package com.chickenhub.receiving.service.port;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Hexagonal port isolating the receiving module from inventory.store internals.
 */
public interface ReceivingStoreInventoryPort {

    void recordStoreReceipt(
            Long storeId,
            Long storeWarehouseId,
            Long sourceFinishedGoodsBatchId,
            Long productId,
            String batchNumber,
            LocalDate expiryDate,
            BigDecimal acceptedQuantity,
            Long receivingItemId,
            Long performedByUserId
    );

    void recordAcceptExtra(
            Long storeId,
            Long storeWarehouseId,
            Long sourceFinishedGoodsBatchId,
            Long productId,
            String batchNumber,
            LocalDate expiryDate,
            BigDecimal extraQuantity,
            Long receivingItemId,
            Long discrepancyId,
            Long performedByUserId,
            String note
    );
}
