package com.chickenhub.shipment.domain;

import lombok.Getter;

/**
 * Standard 6-state Shipment lifecycle (BRS v3.0, Section 6).
 * Delivery Provider DELIVERED is strictly separated from Store Receiving/Accepted (BR-SHP-07).
 */
@Getter
public enum ShipmentStatus {
    PLANNED("Đã lập chuyến"),
    PACKING("Đang đóng gói"),
    READY_TO_DISPATCH("Sẵn sàng xuất kho"),
    IN_TRANSIT("Đang vận chuyển"),
    DELIVERED("Đã giao tới cửa hàng"),
    CANCELLED("Đã hủy");

    private final String description;

    ShipmentStatus(String description) {
        this.description = description;
    }

    public boolean canTransitionTo(ShipmentStatus target) {
        if (target == null || target == this) {
            return false;
        }
        return switch (this) {
            case PLANNED -> target == PACKING || target == CANCELLED;
            case PACKING -> target == READY_TO_DISPATCH || target == CANCELLED;
            case READY_TO_DISPATCH -> target == IN_TRANSIT;
            case IN_TRANSIT -> target == DELIVERED;
            case DELIVERED, CANCELLED -> false;
        };
    }
}
