package com.chickenhub.production.domain;

import com.chickenhub.shared.auditing.BaseAuditableEntity;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Audited priority override for limited-supply allocation (OBR-01, FR-DEM-004).
 */
@Entity
@Table(name = "allocation_priority_overrides")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AllocationPriorityOverride extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "store_order_item_id", nullable = false, unique = true)
    private Long storeOrderItemId;

    @Column(name = "priority_rank", nullable = false)
    private int priorityRank;

    @Column(name = "override_by_user_id", nullable = false)
    private Long overrideByUserId;

    @Column(name = "override_by_email", nullable = false, length = 150)
    private String overrideByEmail;

    @Column(name = "override_reason", nullable = false, length = 500)
    private String overrideReason;

    @Column(name = "override_at", nullable = false)
    private Instant overrideAt;

    public AllocationPriorityOverride(Long storeOrderItemId, int priorityRank,
                                      Long overrideByUserId, String overrideByEmail, String overrideReason) {
        if (storeOrderItemId == null) {
            throw new DomainRuleViolationException("StoreOrderItem ID không được để trống");
        }
        if (priorityRank <= 0) {
            throw new DomainRuleViolationException("Thứ tự ưu tiên (priorityRank) phải lớn hơn 0");
        }
        if (overrideReason == null || overrideReason.trim().isEmpty()) {
            throw new DomainRuleViolationException("Lý do ghi đè thứ tự ưu tiên phân bổ là bắt buộc (OBR-01)");
        }
        this.storeOrderItemId = storeOrderItemId;
        this.priorityRank = priorityRank;
        this.overrideByUserId = overrideByUserId;
        this.overrideByEmail = overrideByEmail;
        this.overrideReason = overrideReason.trim();
        this.overrideAt = Instant.now();
    }

    public void updateOverride(int priorityRank, Long overrideByUserId, String overrideByEmail, String overrideReason) {
        if (priorityRank <= 0) {
            throw new DomainRuleViolationException("Thứ tự ưu tiên (priorityRank) phải lớn hơn 0");
        }
        if (overrideReason == null || overrideReason.trim().isEmpty()) {
            throw new DomainRuleViolationException("Lý do ghi đè thứ tự ưu tiên phân bổ là bắt buộc (OBR-01)");
        }
        this.priorityRank = priorityRank;
        this.overrideByUserId = overrideByUserId;
        this.overrideByEmail = overrideByEmail;
        this.overrideReason = overrideReason.trim();
        this.overrideAt = Instant.now();
    }
}
