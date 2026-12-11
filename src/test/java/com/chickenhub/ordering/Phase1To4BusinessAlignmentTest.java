package com.chickenhub.ordering;

import com.chickenhub.catalog.domain.Product;
import com.chickenhub.inventory.material.domain.MaterialBatch;
import com.chickenhub.ordering.domain.StoreOrder;
import com.chickenhub.ordering.domain.StoreOrderStatus;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests verifying Phase 1-4 Business Rules Alignment (BRS v3.0):
 * - BR-ORD-08: No silent demand reduction on approval without agreement note or prior revision
 * - OBR-02 / BR-ORD-11: Cut-off shift & audited Coordinator override
 * - OBR-07 / BR-MAT-09: MaterialBatch returnUnused & deductUnreserved invariants
 * - OBR-03 & OBR-04: Product-level Safety Stock & Daily Capacity Policy
 */
class Phase1To4BusinessAlignmentTest {

    @Test
    @DisplayName("BR-ORD-08: Chặn Coordinator âm thầm giảm số lượng duyệt khi chưa có revision hoặc agreement note")
    void approveOrder_silentReductionWithoutAgreement_throwsViolation() {
        StoreOrder order = new StoreOrder("ORD-TEST-001", 1L, LocalDate.now().plusDays(2), null);
        order.addItem(10L, 1L, new BigDecimal("100.000"));
        order.submit();
        order.startReview();

        assertThrows(DomainRuleViolationException.class, () -> order.approve(
                2L,
                "coord@chickenhub.vn",
                Map.of(10L, new BigDecimal("80.000")),
                Map.of(10L, new BigDecimal("150000.00")),
                null
        ));
        assertEquals(StoreOrderStatus.UNDER_REVIEW, order.getStatus());
    }

    @Test
    @DisplayName("BR-ORD-08: Cho phép giảm số lượng duyệt khi có bằng chứng thỏa thuận (adjustmentAgreementNote)")
    void approveOrder_reductionWithAgreementNote_succeeds() {
        StoreOrder order = new StoreOrder("ORD-TEST-002", 1L, LocalDate.now().plusDays(2), null);
        order.addItem(10L, 1L, new BigDecimal("100.000"));
        order.submit();
        order.startReview();

        order.approve(
                2L,
                "coord@chickenhub.vn",
                Map.of(10L, new BigDecimal("80.000")),
                Map.of(10L, new BigDecimal("150000.00")),
                "Đã thống nhất với quản lý cửa hàng giảm còn 80kg do thiếu gà tươi"
        );

        assertEquals(StoreOrderStatus.APPROVED, order.getStatus());
        assertEquals(0, new BigDecimal("80.000").compareTo(order.getItems().get(0).getApprovedQuantity()));
        assertEquals(0, new BigDecimal("12000000.00").compareTo(order.getTotalAmount()));
    }

    @Test
    @DisplayName("OBR-02: Coordinator có thể ghi đè cut-off kèm lý do bắt buộc cho đơn SUBMITTED/UNDER_REVIEW")
    void overrideCutoff_requiresValidStateAndReason() {
        StoreOrder order = new StoreOrder("ORD-TEST-003", 1L, LocalDate.now().plusDays(2), null);
        order.addItem(10L, 1L, new BigDecimal("20.000"));
        order.submit();

        LocalDate urgentDate = LocalDate.now().plusDays(1);
        assertThrows(DomainRuleViolationException.class, () -> order.applyCutoffOverride(urgentDate, "   "));

        order.applyCutoffOverride(urgentDate, "Cửa hàng khai trương chi nhánh mới");
        assertTrue(order.isCutoffOverridden());
        assertEquals(urgentDate, order.getRequestedDeliveryDate());
        assertEquals("Cửa hàng khai trương chi nhánh mới", order.getCutoffOverrideReason());
    }

    @Test
    @DisplayName("OBR-07: MaterialBatch hỗ trợ returnUnused (thừa nguyên liệu) và deductUnreserved (tiêu hao vượt định mức)")
    void materialBatch_varianceReconciliation_preservesInvariants() {
        MaterialBatch batch = new MaterialBatch(
                1L, 5L, "MAT-2026-01",
                LocalDate.now(), LocalDate.now().plusDays(10),
                new BigDecimal("100.000")
        );

        batch.reserve(new BigDecimal("40.000"), LocalDate.now());
        batch.consumeReserved(new BigDecimal("40.000"));
        assertEquals(0, new BigDecimal("60.000").compareTo(batch.getOnHandQuantity()));

        // Dùng ít hơn 5kg -> hoàn trả kho
        batch.returnUnused(new BigDecimal("5.000"));
        assertEquals(0, new BigDecimal("65.000").compareTo(batch.getOnHandQuantity()));

        // Dùng vượt 10kg -> trừ thêm từ kho khả dụng
        batch.deductUnreserved(new BigDecimal("10.000"), LocalDate.now());
        assertEquals(0, new BigDecimal("55.000").compareTo(batch.getOnHandQuantity()));
    }

    @Test
    @DisplayName("OBR-03 & OBR-04: Product lưu Safety Stock Target và Daily Capacity Limit hợp lệ")
    void product_updatePlanningPolicy_validatesInputs() {
        Product product = new Product(
                "CHK-ORIG", 1L, 1L, "Gà ướp truyền thống", "Mô tả",
                new BigDecimal("120000.00"), 7, 3
        );
        product.updatePlanningPolicy(new BigDecimal("25.000"), new BigDecimal("300.000"));

        assertEquals(0, new BigDecimal("25.000").compareTo(product.getSafetyStockTarget()));
        assertEquals(0, new BigDecimal("300.000").compareTo(product.getDailyCapacityLimit()));

        assertThrows(DomainRuleViolationException.class,
                () -> product.updatePlanningPolicy(new BigDecimal("-1"), new BigDecimal("300")));
        assertThrows(DomainRuleViolationException.class,
                () -> product.updatePlanningPolicy(new BigDecimal("10"), BigDecimal.ZERO));
    }
}
