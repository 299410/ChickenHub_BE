package com.chickenhub.receiving.domain;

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
 * Fulfillment Settlement entity for closing non-replaced shortages (ADR-004, OBR-09, FR-FUL-001..003).
 * Settled shortfall quantity is NEVER counted as Accepted stock or billable supply;
 * it only settles the remaining business obligation so StoreOrder can cleanly reach COMPLETED.
 */
@Entity
@Table(name = "fulfillment_settlements")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class FulfillmentSettlement extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "store_order_id", nullable = false)
    private Long storeOrderId;

    @Column(name = "store_order_item_id", nullable = false)
    private Long storeOrderItemId;

    @Column(name = "discrepancy_id")
    private Long discrepancyId;

    @Column(name = "settled_shortfall_quantity", nullable = false, precision = 18, scale = 3)
    private BigDecimal settledShortfallQuantity;

    @Enumerated(EnumType.STRING)
    @Column(name = "settlement_type", nullable = false, length = 30)
    private SettlementType settlementType;

    @Column(name = "reason", nullable = false, length = 500)
    private String reason;

    @Column(name = "approved_by_user_id", nullable = false)
    private Long approvedByUserId;

    @Column(name = "approved_at", nullable = false)
    private Instant approvedAt;

    public FulfillmentSettlement(Long storeOrderId, Long storeOrderItemId, Long discrepancyId,
                                 BigDecimal settledShortfallQuantity, SettlementType settlementType,
                                 String reason, Long approvedByUserId) {
        if (storeOrderId == null || storeOrderItemId == null || settlementType == null || approvedByUserId == null) {
            throw new DomainRuleViolationException("Thiếu thông tin khi tạo FulfillmentSettlement");
        }
        if (MoneyUtils.isZeroOrNegative(settledShortfallQuantity)) {
            throw new DomainRuleViolationException("Số lượng tất toán thiếu hụt (settled_shortfall_quantity) phải lớn hơn 0");
        }
        if (reason == null || reason.trim().isEmpty()) {
            throw new DomainRuleViolationException("Lý do đóng phần thiếu hụt (Close Shortfall) là bắt buộc");
        }
        this.storeOrderId = storeOrderId;
        this.storeOrderItemId = storeOrderItemId;
        this.discrepancyId = discrepancyId;
        this.settledShortfallQuantity = MoneyUtils.roundQuantity(settledShortfallQuantity);
        this.settlementType = settlementType;
        this.reason = reason.trim();
        this.approvedByUserId = approvedByUserId;
        this.approvedAt = Instant.now();
    }
}
