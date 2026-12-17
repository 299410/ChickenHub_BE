package com.chickenhub.ordering.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Immutable audit trail for all order state transitions.
 */
@Entity
@Table(name = "store_order_status_history")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StoreOrderStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", nullable = false, length = 30)
    private StoreOrderStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", nullable = false, length = 30)
    private StoreOrderStatus toStatus;

    @Column(name = "changed_by")
    private Long changedBy;

    @Column(name = "changed_by_email", length = 150)
    private String changedByEmail;

    @Column(name = "reason", length = 1000)
    private String reason;

    @Column(name = "changed_at", nullable = false, updatable = false)
    private Instant changedAt = Instant.now();

    public StoreOrderStatusHistory(Long orderId, StoreOrderStatus fromStatus, StoreOrderStatus toStatus,
                                   Long changedBy, String changedByEmail, String reason) {
        this.orderId = orderId;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.changedBy = changedBy;
        this.changedByEmail = changedByEmail;
        this.reason = reason;
        this.changedAt = Instant.now();
    }
}
