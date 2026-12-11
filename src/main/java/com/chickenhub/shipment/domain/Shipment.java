package com.chickenhub.shipment.domain;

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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Shipment Aggregate Root (BR-SHP-01..08).
 * Single source Kitchen Warehouse -> Single destination Franchise Store Warehouse.
 */
@Entity
@Table(name = "shipments")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Shipment extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "shipment_number", nullable = false, unique = true, length = 50)
    private String shipmentNumber;

    @Column(name = "source_kitchen_warehouse_id", nullable = false)
    private Long sourceKitchenWarehouseId;

    @Column(name = "destination_store_id", nullable = false)
    private Long destinationStoreId;

    @Column(name = "destination_store_warehouse_id", nullable = false)
    private Long destinationStoreWarehouseId;

    @Column(name = "planned_delivery_date", nullable = false)
    private LocalDate plannedDeliveryDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ShipmentStatus status = ShipmentStatus.PLANNED;

    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_provider", nullable = false, length = 30)
    private DeliveryProviderType deliveryProvider = DeliveryProviderType.AHAMOVE;

    @Column(name = "provider_delivery_id", length = 100)
    private String providerDeliveryId;

    @Column(name = "provider_status", length = 50)
    private String providerStatus;

    @Column(name = "tracking_url", length = 500)
    private String trackingUrl;

    @Column(name = "note", length = 500)
    private String note;

    @Column(name = "cancellation_reason", length = 500)
    private String cancellationReason;

    @Column(name = "created_by_user_id", nullable = false)
    private Long createdByUserId;

    @Column(name = "dispatched_at")
    private Instant dispatchedAt;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @OneToMany(mappedBy = "shipment", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ShipmentItem> items = new ArrayList<>();

    public Shipment(String shipmentNumber,
                    Long sourceKitchenWarehouseId,
                    Long destinationStoreId,
                    Long destinationStoreWarehouseId,
                    LocalDate plannedDeliveryDate,
                    DeliveryProviderType deliveryProvider,
                    Long createdByUserId,
                    String note) {
        if (shipmentNumber == null || shipmentNumber.isBlank()) {
            throw new DomainRuleViolationException("Mã chuyến giao hàng không được để trống");
        }
        if (sourceKitchenWarehouseId == null || destinationStoreId == null || destinationStoreWarehouseId == null) {
            throw new DomainRuleViolationException("Thiếu thông tin kho bếp nguồn hoặc cửa hàng/kho đích");
        }
        if (plannedDeliveryDate == null) {
            throw new DomainRuleViolationException("Ngày giao hàng dự kiến không được để trống");
        }
        this.shipmentNumber = shipmentNumber.trim().toUpperCase();
        this.sourceKitchenWarehouseId = sourceKitchenWarehouseId;
        this.destinationStoreId = destinationStoreId;
        this.destinationStoreWarehouseId = destinationStoreWarehouseId;
        this.plannedDeliveryDate = plannedDeliveryDate;
        this.deliveryProvider = deliveryProvider != null ? deliveryProvider : DeliveryProviderType.AHAMOVE;
        this.createdByUserId = createdByUserId;
        this.note = note;
        this.status = ShipmentStatus.PLANNED;
    }

    public List<ShipmentItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public void addItem(Long storeOrderId, Long storeOrderItemId, Long productId,
                        Long finishedGoodsBatchId, BigDecimal shippedQuantity) {
        if (this.status != ShipmentStatus.PLANNED) {
            throw new BaseException(ErrorCode.SHIPMENT_INVALID_STATE,
                    "Chỉ được thêm mặt hàng khi chuyến hàng ở trạng thái PLANNED");
        }
        this.items.add(new ShipmentItem(this, storeOrderId, storeOrderItemId, productId, finishedGoodsBatchId, shippedQuantity));
    }

    public void startPacking() {
        if (!status.canTransitionTo(ShipmentStatus.PACKING)) {
            throw new BaseException(ErrorCode.SHIPMENT_INVALID_STATE,
                    "Không thể bắt đầu đóng gói khi chuyến hàng ở trạng thái " + status);
        }
        if (items.isEmpty()) {
            throw new DomainRuleViolationException("Chuyến giao hàng phải có ít nhất 1 mặt hàng");
        }
        this.status = ShipmentStatus.PACKING;
    }

    public void markReadyToDispatch() {
        if (!status.canTransitionTo(ShipmentStatus.READY_TO_DISPATCH)) {
            throw new BaseException(ErrorCode.SHIPMENT_INVALID_STATE,
                    "Không thể đánh dấu sẵn sàng xuất kho khi chuyến hàng ở trạng thái " + status);
        }
        this.status = ShipmentStatus.READY_TO_DISPATCH;
    }

    public void dispatch() {
        if (!status.canTransitionTo(ShipmentStatus.IN_TRANSIT)) {
            throw new BaseException(ErrorCode.SHIPMENT_INVALID_STATE,
                    "Chỉ được xuất kho (dispatch) khi chuyến hàng ở trạng thái READY_TO_DISPATCH (hiện tại: " + status + ")");
        }
        this.status = ShipmentStatus.IN_TRANSIT;
        this.dispatchedAt = Instant.now();
    }

    public void markDelivered() {
        if (!status.canTransitionTo(ShipmentStatus.DELIVERED)) {
            throw new BaseException(ErrorCode.SHIPMENT_INVALID_STATE,
                    "Chỉ được đánh dấu DELIVERED khi chuyến hàng đang IN_TRANSIT (hiện tại: " + status + ")");
        }
        this.status = ShipmentStatus.DELIVERED;
        this.deliveredAt = Instant.now();
    }

    public void cancel(String reason) {
        if (!status.canTransitionTo(ShipmentStatus.CANCELLED)) {
            throw new BaseException(ErrorCode.SHIPMENT_INVALID_STATE,
                    "Không thể hủy chuyến hàng sau khi đã sẵn sàng/xuất kho (trạng thái hiện tại: " + status + ")");
        }
        if (reason == null || reason.trim().isEmpty()) {
            throw new DomainRuleViolationException("Lý do hủy chuyến hàng là bắt buộc");
        }
        this.status = ShipmentStatus.CANCELLED;
        this.cancellationReason = reason.trim();
        this.cancelledAt = Instant.now();
    }

    public void updateProviderTracking(String providerDeliveryId, String providerStatus, String trackingUrl) {
        if (providerDeliveryId != null && !providerDeliveryId.isBlank()) {
            this.providerDeliveryId = providerDeliveryId.trim();
        }
        if (providerStatus != null && !providerStatus.isBlank()) {
            this.providerStatus = providerStatus.trim().toUpperCase();
        }
        if (trackingUrl != null && !trackingUrl.isBlank()) {
            this.trackingUrl = trackingUrl.trim();
        }
    }
}
