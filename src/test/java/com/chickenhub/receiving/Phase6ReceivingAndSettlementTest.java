package com.chickenhub.receiving;

import com.chickenhub.inventory.store.domain.StoreInventoryBatch;
import com.chickenhub.receiving.domain.*;
import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.exception.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Phase 6 Domain Invariants:
 * - INV-FUL-01 (BR-REC-02): Accepted + Rejected == Received
 * - OBR-08 (FR-DIS-001..004): Discrepancy starts UNDETERMINED, requires liability & evidence to resolve, ACCEPT_EXTRA only for EXCESS
 * - OBR-09 (ADR-004): FulfillmentSettlement Close Shortfall validation
 * - BR-SINV-01..03: StoreInventoryBatch receipt & non-negative stock
 */
class Phase6ReceivingAndSettlementTest {

    @Test
    @DisplayName("INV-FUL-01: ReceivingItem bắt buộc Accepted + Rejected == Received")
    void receivingItem_enforcesInspectionBalance() {
        Receiving receiving = new Receiving(1L, 2L, 2L, 10L, "Check cold chain");
        receiving.addItem(100L, 10L, 1000L, 5L, 50L, new BigDecimal("100.000"));
        ReceivingItem item = receiving.getItems().get(0);

        // 90 + 5 != 97 -> RECEIVING_ITEM_SUM_MISMATCH
        BaseException err = assertThrows(BaseException.class,
                () -> item.recordInspection(new BigDecimal("97.000"), new BigDecimal("90.000"), new BigDecimal("5.000")));
        assertEquals(ErrorCode.RECEIVING_ITEM_SUM_MISMATCH, err.getErrorCode());

        // 92 + 5 == 97 -> PASS
        item.recordInspection(new BigDecimal("97.000"), new BigDecimal("92.000"), new BigDecimal("5.000"));
        assertEquals(0, new BigDecimal("92.000").compareTo(item.getAcceptedQuantity()));
        assertEquals(0, new BigDecimal("5.000").compareTo(item.getRejectedQuantity()));
    }

    @Test
    @DisplayName("OBR-08: Discrepancy khởi tạo UNDETERMINED, bắt buộc gán trách nhiệm + bằng chứng, ACCEPT_EXTRA chỉ cho EXCESS")
    void discrepancy_enforcesLiabilityAndAcceptExtraRule() {
        Discrepancy missing = new Discrepancy(
                1L, 10L, 100L, 1000L,
                DiscrepancyType.MISSING, new BigDecimal("5.000"), "Thiếu 1 thùng", false, null);
        assertEquals(ResponsibleParty.UNDETERMINED, missing.getResponsibleParty());
        assertEquals(DiscrepancyStatus.OPEN, missing.getStatus());

        // Không được resolve với UNDETERMINED
        assertThrows(DomainRuleViolationException.class, () -> missing.resolve(
                ResponsibleParty.UNDETERMINED, "Note", ResolutionType.CREDIT, "Credit", 2L));

        // Không được dùng ACCEPT_EXTRA cho loại MISSING
        assertThrows(DomainRuleViolationException.class, () -> missing.resolve(
                ResponsibleParty.DELIVERY_PROVIDER, "Biên bản Ahamove", ResolutionType.ACCEPT_EXTRA, "Extra", 2L));

        missing.startReview();
        missing.resolve(ResponsibleParty.DELIVERY_PROVIDER, "Biên bản giao nhận thiếu 1 thùng",
                ResolutionType.CLOSE_SHORTFALL, "Hai bên đồng ý không giao bù", 2L);
        assertEquals(DiscrepancyStatus.RESOLVED, missing.getStatus());
        assertEquals(ResponsibleParty.DELIVERY_PROVIDER, missing.getResponsibleParty());
    }

    @Test
    @DisplayName("BR-SINV-01..03: StoreInventoryBatch truy vết FG Batch và chặn tồn kho âm")
    void storeInventoryBatch_enforcesTraceabilityAndNonNegativeStock() {
        StoreInventoryBatch batch = new StoreInventoryBatch(
                2L, 2L, 50L, 5L, "FG-20261212-01", LocalDate.now().plusDays(7));
        batch.recordReceipt(new BigDecimal("95.000"));
        assertEquals(0, new BigDecimal("95.000").compareTo(batch.getOnHandQuantity()));
        assertEquals(50L, batch.getSourceFinishedGoodsBatchId());

        batch.adjustOut(new BigDecimal("10.000"));
        assertEquals(0, new BigDecimal("85.000").compareTo(batch.getOnHandQuantity()));

        assertThrows(BaseException.class, () -> batch.adjustOut(new BigDecimal("90.000")));
    }
}
