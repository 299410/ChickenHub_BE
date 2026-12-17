package com.chickenhub.inventory.finishedgoods.domain;

import com.chickenhub.shared.auditing.BaseAuditableEntity;
import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.exception.ErrorCode;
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
     * Checks whether the batch has already expired as of the given date.
     */
    public boolean isExpired(LocalDate asOfDate) {
        LocalDate ref = asOfDate != null ? asOfDate : LocalDate.now();
        return this.expiryDate.isBefore(ref);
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

    /**
     * Reserves finished goods for a StoreOrderItem / Shipment without decreasing on_hand_quantity (BR-FGI-03).
     * Hard-blocks expired batches and batches violating MRSL (FR-FGI-004, FR-FGI-006).
     */
    public void reserve(BigDecimal quantity, LocalDate plannedDeliveryDate, int mrslDays) {
        if (MoneyUtils.isZeroOrNegative(quantity)) {
            throw new DomainRuleViolationException("Số lượng phong tỏa thành phẩm phải lớn hơn 0");
        }
        if (isExpired(LocalDate.now())) {
            throw new BaseException(ErrorCode.BATCH_EXPIRED,
                    "Lô thành phẩm " + this.batchNumber + " đã hết hạn (" + this.expiryDate + "), không được phép xuất kho");
        }
        if (!isEligibleForDelivery(plannedDeliveryDate, mrslDays)) {
            throw new BaseException(ErrorCode.MRSL_VIOLATION_EXPIRY_TOO_SHORT,
                    String.format("Lô thành phẩm %s (HSD %s) vi phạm MRSL (%d ngày) cho ngày giao %s",
                            this.batchNumber, this.expiryDate, mrslDays, plannedDeliveryDate));
        }
        BigDecimal normalized = MoneyUtils.roundQuantity(quantity);
        if (getAvailableQuantity().compareTo(normalized) < 0) {
            throw new BaseException(ErrorCode.FG_INSUFFICIENT_AVAILABLE,
                    "Lô thành phẩm " + this.batchNumber + " chỉ còn khả dụng " + getAvailableQuantity() + ", không đủ " + normalized);
        }
        this.reservedQuantity = MoneyUtils.roundQuantity(this.reservedQuantity.add(normalized));
        assertStockInvariants();
    }

    /**
     * Releases a previously reserved quantity back to available pool (BR-FGI-02).
     */
    public void releaseReserved(BigDecimal quantity) {
        if (MoneyUtils.isZeroOrNegative(quantity)) {
            throw new DomainRuleViolationException("Số lượng giải phóng phải lớn hơn 0");
        }
        BigDecimal normalized = MoneyUtils.roundQuantity(quantity);
        if (this.reservedQuantity.compareTo(normalized) < 0) {
            throw new BaseException(ErrorCode.INVENTORY_NEGATIVE_STOCK,
                    "Không thể giải phóng quá số lượng đang phong tỏa trên lô thành phẩm " + this.batchNumber);
        }
        this.reservedQuantity = MoneyUtils.roundQuantity(this.reservedQuantity.subtract(normalized));
        assertStockInvariants();
    }

    /**
     * Atomic outbound deduction at Shipment Dispatch (BR-FGI-07, FR-SHP-005, FR-SHP-006).
     * Re-validates expiry and MRSL immediately before physical stock deduction.
     */
    public void dispatchReserved(BigDecimal quantity, LocalDate plannedDeliveryDate, int mrslDays) {
        if (MoneyUtils.isZeroOrNegative(quantity)) {
            throw new DomainRuleViolationException("Số lượng xuất kho thành phẩm phải lớn hơn 0");
        }
        if (isExpired(LocalDate.now())) {
            throw new BaseException(ErrorCode.BATCH_EXPIRED,
                    "Lô thành phẩm " + this.batchNumber + " đã hết hạn (" + this.expiryDate + "), chặn xuất kho");
        }
        if (!isEligibleForDelivery(plannedDeliveryDate, mrslDays)) {
            throw new BaseException(ErrorCode.MRSL_VIOLATION_EXPIRY_TOO_SHORT,
                    String.format("Lô thành phẩm %s (HSD %s) không còn đạt MRSL (%d ngày) tại ngày giao %s",
                            this.batchNumber, this.expiryDate, mrslDays, plannedDeliveryDate));
        }
        BigDecimal normalized = MoneyUtils.roundQuantity(quantity);
        if (this.reservedQuantity.compareTo(normalized) < 0 || this.onHandQuantity.compareTo(normalized) < 0) {
            throw new BaseException(ErrorCode.INVENTORY_NEGATIVE_STOCK,
                    "Lô thành phẩm " + this.batchNumber + " không đủ tồn kho/phong tỏa để xuất " + normalized);
        }
        this.reservedQuantity = MoneyUtils.roundQuantity(this.reservedQuantity.subtract(normalized));
        this.onHandQuantity = MoneyUtils.roundQuantity(this.onHandQuantity.subtract(normalized));
        assertStockInvariants();
    }

    private void assertStockInvariants() {
        if (this.onHandQuantity.compareTo(BigDecimal.ZERO) < 0
                || this.reservedQuantity.compareTo(BigDecimal.ZERO) < 0
                || this.reservedQuantity.compareTo(this.onHandQuantity) > 0) {
            throw new BaseException(ErrorCode.INVENTORY_NEGATIVE_STOCK);
        }
    }
}
