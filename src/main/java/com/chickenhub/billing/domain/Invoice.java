package com.chickenhub.billing.domain;

import com.chickenhub.shared.auditing.BaseAuditableEntity;
import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.exception.ErrorCode;
import com.chickenhub.shared.util.MoneyUtils;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Invoice Aggregate Root (OBR-10, OBR-11, BR-BIL-05..08, BR-PAY-03).
 * Max 1 operational Invoice per completed Receiving in MVP.
 * Totals are frozen upon ISSUED; later financial changes must use BillingAdjustment.
 */
@Entity
@Table(name = "invoices")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Invoice extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "invoice_number", nullable = false, unique = true, length = 50)
    private String invoiceNumber;

    @Column(name = "store_id", nullable = false)
    private Long storeId;

    @Column(name = "receiving_id", nullable = false, unique = true)
    private Long receivingId;

    @Column(name = "billing_statement_id")
    private Long billingStatementId;

    @Column(name = "invoice_date", nullable = false)
    private LocalDate invoiceDate;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Column(name = "subtotal", nullable = false, precision = 18, scale = 2)
    private BigDecimal subtotal = BigDecimal.ZERO.setScale(2);

    @Column(name = "adjustment_total", nullable = false, precision = 18, scale = 2)
    private BigDecimal adjustmentTotal = BigDecimal.ZERO.setScale(2);

    @Column(name = "total_amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO.setScale(2);

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private InvoiceStatus status = InvoiceStatus.DRAFT;

    @Column(name = "issued_at")
    private Instant issuedAt;

    @Column(name = "cancellation_reason", length = 500)
    private String cancellationReason;

    public Invoice(String invoiceNumber, Long storeId, Long receivingId, BigDecimal subtotal, int paymentTermDays) {
        if (invoiceNumber == null || invoiceNumber.isBlank() || storeId == null || receivingId == null) {
            throw new DomainRuleViolationException("Thiếu thông tin khi tạo Hóa đơn");
        }
        this.invoiceNumber = invoiceNumber.trim().toUpperCase();
        this.storeId = storeId;
        this.receivingId = receivingId;
        this.invoiceDate = LocalDate.now();
        this.dueDate = this.invoiceDate.plusDays(Math.max(0, paymentTermDays));
        this.subtotal = MoneyUtils.roundMoney(subtotal != null ? subtotal : BigDecimal.ZERO);
        this.adjustmentTotal = BigDecimal.ZERO.setScale(2);
        this.totalAmount = this.subtotal;
        this.status = InvoiceStatus.DRAFT;
    }

    /**
     * Freezes financial snapshot and calculates final due_date from issuedDate + paymentTermDays (OBR-11, BR-BIL-06).
     */
    public void issue(int paymentTermDays) {
        if (this.status != InvoiceStatus.DRAFT) {
            throw new BaseException(ErrorCode.INVOICE_ALREADY_ISSUED,
                    "Chỉ được phát hành (ISSUE) hóa đơn đang ở trạng thái DRAFT (hiện tại: " + this.status + ")");
        }
        this.invoiceDate = LocalDate.now();
        this.dueDate = this.invoiceDate.plusDays(Math.max(0, paymentTermDays));
        this.totalAmount = MoneyUtils.roundMoney(this.subtotal.add(this.adjustmentTotal).max(BigDecimal.ZERO));
        this.status = InvoiceStatus.ISSUED;
        this.issuedAt = Instant.now();
    }

    /**
     * Applies a controlled BillingAdjustment (CREDIT decreases total, DEBIT increases total) (BR-BIL-07).
     */
    public void applyAdjustment(BillingAdjustmentType type, BigDecimal amount) {
        if (this.status == InvoiceStatus.PAID || this.status == InvoiceStatus.CANCELLED) {
            throw new DomainRuleViolationException("Không thể điều chỉnh hóa đơn đã thanh toán xong hoặc đã hủy");
        }
        BigDecimal signedDelta = (type == BillingAdjustmentType.CREDIT)
                ? MoneyUtils.roundMoney(amount).negate()
                : MoneyUtils.roundMoney(amount);
        this.adjustmentTotal = MoneyUtils.roundMoney(this.adjustmentTotal.add(signedDelta));
        this.totalAmount = MoneyUtils.roundMoney(this.subtotal.add(this.adjustmentTotal).max(BigDecimal.ZERO));
    }

    /**
     * Re-evaluates payment status from total CONFIRMED payments (BR-PAY-02, BR-PAY-03).
     */
    public void refreshPaymentStatus(BigDecimal confirmedPaidAmount) {
        if (this.status == InvoiceStatus.DRAFT || this.status == InvoiceStatus.CANCELLED) {
            return;
        }
        BigDecimal paid = MoneyUtils.roundMoney(confirmedPaidAmount != null ? confirmedPaidAmount : BigDecimal.ZERO);
        if (paid.compareTo(this.totalAmount) >= 0) {
            this.status = InvoiceStatus.PAID;
        } else if (paid.compareTo(BigDecimal.ZERO) > 0) {
            this.status = LocalDate.now().isAfter(this.dueDate)
                    ? InvoiceStatus.OVERDUE
                    : InvoiceStatus.PARTIALLY_PAID;
        } else if (LocalDate.now().isAfter(this.dueDate)) {
            this.status = InvoiceStatus.OVERDUE;
        } else {
            this.status = InvoiceStatus.ISSUED;
        }
    }

    public void markOverdueIfPastDue() {
        if ((this.status == InvoiceStatus.ISSUED || this.status == InvoiceStatus.PARTIALLY_PAID)
                && LocalDate.now().isAfter(this.dueDate)) {
            this.status = InvoiceStatus.OVERDUE;
        }
    }

    public void cancel(String reason) {
        if (this.status == InvoiceStatus.PAID || this.status == InvoiceStatus.CANCELLED) {
            throw new DomainRuleViolationException("Không thể hủy hóa đơn ở trạng thái " + this.status);
        }
        if (reason == null || reason.trim().isEmpty()) {
            throw new DomainRuleViolationException("Lý do hủy hóa đơn là bắt buộc");
        }
        this.status = InvoiceStatus.CANCELLED;
        this.cancellationReason = reason.trim();
    }

    public void attachToStatement(Long statementId) {
        this.billingStatementId = statementId;
    }

    public boolean isFinanciallyTerminal() {
        return this.status == InvoiceStatus.PAID || this.status == InvoiceStatus.CANCELLED;
    }
}
