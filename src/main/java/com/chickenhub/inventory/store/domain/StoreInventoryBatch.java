package com.chickenhub.inventory.store.domain;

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
 * Store Inventory Batch Aggregate Root (BR-SINV-01..04).
 * Preserves mandatory traceability to source_finished_goods_batch_id.
 * On-hand ONLY increases from Accepted Quantity, approved ACCEPT_EXTRA, or controlled adjustment.
 */
@Entity
@Table(name = "store_inventory_batches", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"store_warehouse_id", "source_finished_goods_batch_id"})
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StoreInventoryBatch extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "store_id", nullable = false)
    private Long storeId;

    @Column(name = "store_warehouse_id", nullable = false)
    private Long storeWarehouseId;

    @Column(name = "source_finished_goods_batch_id", nullable = false)
    private Long sourceFinishedGoodsBatchId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "batch_number", nullable = false, length = 50)
    private String batchNumber;

    @Column(name = "expiry_date", nullable = false)
    private LocalDate expiryDate;

    @Column(name = "on_hand_quantity", nullable = false, precision = 18, scale = 3)
    private BigDecimal onHandQuantity = MoneyUtils.ZERO_QUANTITY;

    public StoreInventoryBatch(Long storeId, Long storeWarehouseId, Long sourceFinishedGoodsBatchId,
                               Long productId, String batchNumber, LocalDate expiryDate) {
        if (storeId == null || storeWarehouseId == null || sourceFinishedGoodsBatchId == null || productId == null) {
            throw new DomainRuleViolationException("Thiếu thông tin liên kết truy xuất nguồn gốc khi tạo StoreInventoryBatch");
        }
        this.storeId = storeId;
        this.storeWarehouseId = storeWarehouseId;
        this.sourceFinishedGoodsBatchId = sourceFinishedGoodsBatchId;
        this.productId = productId;
        this.batchNumber = batchNumber != null ? batchNumber.trim().toUpperCase() : ("FG-" + sourceFinishedGoodsBatchId);
        this.expiryDate = expiryDate != null ? expiryDate : LocalDate.now().plusDays(1);
        this.onHandQuantity = MoneyUtils.ZERO_QUANTITY;
    }

    public void recordReceipt(BigDecimal acceptedQuantity) {
        if (MoneyUtils.isZeroOrNegative(acceptedQuantity)) {
            throw new DomainRuleViolationException("Số lượng nhập kho cửa hàng phải lớn hơn 0");
        }
        this.onHandQuantity = MoneyUtils.roundQuantity(this.onHandQuantity.add(acceptedQuantity));
    }

    public void adjustOut(BigDecimal quantity) {
        if (MoneyUtils.isZeroOrNegative(quantity)) {
            throw new DomainRuleViolationException("Số lượng xuất/hủy kho cửa hàng phải lớn hơn 0");
        }
        BigDecimal normalized = MoneyUtils.roundQuantity(quantity);
        if (this.onHandQuantity.compareTo(normalized) < 0) {
            throw new BaseException(ErrorCode.INVENTORY_NEGATIVE_STOCK,
                    "Tồn kho cửa hàng lô " + this.batchNumber + " chỉ còn " + this.onHandQuantity + ", không thể trừ " + normalized);
        }
        this.onHandQuantity = MoneyUtils.roundQuantity(this.onHandQuantity.subtract(normalized));
    }
}
