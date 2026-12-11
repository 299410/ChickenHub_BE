package com.chickenhub.receiving.domain;

import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.exception.ErrorCode;
import com.chickenhub.shared.util.MoneyUtils;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Receiving line item enforcing INV-FUL-01: accepted_quantity + rejected_quantity = received_quantity.
 */
@Entity
@Table(name = "receiving_items")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReceivingItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "receiving_id", nullable = false)
    private Receiving receiving;

    @Column(name = "shipment_item_id", nullable = false, unique = true)
    private Long shipmentItemId;

    @Column(name = "store_order_id", nullable = false)
    private Long storeOrderId;

    @Column(name = "store_order_item_id", nullable = false)
    private Long storeOrderItemId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "finished_goods_batch_id", nullable = false)
    private Long finishedGoodsBatchId;

    @Column(name = "shipped_quantity", nullable = false, precision = 18, scale = 3)
    private BigDecimal shippedQuantity;

    @Column(name = "received_quantity", nullable = false, precision = 18, scale = 3)
    private BigDecimal receivedQuantity = MoneyUtils.ZERO_QUANTITY;

    @Column(name = "accepted_quantity", nullable = false, precision = 18, scale = 3)
    private BigDecimal acceptedQuantity = MoneyUtils.ZERO_QUANTITY;

    @Column(name = "rejected_quantity", nullable = false, precision = 18, scale = 3)
    private BigDecimal rejectedQuantity = MoneyUtils.ZERO_QUANTITY;

    ReceivingItem(Receiving receiving, Long shipmentItemId, Long storeOrderId, Long storeOrderItemId,
                  Long productId, Long finishedGoodsBatchId, BigDecimal shippedQuantity) {
        this.receiving = receiving;
        this.shipmentItemId = shipmentItemId;
        this.storeOrderId = storeOrderId;
        this.storeOrderItemId = storeOrderItemId;
        this.productId = productId;
        this.finishedGoodsBatchId = finishedGoodsBatchId;
        this.shippedQuantity = MoneyUtils.roundQuantity(shippedQuantity);
        // Default initial inspection = full shipped accepted until Store Staff adjusts during inspection
        this.receivedQuantity = this.shippedQuantity;
        this.acceptedQuantity = this.shippedQuantity;
        this.rejectedQuantity = MoneyUtils.ZERO_QUANTITY;
    }

    public void recordInspection(BigDecimal receivedQty, BigDecimal acceptedQty, BigDecimal rejectedQty) {
        if (receivedQty == null || acceptedQty == null || rejectedQty == null) {
            throw new DomainRuleViolationException("Số lượng thực nhận, chấp nhận và từ chối không được để trống");
        }
        if (receivedQty.compareTo(BigDecimal.ZERO) < 0
                || acceptedQty.compareTo(BigDecimal.ZERO) < 0
                || rejectedQty.compareTo(BigDecimal.ZERO) < 0) {
            throw new DomainRuleViolationException("Các số lượng kiểm hàng không được âm");
        }
        BigDecimal rec = MoneyUtils.roundQuantity(receivedQty);
        BigDecimal acc = MoneyUtils.roundQuantity(acceptedQty);
        BigDecimal rej = MoneyUtils.roundQuantity(rejectedQty);

        // INV-FUL-01 / BR-REC-02: accepted + rejected == received
        if (acc.add(rej).compareTo(rec) != 0) {
            throw new BaseException(ErrorCode.RECEIVING_ITEM_SUM_MISMATCH,
                    String.format("Tổng Accepted (%s) + Rejected (%s) phải bằng Received (%s)", acc, rej, rec));
        }
        this.receivedQuantity = rec;
        this.acceptedQuantity = acc;
        this.rejectedQuantity = rej;
    }
}
