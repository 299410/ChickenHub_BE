package com.chickenhub.inventory.finishedgoods.domain;

import com.chickenhub.inventory.shared.ReservationStatus;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.util.MoneyUtils;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Finished Goods Reservation entity linking a StoreOrderItem (and optionally a Shipment)
 * to a specific FinishedGoodsBatch. Tracks audited FEFO override when applicable (OBR-06).
 */
@Entity
@Table(name = "finished_goods_reservations")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class FinishedGoodsReservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "store_order_item_id", nullable = false)
    private Long storeOrderItemId;

    @Column(name = "finished_goods_batch_id", nullable = false)
    private Long finishedGoodsBatchId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "shipment_id")
    private Long shipmentId;

    @Column(name = "reserved_quantity", nullable = false, precision = 18, scale = 3)
    private BigDecimal reservedQuantity;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ReservationStatus status = ReservationStatus.ACTIVE;

    @Column(name = "fefo_overridden", nullable = false)
    private boolean fefoOverridden = false;

    @Column(name = "override_by_user_id")
    private Long overrideByUserId;

    @Column(name = "override_by_email", length = 150)
    private String overrideByEmail;

    @Column(name = "override_reason", length = 500)
    private String overrideReason;

    @Column(name = "override_at")
    private Instant overrideAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public FinishedGoodsReservation(Long storeOrderItemId, Long finishedGoodsBatchId, Long productId,
                                    BigDecimal reservedQuantity, Long shipmentId) {
        if (storeOrderItemId == null || finishedGoodsBatchId == null || productId == null) {
            throw new DomainRuleViolationException("Thiếu thông tin liên kết khi tạo FinishedGoodsReservation");
        }
        if (MoneyUtils.isZeroOrNegative(reservedQuantity)) {
            throw new DomainRuleViolationException("Số lượng phong tỏa thành phẩm phải lớn hơn 0");
        }
        this.storeOrderItemId = storeOrderItemId;
        this.finishedGoodsBatchId = finishedGoodsBatchId;
        this.productId = productId;
        this.reservedQuantity = MoneyUtils.roundQuantity(reservedQuantity);
        this.shipmentId = shipmentId;
        this.status = ReservationStatus.ACTIVE;
        this.createdAt = Instant.now();
    }

    public void markFefoOverride(Long userId, String email, String reason) {
        if (reason == null || reason.trim().isEmpty()) {
            throw new DomainRuleViolationException("Lý do ghi đè FEFO là bắt buộc (OBR-06)");
        }
        this.fefoOverridden = true;
        this.overrideByUserId = userId;
        this.overrideByEmail = email;
        this.overrideReason = reason.trim();
        this.overrideAt = Instant.now();
    }

    public void attachShipment(Long shipmentId) {
        this.shipmentId = shipmentId;
    }

    public void consume() {
        if (this.status != ReservationStatus.ACTIVE) {
            throw new DomainRuleViolationException("Chỉ có thể tiêu thụ đặt chỗ thành phẩm ở trạng thái ACTIVE");
        }
        this.status = ReservationStatus.CONSUMED;
    }

    public void release() {
        if (this.status != ReservationStatus.ACTIVE) {
            throw new DomainRuleViolationException("Chỉ có thể giải phóng đặt chỗ thành phẩm ở trạng thái ACTIVE");
        }
        this.status = ReservationStatus.RELEASED;
    }
}
