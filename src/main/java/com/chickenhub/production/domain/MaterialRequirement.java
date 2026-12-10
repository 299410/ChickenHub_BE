package com.chickenhub.production.domain;

import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.util.MoneyUtils;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Immutable BOM material requirement snapshot captured when creating a ProductionPlan (BR-PRD-02).
 * Also records optional actualConsumedQuantity upon completion for variance reconciliation (BR-MAT-04).
 */
@Entity
@Table(name = "material_requirements", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"production_plan_id", "material_id"})
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MaterialRequirement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "production_plan_id", nullable = false)
    private ProductionPlan productionPlan;

    @Column(name = "material_id", nullable = false)
    private Long materialId;

    @Column(name = "required_quantity", nullable = false, precision = 18, scale = 3)
    private BigDecimal requiredQuantity;

    @Column(name = "actual_consumed_quantity", precision = 18, scale = 3)
    private BigDecimal actualConsumedQuantity;

    public MaterialRequirement(ProductionPlan productionPlan, Long materialId, BigDecimal requiredQuantity) {
        if (productionPlan == null || materialId == null) {
            throw new DomainRuleViolationException("Thiếu thông tin liên kết khi snapshot định mức nguyên liệu");
        }
        if (MoneyUtils.isZeroOrNegative(requiredQuantity)) {
            throw new DomainRuleViolationException("Định mức nguyên liệu yêu cầu phải lớn hơn 0");
        }
        this.productionPlan = productionPlan;
        this.materialId = materialId;
        this.requiredQuantity = MoneyUtils.roundQuantity(requiredQuantity);
    }

    public void recordActualConsumption(BigDecimal actualQuantity) {
        if (actualQuantity == null || actualQuantity.compareTo(BigDecimal.ZERO) < 0) {
            throw new DomainRuleViolationException("Số lượng tiêu hao thực tế không được âm");
        }
        this.actualConsumedQuantity = MoneyUtils.roundQuantity(actualQuantity);
    }

    public BigDecimal getVarianceQuantity() {
        if (this.actualConsumedQuantity == null) {
            return null;
        }
        return MoneyUtils.roundQuantity(this.actualConsumedQuantity.subtract(this.requiredQuantity));
    }
}
