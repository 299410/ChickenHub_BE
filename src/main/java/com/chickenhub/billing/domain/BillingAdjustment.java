package com.chickenhub.billing.domain;

import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.util.MoneyUtils;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Controlled financial adjustment on an ISSUED Invoice (BR-BIL-07).
 */
@Entity
@Table(name = "billing_adjustments")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BillingAdjustment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "invoice_id", nullable = false)
    private Long invoiceId;

    @Column(name = "discrepancy_id")
    private Long discrepancyId;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 30)
    private BillingAdjustmentType type;

    @Column(name = "amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal amount;

    @Column(name = "reason", nullable = false, length = 500)
    private String reason;

    @Column(name = "created_by_user_id", nullable = false)
    private Long createdByUserId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public BillingAdjustment(Long invoiceId, Long discrepancyId, BillingAdjustmentType type,
                             BigDecimal amount, String reason, Long createdByUserId) {
        if (invoiceId == null || type == null || createdByUserId == null) {
            throw new DomainRuleViolationException("Thiếu thông tin khi tạo BillingAdjustment");
        }
        if (MoneyUtils.isZeroOrNegative(amount)) {
            throw new DomainRuleViolationException("Số tiền điều chỉnh hóa đơn phải lớn hơn 0");
        }
        if (reason == null || reason.trim().isEmpty()) {
            throw new DomainRuleViolationException("Lý do điều chỉnh hóa đơn là bắt buộc (BR-BIL-07)");
        }
        this.invoiceId = invoiceId;
        this.discrepancyId = discrepancyId;
        this.type = type;
        this.amount = MoneyUtils.roundMoney(amount);
        this.reason = reason.trim();
        this.createdByUserId = createdByUserId;
        this.createdAt = Instant.now();
    }
}
