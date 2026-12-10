package com.chickenhub.production.service.port;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Hexagonal port isolating the production module from inventory.finishedgoods internals.
 */
public interface FinishedGoodsInventoryPort {

    record CreatedFinishedGoodsBatch(
            Long batchId,
            String batchNumber,
            LocalDate productionDate,
            LocalDate expiryDate,
            BigDecimal producedQuantity
    ) {}

    /**
     * Creates a new FinishedGoodsBatch and appends a PRODUCTION_OUTPUT ledger movement
     * upon completing a ProductionPlan.
     */
    CreatedFinishedGoodsBatch recordProductionOutput(
            Long productionPlanId,
            Long kitchenWarehouseId,
            Long productId,
            BigDecimal actualQuantity,
            LocalDate productionDate,
            int shelfLifeDays,
            Long performedByUserId
    );
}
