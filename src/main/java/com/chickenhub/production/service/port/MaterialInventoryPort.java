package com.chickenhub.production.service.port;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Hexagonal port isolating the production module from inventory.material internals.
 */
public interface MaterialInventoryPort {

    record MaterialDemandLine(Long materialId, BigDecimal requiredQuantity) {}

    record ReservedAllocationSummary(Long reservationId, Long materialBatchId, Long materialId, BigDecimal reservedQuantity) {}

    /**
     * Reserves required quantities for a production plan using FEFO with pessimistic row locking.
     * Throws MATERIAL_INSUFFICIENT_AVAILABLE if any material cannot be 100% reserved.
     */
    List<ReservedAllocationSummary> reserveMaterialsForPlan(
            Long productionPlanId,
            Long kitchenWarehouseId,
            LocalDate plannedDate,
            List<MaterialDemandLine> requirements
    );

    /**
     * Atomically consumes all ACTIVE reservations for the plan (Start Production):
     * deducts on_hand_quantity and reserved_quantity, marks reservations CONSUMED,
     * and appends PRODUCTION_ISSUE movements.
     */
    void consumeReservedMaterialsForPlan(Long productionPlanId, Long performedByUserId);

    /**
     * Releases all ACTIVE reservations for the plan (Cancel Production Plan):
     * reduces reserved_quantity on batches and marks reservations RELEASED.
     */
    void releaseReservedMaterialsForPlan(Long productionPlanId);

    /**
     * Checks whether all material requirements of the plan currently have ACTIVE reservations covering 100%.
     */
    boolean hasCompleteActiveReservations(Long productionPlanId, List<MaterialDemandLine> requirements);

    /**
     * Reconciles actual material consumption vs issued quantity at Complete Production (OBR-07, BR-MAT-09):
     * - actual < issued: returns unused material to batch on_hand + records RETURN movement.
     * - actual > issued: deducts additional available stock (FEFO) + records ADJUSTMENT_OUT movement.
     */
    void reconcileMaterialVarianceForPlan(
            Long productionPlanId,
            Long kitchenWarehouseId,
            Map<Long, BigDecimal> actualConsumptionByMaterialId,
            Long performedByUserId
    );
}
