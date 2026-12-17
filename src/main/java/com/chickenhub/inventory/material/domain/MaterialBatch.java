package com.chickenhub.inventory.material.domain;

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

/**
 * Material Batch Aggregate Root in Central Kitchen Warehouse.
 * Enforces BR-MAT-01 (Available = on_hand - reserved) and BR-MAT-02 (0 <= reserved <= on_hand).
 */
@Entity
@Table(name = "material_batches", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"kitchen_warehouse_id", "material_id", "batch_number"})
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MaterialBatch extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "kitchen_warehouse_id", nullable = false)
    private Long kitchenWarehouseId;

    @Column(name = "material_id", nullable = false)
    private Long materialId;

    @Column(name = "batch_number", nullable = false, length = 50)
    private String batchNumber;

    @Column(name = "received_date", nullable = false)
    private LocalDate receivedDate;

    @Column(name = "expiry_date", nullable = false)
    private LocalDate expiryDate;

    @Column(name = "received_quantity", nullable = false, precision = 18, scale = 3)
    private BigDecimal receivedQuantity;

    @Column(name = "on_hand_quantity", nullable = false, precision = 18, scale = 3)
    private BigDecimal onHandQuantity;

    @Column(name = "reserved_quantity", nullable = false, precision = 18, scale = 3)
    private BigDecimal reservedQuantity = MoneyUtils.ZERO_QUANTITY;

    public MaterialBatch(Long kitchenWarehouseId, Long materialId, String batchNumber,
                         LocalDate receivedDate, LocalDate expiryDate, BigDecimal receivedQuantity) {
        if (kitchenWarehouseId == null || materialId == null) {
            throw new DomainRuleViolationException("Kitchen warehouse ID và Material ID không được để trống");
        }
        if (batchNumber == null || batchNumber.trim().isEmpty()) {
            throw new DomainRuleViolationException("Mã lô nguyên liệu (batch_number) không được để trống");
        }
        if (receivedDate == null || expiryDate == null || expiryDate.isBefore(receivedDate)) {
            throw new DomainRuleViolationException("Hạn sử dụng lô nguyên liệu phải lớn hơn hoặc bằng ngày nhập kho");
        }
        if (MoneyUtils.isZeroOrNegative(receivedQuantity)) {
            throw new DomainRuleViolationException("Số lượng nhập kho phải lớn hơn 0");
        }

        BigDecimal normalizedQty = MoneyUtils.roundQuantity(receivedQuantity);
        this.kitchenWarehouseId = kitchenWarehouseId;
        this.materialId = materialId;
        this.batchNumber = batchNumber.trim().toUpperCase();
        this.receivedDate = receivedDate;
        this.expiryDate = expiryDate;
        this.receivedQuantity = normalizedQty;
        this.onHandQuantity = normalizedQty;
        this.reservedQuantity = MoneyUtils.ZERO_QUANTITY;
    }

    public BigDecimal getAvailableQuantity() {
        return MoneyUtils.roundQuantity(this.onHandQuantity.subtract(this.reservedQuantity));
    }

    public boolean isExpired(LocalDate asOfDate) {
        LocalDate reference = asOfDate != null ? asOfDate : LocalDate.now();
        return this.expiryDate.isBefore(reference);
    }

    /**
     * Reserves material quantity (does NOT decrease on_hand_quantity, per OBR-07).
     */
    public void reserve(BigDecimal quantity, LocalDate asOfDate) {
        if (MoneyUtils.isZeroOrNegative(quantity)) {
            throw new DomainRuleViolationException("Số lượng phong tỏa phải lớn hơn 0");
        }
        if (isExpired(asOfDate)) {
            throw new BaseException(ErrorCode.BATCH_EXPIRED,
                    "Lô nguyên liệu " + this.batchNumber + " đã hết hạn (" + this.expiryDate + ")");
        }
        BigDecimal normalized = MoneyUtils.roundQuantity(quantity);
        if (getAvailableQuantity().compareTo(normalized) < 0) {
            throw new BaseException(ErrorCode.MATERIAL_INSUFFICIENT_AVAILABLE,
                    "Lô " + this.batchNumber + " chỉ còn khả dụng " + getAvailableQuantity() + ", không đủ " + normalized);
        }
        this.reservedQuantity = MoneyUtils.roundQuantity(this.reservedQuantity.add(normalized));
        assertStockInvariants();
    }

    /**
     * Physical stock deduction at Start Production (BR-MAT-03, OBR-07).
     */
    public void consumeReserved(BigDecimal quantity) {
        if (MoneyUtils.isZeroOrNegative(quantity)) {
            throw new DomainRuleViolationException("Số lượng xuất kho phải lớn hơn 0");
        }
        BigDecimal normalized = MoneyUtils.roundQuantity(quantity);
        if (this.reservedQuantity.compareTo(normalized) < 0 || this.onHandQuantity.compareTo(normalized) < 0) {
            throw new BaseException(ErrorCode.INVENTORY_NEGATIVE_STOCK,
                    "Lô " + this.batchNumber + " không đủ tồn kho/phong tỏa để xuất " + normalized);
        }
        this.reservedQuantity = MoneyUtils.roundQuantity(this.reservedQuantity.subtract(normalized));
        this.onHandQuantity = MoneyUtils.roundQuantity(this.onHandQuantity.subtract(normalized));
        assertStockInvariants();
    }

    /**
     * Releases reservation back to available pool upon Plan cancellation.
     */
    public void releaseReserved(BigDecimal quantity) {
        if (MoneyUtils.isZeroOrNegative(quantity)) {
            throw new DomainRuleViolationException("Số lượng giải phóng phải lớn hơn 0");
        }
        BigDecimal normalized = MoneyUtils.roundQuantity(quantity);
        if (this.reservedQuantity.compareTo(normalized) < 0) {
            throw new BaseException(ErrorCode.INVENTORY_NEGATIVE_STOCK,
                    "Không thể giải phóng quá số lượng đang phong tỏa trên lô " + this.batchNumber);
        }
        this.reservedQuantity = MoneyUtils.roundQuantity(this.reservedQuantity.subtract(normalized));
        assertStockInvariants();
    }

    /**
     * Returns unused material back to physical on-hand stock at Complete Production variance reconciliation (OBR-07, BR-MAT-09).
     */
    public void returnUnused(BigDecimal quantity) {
        if (MoneyUtils.isZeroOrNegative(quantity)) {
            throw new DomainRuleViolationException("Số lượng hoàn trả kho phải lớn hơn 0");
        }
        BigDecimal normalized = MoneyUtils.roundQuantity(quantity);
        this.onHandQuantity = MoneyUtils.roundQuantity(this.onHandQuantity.add(normalized));
        assertStockInvariants();
    }

    /**
     * Deducts additional unreserved material from available stock when actual production usage exceeds issued quantity (OBR-07, BR-MAT-09).
     */
    public void deductUnreserved(BigDecimal quantity, LocalDate asOfDate) {
        if (MoneyUtils.isZeroOrNegative(quantity)) {
            throw new DomainRuleViolationException("Số lượng điều chỉnh xuất thêm phải lớn hơn 0");
        }
        if (isExpired(asOfDate)) {
            throw new BaseException(ErrorCode.BATCH_EXPIRED,
                    "Lô nguyên liệu " + this.batchNumber + " đã hết hạn (" + this.expiryDate + ")");
        }
        BigDecimal normalized = MoneyUtils.roundQuantity(quantity);
        if (getAvailableQuantity().compareTo(normalized) < 0) {
            throw new BaseException(ErrorCode.MATERIAL_INSUFFICIENT_AVAILABLE,
                    "Lô " + this.batchNumber + " chỉ còn khả dụng " + getAvailableQuantity() + ", không đủ xuất bổ sung " + normalized);
        }
        this.onHandQuantity = MoneyUtils.roundQuantity(this.onHandQuantity.subtract(normalized));
        assertStockInvariants();
    }

    /**
     * Disposes damaged or expired unreserved material from on-hand stock (FR-MAT-009).
     */
    public void dispose(BigDecimal quantity) {
        if (MoneyUtils.isZeroOrNegative(quantity)) {
            throw new DomainRuleViolationException("Số lượng hủy tồn kho phải lớn hơn 0");
        }
        BigDecimal normalized = MoneyUtils.roundQuantity(quantity);
        if (getAvailableQuantity().compareTo(normalized) < 0) {
            throw new BaseException(ErrorCode.INVENTORY_NEGATIVE_STOCK,
                    "Lô " + this.batchNumber + " chỉ còn khả dụng " + getAvailableQuantity() + ", không thể hủy " + normalized);
        }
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
