package com.chickenhub.shipment.dto.response;

import com.chickenhub.shipment.domain.DeliveryProviderType;
import com.chickenhub.shipment.domain.Shipment;
import com.chickenhub.shipment.domain.ShipmentItem;
import com.chickenhub.shipment.domain.ShipmentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShipmentResponse {
    private Long id;
    private String shipmentNumber;
    private Long sourceKitchenWarehouseId;
    private Long destinationStoreId;
    private Long destinationStoreWarehouseId;
    private LocalDate plannedDeliveryDate;
    private ShipmentStatus status;
    private String statusDescription;
    private DeliveryProviderType deliveryProvider;
    private String providerDeliveryId;
    private String providerStatus;
    private String trackingUrl;
    private String note;
    private String cancellationReason;
    private Long createdByUserId;
    private Instant dispatchedAt;
    private Instant deliveredAt;
    private Instant cancelledAt;
    private Instant createdAt;
    private Instant updatedAt;
    private List<ShipmentItemResponse> items;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ShipmentItemResponse {
        private Long id;
        private Long storeOrderId;
        private Long storeOrderItemId;
        private Long productId;
        private Long finishedGoodsBatchId;
        private BigDecimal shippedQuantity;

        public static ShipmentItemResponse fromEntity(ShipmentItem item) {
            return ShipmentItemResponse.builder()
                    .id(item.getId())
                    .storeOrderId(item.getStoreOrderId())
                    .storeOrderItemId(item.getStoreOrderItemId())
                    .productId(item.getProductId())
                    .finishedGoodsBatchId(item.getFinishedGoodsBatchId())
                    .shippedQuantity(item.getShippedQuantity())
                    .build();
        }
    }

    public static ShipmentResponse fromEntity(Shipment s) {
        return ShipmentResponse.builder()
                .id(s.getId())
                .shipmentNumber(s.getShipmentNumber())
                .sourceKitchenWarehouseId(s.getSourceKitchenWarehouseId())
                .destinationStoreId(s.getDestinationStoreId())
                .destinationStoreWarehouseId(s.getDestinationStoreWarehouseId())
                .plannedDeliveryDate(s.getPlannedDeliveryDate())
                .status(s.getStatus())
                .statusDescription(s.getStatus().getDescription())
                .deliveryProvider(s.getDeliveryProvider())
                .providerDeliveryId(s.getProviderDeliveryId())
                .providerStatus(s.getProviderStatus())
                .trackingUrl(s.getTrackingUrl())
                .note(s.getNote())
                .cancellationReason(s.getCancellationReason())
                .createdByUserId(s.getCreatedByUserId())
                .dispatchedAt(s.getDispatchedAt())
                .deliveredAt(s.getDeliveredAt())
                .cancelledAt(s.getCancelledAt())
                .createdAt(s.getCreatedAt())
                .updatedAt(s.getUpdatedAt())
                .items(s.getItems().stream().map(ShipmentItemResponse::fromEntity).toList())
                .build();
    }
}
