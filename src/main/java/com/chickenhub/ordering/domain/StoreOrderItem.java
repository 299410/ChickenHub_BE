package com.chickenhub.ordering.domain;

import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.util.MoneyUtils;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

/**
 * Line item entity within a Store Order.
 * Enforces distinction between requested demand and coordinator-approved commitment.
 */
@Entity
@Table(name = "store_order_items")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StoreOrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private StoreOrder order;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "uom_id", nullable = false)
    private Long uomId;

    @Column(name = "requested_quantity", nullable = false, precision = 18, scale = 3)
    private BigDecimal requestedQuantity;

    @Column(name = "approved_quantity", precision = 18, scale = 3)
    private BigDecimal approvedQuantity;

    /**
     * Snapshotted unit price frozen upon Coordinator approval.
     */
    @Column(name = "unit_price_snapshot", precision = 18, scale = 2)
    private BigDecimal unitPriceSnapshot;

    @Column(name = "line_total", precision = 18, scale = 2)
    private BigDecimal lineTotal;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public StoreOrderItem(StoreOrder order, Long productId, Long uomId, BigDecimal requestedQuantity) {
        if (order == null) {
            throw new DomainRuleViolationException("Order reference cannot be null");
        }
        if (productId == null) {
            throw new DomainRuleViolationException("Product ID cannot be null");
        }
        if (uomId == null) {
            throw new DomainRuleViolationException("UoM ID cannot be null");
        }
        validateRequestedQuantity(requestedQuantity);

        this.order = order;
        this.productId = productId;
        this.uomId = uomId;
        this.requestedQuantity = requestedQuantity.setScale(3, RoundingMode.HALF_UP);
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public void updateRequestedQuantity(BigDecimal newRequestedQuantity) {
        validateRequestedQuantity(newRequestedQuantity);
        this.requestedQuantity = newRequestedQuantity.setScale(3, RoundingMode.HALF_UP);
        this.updatedAt = Instant.now();
    }

    /**
     * Approves this item with committed quantity and snapshots the immutable unit price (BR-ORD-09, BR-ORD-10).
     */
    public void approve(BigDecimal approvedQty, BigDecimal currentCatalogPrice) {
        if (currentCatalogPrice == null || currentCatalogPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new DomainRuleViolationException("Current catalog price must be non-negative");
        }

        BigDecimal finalApprovedQty = approvedQty != null ? approvedQty : this.requestedQuantity;
        if (finalApprovedQty.compareTo(BigDecimal.ZERO) < 0) {
            throw new DomainRuleViolationException("Approved quantity cannot be negative");
        }
        if (finalApprovedQty.compareTo(this.requestedQuantity) > 0) {
            throw new DomainRuleViolationException("Approved quantity (" + finalApprovedQty 
                    + ") cannot exceed requested quantity (" + this.requestedQuantity + ")");
        }

        this.approvedQuantity = finalApprovedQty.setScale(3, RoundingMode.HALF_UP);
        this.unitPriceSnapshot = currentCatalogPrice.setScale(2, RoundingMode.HALF_UP);
        this.lineTotal = MoneyUtils.multiply(this.unitPriceSnapshot, this.approvedQuantity);
        this.updatedAt = Instant.now();
    }

    private void validateRequestedQuantity(BigDecimal quantity) {
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new DomainRuleViolationException("Requested quantity must be strictly greater than zero");
        }
    }
}
