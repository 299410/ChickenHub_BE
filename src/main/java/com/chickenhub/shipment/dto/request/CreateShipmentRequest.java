package com.chickenhub.shipment.dto.request;

import com.chickenhub.shipment.domain.DeliveryProviderType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateShipmentRequest {

    @NotNull(message = "Kho bếp nguồn không được để trống")
    private Long sourceKitchenWarehouseId;

    @NotNull(message = "Cửa hàng đích không được để trống")
    private Long destinationStoreId;

    @NotNull(message = "Ngày giao hàng dự kiến không được để trống")
    private LocalDate plannedDeliveryDate;

    private DeliveryProviderType deliveryProvider;

    private String note;

    @Valid
    @NotEmpty(message = "Chuyến hàng phải có ít nhất 1 mặt hàng")
    private List<ShipmentItemRequest> items;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ShipmentItemRequest {
        @NotNull(message = "StoreOrderItem ID không được để trống")
        private Long storeOrderItemId;

        @NotNull(message = "FinishedGoodsBatch ID không được để trống")
        private Long finishedGoodsBatchId;

        @NotNull(message = "Số lượng xuất giao không được để trống")
        @DecimalMin(value = "0.001", message = "Số lượng xuất giao phải lớn hơn 0")
        private BigDecimal shippedQuantity;

        private boolean fefoOverridden;
        private String overrideReason;
    }
}
