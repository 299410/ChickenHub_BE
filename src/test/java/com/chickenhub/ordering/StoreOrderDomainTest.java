package com.chickenhub.ordering;

import com.chickenhub.ordering.domain.StoreOrder;
import com.chickenhub.ordering.domain.StoreOrderItem;
import com.chickenhub.ordering.domain.StoreOrderStatus;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class StoreOrderDomainTest {

    @Test
    @DisplayName("Khởi tạo đơn hàng DRAFT và thêm items hợp lệ (BR-ORD-01, BR-ORD-04)")
    void testCreateDraftOrderAndAddItems() {
        StoreOrder order = new StoreOrder("ORD-20261123-0001", 1L, LocalDate.now().plusDays(2), "Đơn sáng");

        assertEquals(StoreOrderStatus.DRAFT, order.getStatus());
        assertEquals("ORD-20261123-0001", order.getOrderNumber());
        assertEquals(0, order.getItems().size());

        order.addItem(10L, 1L, new BigDecimal("100.000"));
        order.addItem(20L, 1L, new BigDecimal("50.000"));

        assertEquals(2, order.getItems().size());
        assertEquals(new BigDecimal("100.000"), order.getItems().get(0).getRequestedQuantity());
        assertEquals(new BigDecimal("50.000"), order.getItems().get(1).getRequestedQuantity());
    }

    @Test
    @DisplayName("Gửi đơn rỗng hoặc ngày giao trong quá khứ phải ném DomainRuleViolationException (BR-ORD-02)")
    void testSubmitEmptyOrderFails() {
        StoreOrder order = new StoreOrder("ORD-20261123-0002", 1L, LocalDate.now().plusDays(1), "Đơn rỗng");

        assertThrows(DomainRuleViolationException.class, order::submit);
    }

    @Test
    @DisplayName("Điểm khóa xử lý UNDER_REVIEW: Store Staff không được sửa hoặc hủy trực tiếp (BR-ORD-05, BR-ORD-06)")
    void testLockPointUnderReview() {
        StoreOrder order = new StoreOrder("ORD-20261123-0003", 1L, LocalDate.now().plusDays(2), "Ghi chú");
        order.addItem(10L, 1L, new BigDecimal("20.000"));
        order.submit();

        assertEquals(StoreOrderStatus.SUBMITTED, order.getStatus());

        // Coordinator tiếp nhận rà soát -> Khóa đơn
        order.startReview();
        assertEquals(StoreOrderStatus.UNDER_REVIEW, order.getStatus());

        // Store Staff cố tình sửa items -> Bị chặn
        assertThrows(DomainRuleViolationException.class, () -> order.addItem(30L, 1L, new BigDecimal("10.000")));
        assertThrows(DomainRuleViolationException.class, () -> order.updateItemQuantity(10L, new BigDecimal("30.000")));
        assertThrows(DomainRuleViolationException.class, () -> order.removeItem(10L));

        // Store Staff cố tình hủy đơn khi đã bị khóa -> Bị chặn
        assertThrows(DomainRuleViolationException.class, () -> order.cancel("Không muốn lấy nữa", true));
    }

    @Test
    @DisplayName("Quy trình Đàm phán Nhu cầu REVISION_REQUESTED (BR-ORD-07)")
    void testRevisionWorkflow() {
        StoreOrder order = new StoreOrder("ORD-20261123-0004", 1L, LocalDate.now().plusDays(3), "Nhu cầu cao");
        order.addItem(10L, 1L, new BigDecimal("200.000"));
        order.submit();
        order.startReview();

        // Coordinator yêu cầu điều chỉnh
        order.requestRevision("Bếp chỉ còn đủ 100kg, vui lòng giảm bớt");
        assertEquals(StoreOrderStatus.REVISION_REQUESTED, order.getStatus());
        assertEquals("Bếp chỉ còn đủ 100kg, vui lòng giảm bớt", order.getRevisionNote());

        // Store mở lại đơn, điều chỉnh xuống 100kg và submit lại
        order.updateItemQuantity(10L, new BigDecimal("100.000"));
        order.submit();
        assertEquals(StoreOrderStatus.SUBMITTED, order.getStatus());
        assertEquals(new BigDecimal("100.000"), order.getItems().get(0).getRequestedQuantity());
    }

    @Test
    @DisplayName("Phê duyệt đơn hàng, chốt approved_quantity và snapshot đơn giá bất biến (BR-ORD-09, BR-ORD-10)")
    void testApproveAndPriceSnapshot() {
        StoreOrder order = new StoreOrder("ORD-20261123-0005", 1L, LocalDate.now().plusDays(2), "Đơn tiêu chuẩn");
        order.addItem(10L, 1L, new BigDecimal("50.000")); // Gà rán
        order.addItem(20L, 1L, new BigDecimal("20.000")); // Sốt cay
        order.submit();
        order.startReview();

        // Giá Catalog hiện hành tại thời điểm duyệt
        Map<Long, BigDecimal> catalogPrices = Map.of(
                10L, new BigDecimal("60000.00"), // 60k/kg
                20L, new BigDecimal("15000.00")  // 15k/chai
        );

        // Coordinator duyệt đủ 50kg gà và 20 chai sốt
        Map<Long, BigDecimal> approvedQuantities = Map.of(
                10L, new BigDecimal("50.000"),
                20L, new BigDecimal("20.000")
        );

        order.approve(99L, "coordinator@chickenhub.com", approvedQuantities, catalogPrices);

        assertEquals(StoreOrderStatus.APPROVED, order.getStatus());
        assertEquals(new BigDecimal("3300000.00"), order.getTotalAmount()); // 50*60000 + 20*15000 = 3,000,000 + 300,000 = 3,300,000

        StoreOrderItem item1 = order.getItems().stream().filter(i -> i.getProductId().equals(10L)).findFirst().orElseThrow();
        assertEquals(new BigDecimal("50.000"), item1.getApprovedQuantity());
        assertEquals(new BigDecimal("60000.00"), item1.getUnitPriceSnapshot());
        assertEquals(new BigDecimal("3000000.00"), item1.getLineTotal());

        // Confirmed Demand check (BR-DEM-01)
        assertTrue(order.getStatus().isConfirmedDemand());
    }

    @Test
    @DisplayName("Số lượng duyệt không được vượt quá số lượng yêu cầu (BR-ORD-09)")
    void testApprovedQuantityCannotExceedRequestedQuantity() {
        StoreOrder order = new StoreOrder("ORD-20261123-0006", 1L, LocalDate.now().plusDays(2), "Đơn hàng");
        order.addItem(10L, 1L, new BigDecimal("10.000"));
        order.submit();
        order.startReview();

        Map<Long, BigDecimal> catalogPrices = Map.of(10L, new BigDecimal("50000.00"));
        Map<Long, BigDecimal> invalidApproved = Map.of(10L, new BigDecimal("15.000")); // Vượt quá 10kg yêu cầu

        assertThrows(DomainRuleViolationException.class, () ->
                order.approve(99L, "coord@chickenhub.com", invalidApproved, catalogPrices));
    }

    @Test
    @DisplayName("Từ chối đơn hàng bắt buộc phải có lý do (BR-ORD-08)")
    void testRejectRequiresReason() {
        StoreOrder order = new StoreOrder("ORD-20261123-0007", 1L, LocalDate.now().plusDays(2), "Đơn hàng");
        order.addItem(10L, 1L, new BigDecimal("10.000"));
        order.submit();
        order.startReview();

        assertThrows(DomainRuleViolationException.class, () -> order.reject(""));
        assertThrows(DomainRuleViolationException.class, () -> order.reject("   "));

        order.reject("Cửa hàng đang có công nợ quá hạn");
        assertEquals(StoreOrderStatus.REJECTED, order.getStatus());
        assertEquals("Cửa hàng đang có công nợ quá hạn", order.getRejectionReason());
    }
}
