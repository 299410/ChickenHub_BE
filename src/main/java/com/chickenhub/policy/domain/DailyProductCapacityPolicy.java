package com.chickenhub.policy.domain;

import com.chickenhub.shared.auditing.BaseAuditableEntity;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.util.MoneyUtils;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Date-specific Product production capacity guardrail override (OBR-04, FR-POL-003).
 */
@Entity
@Table(name = "daily_product_capacity_policies", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"kitchen_warehouse_id", "product_id", "planned_date"})
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DailyProductCapacityPolicy extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "kitchen_warehouse_id", nullable = false)
    private Long kitchenWarehouseId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "planned_date", nullable = false)
    private LocalDate plannedDate;

    @Column(name = "max_quantity", nullable = false, precision = 18, scale = 3)
    private BigDecimal maxQuantity;

    public DailyProductCapacityPolicy(Long kitchenWarehouseId, Long productId, LocalDate plannedDate, BigDecimal maxQuantity) {
        if (kitchenWarehouseId == null || productId == null || plannedDate == null) {
            throw new DomainRuleViolationException("Thiếu thông tin Kho bếp, Sản phẩm hoặc Ngày kế hoạch");
        }
        updateMaxQuantity(maxQuantity);
        this.kitchenWarehouseId = kitchenWarehouseId;
        this.productId = productId;
        this.plannedDate = plannedDate;
    }

    public void updateMaxQuantity(BigDecimal maxQuantity) {
        if (MoneyUtils.isZeroOrNegative(maxQuantity)) {
            throw new DomainRuleViolationException("Trần công suất tối đa phải lớn hơn 0");
        }
        this.maxQuantity = MoneyUtils.roundQuantity(maxQuantity);
    }
}
