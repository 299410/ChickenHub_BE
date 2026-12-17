package com.chickenhub.payment.domain;

import com.chickenhub.shared.auditing.BaseAuditableEntity;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.util.MoneyUtils;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Payment entity supporting Partial Payment and Bank Transfer with Manager confirmation (FR-PAY-001..003).
 * Provider-neutral design ready for future VNPay IPN integration.
 */
@Entity
@Table(name = "payments")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Payment extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "invoice_id", nullable = false)
    private Long invoiceId;

    @Column(name = "amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 30)
    private PaymentMethod paymentMethod = PaymentMethod.BANK_TRANSFER;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private PaymentStatus status = PaymentStatus.PENDING_CONFIRMATION;

    @Column(name = "transaction_reference", nullable = false, unique = true, length = 100)
    private String transactionReference;

    @Column(name = "provider_transaction_id", length = 100)
    private String providerTransactionId;

    @Column(name = "note", length = 500)
    private String note;

    @Column(name = "rejection_reason", length = 500)
    private String rejectionReason;

    @Column(name = "paid_at", nullable = false)
    private Instant paidAt;

    @Column(name = "confirmed_at")
    private Instant confirmedAt;

    @Column(name = "confirmed_by_user_id")
    private Long confirmedByUserId;

    public Payment(Long invoiceId, BigDecimal amount, PaymentMethod paymentMethod,
                   String transactionReference, String note) {
        if (invoiceId == null) {
            throw new DomainRuleViolationException("Invoice ID không được để trống");
        }
        if (MoneyUtils.isZeroOrNegative(amount)) {
            throw new DomainRuleViolationException("Số tiền thanh toán phải lớn hơn 0");
        }
        if (transactionReference == null || transactionReference.trim().isEmpty()) {
            throw new DomainRuleViolationException("Mã tham chiếu giao dịch (transactionReference) không được để trống");
        }
        this.invoiceId = invoiceId;
        this.amount = MoneyUtils.roundMoney(amount);
        this.paymentMethod = paymentMethod != null ? paymentMethod : PaymentMethod.BANK_TRANSFER;
        this.transactionReference = transactionReference.trim().toUpperCase();
        this.note = note;
        this.status = PaymentStatus.PENDING_CONFIRMATION;
        this.paidAt = Instant.now();
    }

    public void confirm(Long confirmedByUserId, String providerTransactionId) {
        if (this.status != PaymentStatus.PENDING_CONFIRMATION) {
            throw new DomainRuleViolationException("Chỉ được xác nhận giao dịch đang ở trạng thái PENDING_CONFIRMATION");
        }
        this.status = PaymentStatus.CONFIRMED;
        this.confirmedByUserId = confirmedByUserId;
        this.confirmedAt = Instant.now();
        if (providerTransactionId != null && !providerTransactionId.isBlank()) {
            this.providerTransactionId = providerTransactionId.trim();
        }
    }

    public void reject(Long rejectedByUserId, String reason) {
        if (this.status != PaymentStatus.PENDING_CONFIRMATION) {
            throw new DomainRuleViolationException("Chỉ được từ chối giao dịch đang ở trạng thái PENDING_CONFIRMATION");
        }
        if (reason == null || reason.trim().isEmpty()) {
            throw new DomainRuleViolationException("Lý do từ chối giao dịch thanh toán là bắt buộc");
        }
        this.status = PaymentStatus.REJECTED;
        this.confirmedByUserId = rejectedByUserId;
        this.confirmedAt = Instant.now();
        this.rejectionReason = reason.trim();
    }
}
