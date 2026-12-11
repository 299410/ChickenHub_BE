package com.chickenhub.shipment;

import com.chickenhub.inventory.finishedgoods.domain.FinishedGoodsBatch;
import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.ErrorCode;
import com.chickenhub.shipment.domain.DeliveryProviderType;
import com.chickenhub.shipment.domain.Shipment;
import com.chickenhub.shipment.domain.ShipmentStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Phase 5: Finished Goods FEFO/MRSL Hard-Blocks & Shipment 6-State Machine.
 */
class FinishedGoodsAndShipmentDomainTest {

    @Test
    @DisplayName("OBR-05 / FR-FGI-004: FinishedGoodsBatch chặn đặt chỗ lô hết hạn hoặc vi phạm MRSL")
    void finishedGoodsBatch_enforcesExpiryAndMrsl() {
        LocalDate today = LocalDate.now();

        // Lô đã hết hạn -> BATCH_EXPIRED
        FinishedGoodsBatch expiredBatch = new FinishedGoodsBatch(
                1L, 1L, 10L, "FG-EXP", today.minusDays(5), today.minusDays(1), new BigDecimal("50.000"));
        BaseException expErr = assertThrows(BaseException.class,
                () -> expiredBatch.reserve(new BigDecimal("10.000"), today.plusDays(1), 2));
        assertEquals(ErrorCode.BATCH_EXPIRED, expErr.getErrorCode());

        // Lô còn hạn nhưng vi phạm MRSL (còn 1 ngày tại ngày giao, yêu cầu MRSL = 3 ngày)
        FinishedGoodsBatch shortLifeBatch = new FinishedGoodsBatch(
                1L, 1L, 10L, "FG-SHORT", today, today.plusDays(2), new BigDecimal("50.000"));
        BaseException mrslErr = assertThrows(BaseException.class,
                () -> shortLifeBatch.reserve(new BigDecimal("10.000"), today.plusDays(1), 3));
        assertEquals(ErrorCode.MRSL_VIOLATION_EXPIRY_TOO_SHORT, mrslErr.getErrorCode());

        // Lô đạt MRSL -> Reserve (không trừ on-hand) -> Dispatch (trừ on-hand & reserved)
        FinishedGoodsBatch validBatch = new FinishedGoodsBatch(
                1L, 1L, 10L, "FG-OK", today, today.plusDays(7), new BigDecimal("50.000"));
        validBatch.reserve(new BigDecimal("20.000"), today.plusDays(1), 3);
        assertEquals(0, new BigDecimal("50.000").compareTo(validBatch.getOnHandQuantity()));
        assertEquals(0, new BigDecimal("20.000").compareTo(validBatch.getReservedQuantity()));
        assertEquals(0, new BigDecimal("30.000").compareTo(validBatch.getAvailableQuantity()));

        validBatch.dispatchReserved(new BigDecimal("20.000"), today.plusDays(1), 3);
        assertEquals(0, new BigDecimal("30.000").compareTo(validBatch.getOnHandQuantity()));
        assertEquals(0, BigDecimal.ZERO.compareTo(validBatch.getReservedQuantity()));
    }

    @Test
    @DisplayName("BR-SHP: Shipment tuân thủ 6-state machine, chặn nhảy cóc và chặn hủy sau khi đã xuất kho")
    void shipment_enforcesSixStateMachine() {
        Shipment shipment = new Shipment(
                "SHP-20261212-001", 1L, 2L, 2L,
                LocalDate.now().plusDays(1), DeliveryProviderType.AHAMOVE, 10L, "Cold chain");
        shipment.addItem(100L, 1000L, 10L, 200L, new BigDecimal("25.000"));

        // Không được nhảy cóc PLANNED -> IN_TRANSIT
        assertThrows(BaseException.class, shipment::dispatch);

        shipment.startPacking();
        assertEquals(ShipmentStatus.PACKING, shipment.getStatus());

        shipment.markReadyToDispatch();
        assertEquals(ShipmentStatus.READY_TO_DISPATCH, shipment.getStatus());

        // Không được cancel sau READY_TO_DISPATCH
        assertThrows(BaseException.class, () -> shipment.cancel("Đổi ý"));

        shipment.dispatch();
        assertEquals(ShipmentStatus.IN_TRANSIT, shipment.getStatus());
        assertNotNull(shipment.getDispatchedAt());

        shipment.markDelivered();
        assertEquals(ShipmentStatus.DELIVERED, shipment.getStatus());
        assertNotNull(shipment.getDeliveredAt());
    }
}
