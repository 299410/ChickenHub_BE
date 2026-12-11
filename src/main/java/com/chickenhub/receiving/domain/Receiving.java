package com.chickenhub.receiving.domain;

import com.chickenhub.shared.auditing.BaseAuditableEntity;
import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.exception.ErrorCode;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Store Receiving Aggregate Root (BR-REC-01..03, ADR-002).
 * Max 1 Receiving per Shipment. Accepted Quantity is the sole basis for Store Inventory & Billing.
 */
@Entity
@Table(name = "receivings")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Receiving extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "shipment_id", nullable = false, unique = true)
    private Long shipmentId;

    @Column(name = "store_id", nullable = false)
    private Long storeId;

    @Column(name = "store_warehouse_id", nullable = false)
    private Long storeWarehouseId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ReceivingStatus status = ReceivingStatus.PENDING;

    @Column(name = "received_by_user_id", nullable = false)
    private Long receivedByUserId;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "note", length = 500)
    private String note;

    @OneToMany(mappedBy = "receiving", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ReceivingItem> items = new ArrayList<>();

    public Receiving(Long shipmentId, Long storeId, Long storeWarehouseId, Long receivedByUserId, String note) {
        if (shipmentId == null || storeId == null || storeWarehouseId == null || receivedByUserId == null) {
            throw new DomainRuleViolationException("Thiếu thông tin liên kết khi tạo biên bản Nhận hàng (Receiving)");
        }
        this.shipmentId = shipmentId;
        this.storeId = storeId;
        this.storeWarehouseId = storeWarehouseId;
        this.receivedByUserId = receivedByUserId;
        this.note = note;
        this.status = ReceivingStatus.INSPECTING;
        this.startedAt = Instant.now();
    }

    public List<ReceivingItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public void addItem(Long shipmentItemId, Long storeOrderId, Long storeOrderItemId,
                        Long productId, Long finishedGoodsBatchId, BigDecimal shippedQuantity) {
        if (this.status == ReceivingStatus.COMPLETED) {
            throw new BaseException(ErrorCode.RECEIVING_ALREADY_COMPLETED);
        }
        this.items.add(new ReceivingItem(
                this, shipmentItemId, storeOrderId, storeOrderItemId, productId, finishedGoodsBatchId, shippedQuantity));
    }

    public ReceivingItem inspectItem(Long receivingItemId, BigDecimal receivedQty, BigDecimal acceptedQty, BigDecimal rejectedQty) {
        if (this.status == ReceivingStatus.COMPLETED) {
            throw new BaseException(ErrorCode.RECEIVING_ALREADY_COMPLETED);
        }
        if (this.status == ReceivingStatus.PENDING) {
            this.status = ReceivingStatus.INSPECTING;
            this.startedAt = Instant.now();
        }
        ReceivingItem item = this.items.stream()
                .filter(i -> Objects.equals(i.getId(), receivingItemId))
                .findFirst()
                .orElseThrow(() -> new DomainRuleViolationException("Không tìm thấy dòng kiểm hàng ID=" + receivingItemId));
        item.recordInspection(receivedQty, acceptedQty, rejectedQty);
        return item;
    }

    public void complete() {
        if (this.status == ReceivingStatus.COMPLETED) {
            throw new BaseException(ErrorCode.RECEIVING_ALREADY_COMPLETED);
        }
        if (this.items.isEmpty()) {
            throw new DomainRuleViolationException("Biên bản nhận hàng phải có ít nhất 1 dòng kiểm đếm");
        }
        this.status = ReceivingStatus.COMPLETED;
        this.completedAt = Instant.now();
    }
}
