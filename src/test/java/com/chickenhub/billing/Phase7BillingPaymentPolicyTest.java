package com.chickenhub.billing;

import com.chickenhub.billing.domain.*;
import com.chickenhub.payment.domain.Payment;
import com.chickenhub.payment.domain.PaymentMethod;
import com.chickenhub.payment.domain.PaymentStatus;
import com.chickenhub.policy.domain.SystemPolicy;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Phase 7: Billing, Invoice, Partial Payment, Monthly Statement & Policies.
 */
class Phase7BillingPaymentPolicyTest {

    @Test
    @DisplayName("ADR-002 / BR-BIL-01: BillableTransaction tính đúng AcceptedQuantity x UnitPriceSnapshot")
    void billableTransaction_computesExactAmount() {
        BillableTransaction tx = new BillableTransaction(
                1L, 10L, 100L, 1000L, null, "RECEIVING",
                new BigDecimal("95.000"), new BigDecimal("120000.00"));
        assertEquals(0, new BigDecimal("11400000.00").compareTo(tx.getAmount()));
    }

    @Test
    @DisplayName("OBR-11 & BR-PAY-03: Invoice issue tính Due Date, hỗ trợ BillingAdjustment và Partial Payment -> PAID")
    void invoice_issueAdjustAndPartialPaymentLifecycle() {
        Invoice inv = new Invoice("INV-20261211-001", 1L, 10L, new BigDecimal("10000000.00"), 15);
        inv.issue(15);
        assertEquals(InvoiceStatus.ISSUED, inv.getStatus());
        assertEquals(LocalDate.now().plusDays(15), inv.getDueDate());

        // Áp dụng CREDIT 500,000 -> total còn 9,500,000
        inv.applyAdjustment(BillingAdjustmentType.CREDIT, new BigDecimal("500000.00"));
        assertEquals(0, new BigDecimal("9500000.00").compareTo(inv.getTotalAmount()));

        // Thanh toán đợt 1: 4,000,000 -> PARTIALLY_PAID
        inv.refreshPaymentStatus(new BigDecimal("4000000.00"));
        assertEquals(InvoiceStatus.PARTIALLY_PAID, inv.getStatus());

        // Thanh toán đợt 2 đủ 9,500,000 -> PAID
        inv.refreshPaymentStatus(new BigDecimal("9500000.00"));
        assertEquals(InvoiceStatus.PAID, inv.getStatus());
        assertTrue(inv.isFinanciallyTerminal());
    }

    @Test
    @DisplayName("OBR-12: BillingStatement chặn khép kỳ khi còn Invoice chưa PAID/CANCELLED hoặc còn tranh chấp")
    void billingStatement_enforcesClosingGuards() {
        BillingStatement stmt = new BillingStatement(
                "BST-202612-S1", 1L, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));
        stmt.issue();
        assertEquals(BillingStatementStatus.ISSUED, stmt.getStatus());

        assertThrows(DomainRuleViolationException.class, () -> stmt.close(false, false));
        assertThrows(DomainRuleViolationException.class, () -> stmt.close(true, true));

        stmt.close(true, false);
        assertEquals(BillingStatementStatus.CLOSED, stmt.getStatus());
    }

    @Test
    @DisplayName("FR-PAY-002 & FR-POL-005: Payment confirmation & SystemPolicy validation")
    void paymentAndPolicy_invariants() {
        Payment p = new Payment(1L, new BigDecimal("5000000.00"), PaymentMethod.BANK_TRANSFER, "VCB-001", "Đợt 1");
        assertEquals(PaymentStatus.PENDING_CONFIRMATION, p.getStatus());
        p.confirm(99L, "BANK-TX-99");
        assertEquals(PaymentStatus.CONFIRMED, p.getStatus());

        SystemPolicy policy = new SystemPolicy("16:30", 15);
        assertEquals("16:30", policy.getOrderCutoffTime());
        assertThrows(DomainRuleViolationException.class, () -> policy.updateOrderCutoff("25:99"));
    }
}
