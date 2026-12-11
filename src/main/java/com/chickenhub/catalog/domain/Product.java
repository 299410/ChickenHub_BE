package com.chickenhub.catalog.domain;

import com.chickenhub.shared.auditing.BaseAuditableEntity;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.util.MoneyUtils;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Finished goods product catalog entity.
 * Defines wholesale pricing and critical MRSL shelf-life invariants.
 */
@Entity
@Table(name = "products")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Product extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_code", nullable = false, unique = true, length = 50)
    private String productCode;

    @Column(name = "category_id", nullable = false)
    private Long categoryId;

    @Column(name = "uom_id", nullable = false)
    private Long uomId;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "current_price", nullable = false, precision = 18, scale = 2)
    private BigDecimal currentPrice;

    /**
     * Total shelf life from production date (in days).
     */
    @Column(name = "shelf_life_days", nullable = false)
    private int shelfLifeDays;

    /**
     * Minimum Remaining Shelf Life (MRSL in days) required when dispatched to stores.
     */
    @Column(name = "minimum_remaining_shelf_life_days", nullable = false)
    private int minimumRemainingShelfLifeDays;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "ACTIVE";

    @Column(name = "orderable", nullable = false)
    private boolean orderable = true;

    /**
     * Product-level Safety Stock target at Central Kitchen Warehouse (OBR-03, BR-PRD-06).
     */
    @Column(name = "safety_stock_target", nullable = false, precision = 18, scale = 3)
    private BigDecimal safetyStockTarget = MoneyUtils.ZERO_QUANTITY;

    /**
     * Product-level max daily production capacity guardrail (OBR-04, BR-PRD-10).
     * Null means fallback to global default capacity configuration.
     */
    @Column(name = "daily_capacity_limit", precision = 18, scale = 3)
    private BigDecimal dailyCapacityLimit;

    public Product(String productCode, Long categoryId, Long uomId, String name, String description,
                   BigDecimal currentPrice, int shelfLifeDays, int minimumRemainingShelfLifeDays) {
        if (shelfLifeDays <= 0) {
            throw new DomainRuleViolationException("Tổng hạn sử dụng (shelf_life_days) phải lớn hơn 0");
        }
        if (minimumRemainingShelfLifeDays < 0 || minimumRemainingShelfLifeDays > shelfLifeDays) {
            throw new DomainRuleViolationException("Hạn dùng tối thiểu xuất kho (MRSL) phải trong khoảng [0, " + shelfLifeDays + "] ngày");
        }
        if (MoneyUtils.isZeroOrNegative(currentPrice) && currentPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new DomainRuleViolationException("Đơn giá bán buôn không được nhỏ hơn 0");
        }

        this.productCode = productCode.trim().toUpperCase();
        this.categoryId = categoryId;
        this.uomId = uomId;
        this.name = name.trim();
        this.description = description;
        this.currentPrice = MoneyUtils.roundMoney(currentPrice);
        this.shelfLifeDays = shelfLifeDays;
        this.minimumRemainingShelfLifeDays = minimumRemainingShelfLifeDays;
        this.status = "ACTIVE";
        this.orderable = true;
    }

    public void updatePrice(BigDecimal newPrice) {
        if (newPrice == null || newPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new DomainRuleViolationException("Đơn giá niêm yết không hợp lệ");
        }
        this.currentPrice = MoneyUtils.roundMoney(newPrice);
    }

    public void updateDetails(String name, String description, Long categoryId, Long uomId) {
        if (name != null && !name.isBlank()) {
            this.name = name.trim();
        }
        if (description != null) {
            this.description = description.trim();
        }
        if (categoryId != null) {
            this.categoryId = categoryId;
        }
        if (uomId != null) {
            this.uomId = uomId;
        }
    }

    public void updateShelfLifePolicy(int shelfLifeDays, int minimumRemainingShelfLifeDays) {
        if (shelfLifeDays <= 0 || minimumRemainingShelfLifeDays < 0 || minimumRemainingShelfLifeDays > shelfLifeDays) {
            throw new DomainRuleViolationException("Chính sách hạn dùng (MRSL) không hợp lệ");
        }
        this.shelfLifeDays = shelfLifeDays;
        this.minimumRemainingShelfLifeDays = minimumRemainingShelfLifeDays;
    }

    public void updatePlanningPolicy(BigDecimal safetyStockTarget, BigDecimal dailyCapacityLimit) {
        if (safetyStockTarget != null && safetyStockTarget.compareTo(BigDecimal.ZERO) < 0) {
            throw new DomainRuleViolationException("Định mức tồn kho an toàn (Safety Stock) không được âm");
        }
        if (dailyCapacityLimit != null && MoneyUtils.isZeroOrNegative(dailyCapacityLimit)) {
            throw new DomainRuleViolationException("Trần công suất ngày (Daily Capacity Limit) phải lớn hơn 0");
        }
        this.safetyStockTarget = safetyStockTarget != null ? MoneyUtils.roundQuantity(safetyStockTarget) : MoneyUtils.ZERO_QUANTITY;
        this.dailyCapacityLimit = dailyCapacityLimit != null ? MoneyUtils.roundQuantity(dailyCapacityLimit) : null;
    }

    public void setOrderable(boolean orderable) {
        this.orderable = orderable;
    }

    public void activate() {
        this.status = "ACTIVE";
    }

    public void deactivate() {
        this.status = "INACTIVE";
        this.orderable = false;
    }
}
