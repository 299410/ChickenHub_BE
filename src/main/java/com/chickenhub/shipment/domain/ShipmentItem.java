package com.chickenhub.shipment.domain;

import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.util.MoneyUtils;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Line item inside a Shipment linking 1 StoreOrderItem to 1 FinishedGoodsBatch (BR-SHP-04).
 */
@Entity
@Table(name = "shipment_items")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ShipmentItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shipment_id", nullable = false)
    private Shipment shipment;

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

    ShipmentItem(Shipment shipment, Long storeOrderId, Long storeOrderItemId,
                 Long productId, Long finishedGoodsBatchId, BigDecimal shippedQuantity) {
        if (storeOrderId == null || storeOrderItemId == null || productId == null || finishedGoodsBatchId == null) {
            throw new DomainRuleViolationException("Thiếu liên kết OrderItem hoặc FinishedGoodsBatch cho ShipmentItem");
        }
        if (MoneyUtils.isZeroOrNegative(shippedQuantity)) {
            throw new DomainRuleViolationException("Số lượng xuất giao (shipped_quantity) phải lớn hơn 0");
        }
        this.shipment = shipment;
        this.storeOrderId = storeOrderId;
        this.storeOrderItemId = storeOrderItemId;
        this.productId = productId;
        this.finishedGoodsBatchId = finishedGoodsBatchId;
        this.shippedQuantity = MoneyUtils.roundQuantity(shippedQuantity);
    }
}
