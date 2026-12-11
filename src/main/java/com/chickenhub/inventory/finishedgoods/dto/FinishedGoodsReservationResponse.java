package com.chickenhub.inventory.finishedgoods.dto;

import com.chickenhub.inventory.finishedgoods.domain.FinishedGoodsReservation;
import com.chickenhub.inventory.shared.ReservationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FinishedGoodsReservationResponse {
    private Long id;
    private Long storeOrderItemId;
    private Long finishedGoodsBatchId;
    private Long productId;
    private Long shipmentId;
    private BigDecimal reservedQuantity;
    private ReservationStatus status;
    private boolean fefoOverridden;
    private Long overrideByUserId;
    private String overrideByEmail;
    private String overrideReason;
    private Instant overrideAt;
    private Instant createdAt;

    public static FinishedGoodsReservationResponse fromEntity(FinishedGoodsReservation r) {
        return FinishedGoodsReservationResponse.builder()
                .id(r.getId())
                .storeOrderItemId(r.getStoreOrderItemId())
                .finishedGoodsBatchId(r.getFinishedGoodsBatchId())
                .productId(r.getProductId())
                .shipmentId(r.getShipmentId())
                .reservedQuantity(r.getReservedQuantity())
                .status(r.getStatus())
                .fefoOverridden(r.isFefoOverridden())
                .overrideByUserId(r.getOverrideByUserId())
                .overrideByEmail(r.getOverrideByEmail())
                .overrideReason(r.getOverrideReason())
                .overrideAt(r.getOverrideAt())
                .createdAt(r.getCreatedAt())
                .build();
    }
}
