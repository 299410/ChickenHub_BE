package com.chickenhub.inventory.finishedgoods.domain;

import com.chickenhub.shared.auditing.BaseAuditableEntity;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.util.MoneyUtils;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Finished Goods Batch Aggregate Root produced by a ProductionPlan (BR-FGI-01).
 */
@Entity
@Table(name = "finished_goods_batches", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"kitchen_warehouse_id", "product_id", "batch_number"})
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class FinishedGoodsBatch extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "kitchen_warehouse_id", nullable = false)
    private Long kitchenWarehouseId;

    @Column(name = "production_plan_id", nullable = false)
    private Long productionPlanId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "batch_number", nullable = false, length = 50)
    private String batchNumber;

    @Column(name = "production_date", nullable = false)
    private LocalDate productionDate;

    @Column(name = "expiry_date", nullable = false)
    private LocalDate expiryDate;

    @Column(name = "produced_quantity", nullable = false, precision = 18, scale = 3)
    private BigDecimal producedQuantity;

    @Column(name = "on_hand_quantity", nullable = false, precision = 18, scale = 3)
    private BigDecimal onHandQuantity;

    @Column(name = "reserved_quantity", nullable = false, precision = 18, scale = 3)
    private BigDecimal reservedQuantity = MoneyUtils.ZERO_QUANTITY;

    public FinishedGoodsBatch(Long kitchenWarehouseId, Long productionPlanId, Long productId,
                              String batchNumber, LocalDate productionDate, LocalDate expiryDate,
                              BigDecimal producedQuantity) {
        if (kitchenWarehouseId == null || productionPlanId == null || productId == null) {
            throw new DomainRuleViolationException("Thiếu thông tin liên kết khi tạo Lô thành phẩm");
        }
        if (batchNumber == null || batchNumber.trim().isEmpty()) {
            throw new DomainRuleViolationException("Mã lô thành phẩm không được để trống");
        }
        if (productionDate == null || expiryDate == null || expiryDate.isBefore(productionDate)) {
            throw new DomainRuleViolationException("Hạn sử dụng thành phẩm phải lớn hơn hoặc bằng ngày sản xuất");
        }
        if (MoneyUtils.isZeroOrNegative(producedQuantity)) {
            throw new DomainRuleViolationException("Số lượng thành phẩm sản xuất phải lớn hơn 0");
        }

        BigDecimal normalizedQty = MoneyUtils.roundQuantity(producedQuantity);
        this.kitchenWarehouseId = kitchenWarehouseId;
        this.productionPlanId = productionPlanId;
        this.productId = productId;
        this.batchNumber = batchNumber.trim().toUpperCase();
        this.productionDate = productionDate;
        this.expiryDate = expiryDate;
        this.producedQuantity = normalizedQty;
        this.onHandQuantity = normalizedQty;
        this.reservedQuantity = MoneyUtils.ZERO_QUANTITY;
    }

    public BigDecimal getAvailableQuantity() {
        return MoneyUtils.roundQuantity(this.onHandQuantity.subtract(this.reservedQuantity));
    }

    /**
     * Checks MRSL eligibility: expiry_date - delivery_date >= mrslDays (OBR-05, BR-FGI-03).
     */
    public boolean isEligibleForDelivery(LocalDate plannedDeliveryDate, int mrslDays) {
        if (plannedDeliveryDate == null) {
            return false;
        }
        long remainingDays = ChronoUnit.DAYS.between(plannedDeliveryDate, this.expiryDate);
        return remainingDays >= mrslDays;
    }
}
