package com.chickenhub.ordering.domain;

import lombok.Getter;

import java.util.EnumSet;
import java.util.Set;

/**
 * Standard 9-state machine for B2B Store Orders.
 * Reference: ChickenHub BRS v3.0, Section 6.1 (Order State Transition).
 */
@Getter
public enum StoreOrderStatus {

    /**
     * Store Staff is composing the order. Unrestricted item editing and date changes allowed.
     */
    DRAFT("Bản nháp"),

    /**
     * Order submitted by Store Staff. Store Staff may still edit or cancel before Coordinator review begins.
     */
    SUBMITTED("Đã gửi, chờ duyệt"),

    /**
     * Coordinator has opened and locked the order for review. Store Staff is prohibited from modifying.
     */
    UNDER_REVIEW("Đang xem xét (Đã khóa)"),

    /**
     * Coordinator requests demand adjustments or revisions. Returned to Store Staff for modification.
     */
    REVISION_REQUESTED("Yêu cầu điều chỉnh"),

    /**
     * Order rejected by Coordinator with mandatory reason. Terminal state.
     */
    REJECTED("Bị từ chối"),

    /**
     * Order cancelled by Store Staff before lock point or by authorized policy. Terminal state.
     */
    CANCELLED("Đã hủy"),

    /**
     * Order approved by Coordinator. Approved quantities confirmed and unit prices snapshotted.
     * Counts as Confirmed Demand for Production Planning.
     */
    APPROVED("Đã phê duyệt"),

    /**
     * Shipment in progress (packing, dispatching, or in transit).
     */
    FULFILLING("Đang thực hiện giao hàng"),

    /**
     * Goods received, inspected, discrepancy settled, and fulfillment completed. Terminal state.
     */
    COMPLETED("Đã hoàn tất");

    private final String description;

    StoreOrderStatus(String description) {
        this.description = description;
    }

    /**
     * Validates whether a state transition from this status to target status is permitted.
     */
    public boolean canTransitionTo(StoreOrderStatus target) {
        if (target == null || target == this) {
            return false;
        }

        return switch (this) {
            case DRAFT -> target == SUBMITTED || target == CANCELLED;
            case SUBMITTED -> target == UNDER_REVIEW || target == CANCELLED;
            case UNDER_REVIEW -> target == APPROVED || target == REVISION_REQUESTED || target == REJECTED;
            case REVISION_REQUESTED -> target == SUBMITTED || target == CANCELLED;
            case APPROVED -> target == FULFILLING || target == CANCELLED;
            case FULFILLING -> target == COMPLETED;
            case REJECTED, CANCELLED, COMPLETED -> false; // Terminal states
        };
    }

    /**
     * Returns true if Store Staff can freely edit items and quantities in this state.
     */
    public boolean isEditableByStore() {
        return this == DRAFT || this == SUBMITTED || this == REVISION_REQUESTED;
    }

    /**
     * Returns true if Store Staff can directly cancel this order.
     */
    public boolean isCancellableByStore() {
        return this == DRAFT || this == SUBMITTED || this == REVISION_REQUESTED;
    }

    /**
     * Returns true if this order counts as Confirmed Demand for Production Planning (BR-DEM-01).
     */
    public boolean isConfirmedDemand() {
        return this == APPROVED || this == FULFILLING;
    }
}
