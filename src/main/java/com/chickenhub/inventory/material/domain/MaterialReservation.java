package com.chickenhub.inventory.material.domain;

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
 * Material Reservation linking a ProductionPlan to a specific MaterialBatch.
 * Lifecycle: ACTIVE -> CONSUMED (Start Production) | RELEASED (Cancel Plan).
 */
@Entity
@Table(name = "material_reservations")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MaterialReservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "production_plan_id", nullable = false)
    private Long productionPlanId;

    @Column(name = "material_batch_id", nullable = false)
    private Long materialBatchId;

    @Column(name = "material_id", nullable = false)
    private Long materialId;

    @Column(name = "reserved_quantity", nullable = false, precision = 18, scale = 3)
    private BigDecimal reservedQuantity;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ReservationStatus status = ReservationStatus.ACTIVE;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public MaterialReservation(Long productionPlanId, Long materialBatchId, Long materialId, BigDecimal reservedQuantity) {
        if (productionPlanId == null || materialBatchId == null || materialId == null) {
            throw new DomainRuleViolationException("Thiếu thông tin liên kết khi tạo MaterialReservation");
        }
        if (MoneyUtils.isZeroOrNegative(reservedQuantity)) {
            throw new DomainRuleViolationException("Số lượng phong tỏa phải lớn hơn 0");
        }
        this.productionPlanId = productionPlanId;
        this.materialBatchId = materialBatchId;
        this.materialId = materialId;
        this.reservedQuantity = MoneyUtils.roundQuantity(reservedQuantity);
        this.status = ReservationStatus.ACTIVE;
        this.createdAt = Instant.now();
    }

    public void consume() {
        if (this.status != ReservationStatus.ACTIVE) {
            throw new DomainRuleViolationException("Chỉ có thể tiêu thụ reservation ở trạng thái ACTIVE");
        }
        this.status = ReservationStatus.CONSUMED;
    }

    public void release() {
        if (this.status != ReservationStatus.ACTIVE) {
            throw new DomainRuleViolationException("Chỉ có thể giải phóng reservation ở trạng thái ACTIVE");
        }
        this.status = ReservationStatus.RELEASED;
    }
}
