package com.chickenhub.shipment.service.port;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Hexagonal port isolating the shipment module from inventory.finishedgoods internals.
 */
public interface ShipmentFinishedGoodsPort {

    record ShipmentBatchReservationLine(
            Long storeOrderItemId,
            Long productId,
            Long finishedGoodsBatchId,
            BigDecimal quantity,
            boolean fefoOverridden,
            String overrideReason
    ) {}

    /**
     * Reserves specified FG batches for a Shipment (validating MRSL, expiry & available stock with row locks).
     */
    void reserveBatchesForShipment(
            Long shipmentId,
            Long kitchenWarehouseId,
            LocalDate plannedDeliveryDate,
            List<ShipmentBatchReservationLine> lines,
            Long actorUserId,
            String actorEmail
    );

    /**
     * Atomically dispatches all ACTIVE reservations belonging to the shipment:
     * re-validates expiry & MRSL, deducts on_hand_quantity, marks reservations CONSUMED,
     * and writes SHIPMENT_OUTBOUND movements.
     */
    void dispatchReservedForShipment(
            Long shipmentId,
            LocalDate plannedDeliveryDate,
            Long performedByUserId
    );

    /**
     * Releases all ACTIVE reservations belonging to a cancelled shipment back to available stock.
     */
    void releaseReservedForShipment(Long shipmentId);
}
