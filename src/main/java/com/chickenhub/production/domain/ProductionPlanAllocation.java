package com.chickenhub.production.domain;

import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.util.MoneyUtils;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Links a ProductionPlan to a specific approved/fulfilling StoreOrderItem.
 */
@Entity
@Table(name = "production_plan_allocations", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"production_plan_id", "store_order_item_id"})
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProductionPlanAllocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "production_plan_id", nullable = false)
    private ProductionPlan productionPlan;

    @Column(name = "store_order_item_id", nullable = false)
    private Long storeOrderItemId;

    @Column(name = "allocated_quantity", nullable = false, precision = 18, scale = 3)
    private BigDecimal allocatedQuantity;

    public ProductionPlanAllocation(ProductionPlan productionPlan, Long storeOrderItemId, BigDecimal allocatedQuantity) {
        if (productionPlan == null || storeOrderItemId == null) {
            throw new DomainRuleViolationException("Thiếu thông tin liên kết khi phân bổ đơn hàng vào kế hoạch sản xuất");
        }
        if (MoneyUtils.isZeroOrNegative(allocatedQuantity)) {
            throw new DomainRuleViolationException("Số lượng phân bổ sản xuất phải lớn hơn 0");
        }
        this.productionPlan = productionPlan;
        this.storeOrderItemId = storeOrderItemId;
        this.allocatedQuantity = MoneyUtils.roundQuantity(allocatedQuantity);
    }
}
