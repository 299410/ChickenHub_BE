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
 * Immutable Billable Fact generated strictly from Accepted Quantity or approved ACCEPT_EXTRA (ADR-002, BR-BIL-01..04).
 * amount = acceptedQuantity * unitPriceSnapshot.
 */
@Entity
@Table(name = "billable_transactions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BillableTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "store_id", nullable = false)
    private Long storeId;

    @Column(name = "receiving_id", nullable = false)
    private Long receivingId;

    @Column(name = "receiving_item_id", nullable = false)
    private Long receivingItemId;

    @Column(name = "store_order_item_id", nullable = false)
    private Long storeOrderItemId;

    @Column(name = "discrepancy_id")
    private Long discrepancyId;

    @Column(name = "source_type", nullable = false, length = 30)
    private String sourceType; // RECEIVING | ACCEPT_EXTRA

    @Column(name = "accepted_quantity", nullable = false, precision = 18, scale = 3)
    private BigDecimal acceptedQuantity;

    @Column(name = "unit_price_snapshot", nullable = false, precision = 18, scale = 2)
    private BigDecimal unitPriceSnapshot;

    @Column(name = "amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal amount;

    @Column(name = "invoice_id")
    private Long invoiceId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public BillableTransaction(Long storeId, Long receivingId, Long receivingItemId, Long storeOrderItemId,
                               Long discrepancyId, String sourceType,
                               BigDecimal acceptedQuantity, BigDecimal unitPriceSnapshot) {
        if (storeId == null || receivingId == null || receivingItemId == null || storeOrderItemId == null) {
            throw new DomainRuleViolationException("Thiếu thông tin liên kết khi tạo BillableTransaction");
        }
        if (MoneyUtils.isZeroOrNegative(acceptedQuantity)) {
            throw new DomainRuleViolationException("Số lượng tính tiền (accepted_quantity) phải lớn hơn 0");
        }
        if (unitPriceSnapshot == null || unitPriceSnapshot.compareTo(BigDecimal.ZERO) < 0) {
            throw new DomainRuleViolationException("Đơn giá snapshot không hợp lệ");
        }
        this.storeId = storeId;
        this.receivingId = receivingId;
        this.receivingItemId = receivingItemId;
        this.storeOrderItemId = storeOrderItemId;
        this.discrepancyId = discrepancyId;
        this.sourceType = sourceType != null ? sourceType : "RECEIVING";
        this.acceptedQuantity = MoneyUtils.roundQuantity(acceptedQuantity);
        this.unitPriceSnapshot = MoneyUtils.roundMoney(unitPriceSnapshot);
        this.amount = MoneyUtils.roundMoney(this.acceptedQuantity.multiply(this.unitPriceSnapshot));
        this.createdAt = Instant.now();
    }

    public void attachToInvoice(Long invoiceId) {
        if (this.invoiceId != null) {
            throw new DomainRuleViolationException("BillableTransaction #" + this.id + " đã được gắn vào hóa đơn #" + this.invoiceId);
        }
        this.invoiceId = invoiceId;
    }
}
