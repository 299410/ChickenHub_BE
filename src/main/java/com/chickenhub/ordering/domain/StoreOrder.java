package com.chickenhub.ordering.domain;

import com.chickenhub.shared.auditing.BaseAuditableEntity;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.util.MoneyUtils;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Store Order Aggregate Root.
 * Manages commercial supply chain orders placed by Franchise Stores and approved by Central Kitchen Coordinators.
 */
@Entity
@Table(name = "store_orders")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StoreOrder extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_number", nullable = false, unique = true, length = 50)
    private String orderNumber;

    @Column(name = "store_id", nullable = false)
    private Long storeId;

    @Column(name = "requested_delivery_date", nullable = false)
    private LocalDate requestedDeliveryDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private StoreOrderStatus status = StoreOrderStatus.DRAFT;

    @Column(name = "total_amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO.setScale(2);

    @Column(name = "note", length = 1000)
    private String note;

    @Column(name = "rejection_reason", length = 1000)
    private String rejectionReason;

    @Column(name = "cancellation_reason", length = 1000)
    private String cancellationReason;

    @Column(name = "revision_note", length = 1000)
    private String revisionNote;

    @Column(name = "cutoff_overridden", nullable = false)
    private boolean cutoffOverridden = false;

    @Column(name = "cutoff_override_reason", length = 500)
    private String cutoffOverrideReason;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @Column(name = "review_started_at")
    private Instant reviewStartedAt;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Column(name = "approved_by_user_id")
    private Long approvedByUserId;

    @Column(name = "approved_by_email", length = 150)
    private String approvedByEmail;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<StoreOrderItem> items = new ArrayList<>();

    public StoreOrder(String orderNumber, Long storeId, LocalDate requestedDeliveryDate, String note) {
        if (orderNumber == null || orderNumber.trim().isEmpty()) {
            throw new DomainRuleViolationException("Order number cannot be blank");
        }
        if (storeId == null) {
            throw new DomainRuleViolationException("Store ID cannot be null");
        }
        validateDeliveryDate(requestedDeliveryDate);

        this.orderNumber = orderNumber.trim();
        this.storeId = storeId;
        this.requestedDeliveryDate = requestedDeliveryDate;
        this.note = note;
        this.status = StoreOrderStatus.DRAFT;
        this.totalAmount = BigDecimal.ZERO.setScale(2);
    }

    public List<StoreOrderItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    /**
     * Adds an item to the order (BR-ORD-04).
     */
    public void addItem(Long productId, Long uomId, BigDecimal requestedQuantity) {
        assertStoreEditable();
        Optional<StoreOrderItem> existing = items.stream()
                .filter(i -> Objects.equals(i.getProductId(), productId))
                .findFirst();

        if (existing.isPresent()) {
            existing.get().updateRequestedQuantity(existing.get().getRequestedQuantity().add(requestedQuantity));
        } else {
            StoreOrderItem item = new StoreOrderItem(this, productId, uomId, requestedQuantity);
            this.items.add(item);
        }
    }

    /**
     * Removes an item by product ID.
     */
    public void removeItem(Long productId) {
        assertStoreEditable();
        items.removeIf(i -> Objects.equals(i.getProductId(), productId));
    }

    /**
     * Updates requested quantity of an item.
     */
    public void updateItemQuantity(Long productId, BigDecimal newRequestedQuantity) {
        assertStoreEditable();
        StoreOrderItem item = items.stream()
                .filter(i -> Objects.equals(i.getProductId(), productId))
                .findFirst()
                .orElseThrow(() -> new DomainRuleViolationException("Product not found in this order"));
        item.updateRequestedQuantity(newRequestedQuantity);
    }

    /**
     * Clears and replaces all line items.
     */
    public void clearItems() {
        assertStoreEditable();
        this.items.clear();
    }

    public void updateDeliveryDate(LocalDate newDeliveryDate) {
        assertStoreEditable();
        validateDeliveryDate(newDeliveryDate);
        this.requestedDeliveryDate = newDeliveryDate;
    }

    public void updateNote(String note) {
        assertStoreEditable();
        this.note = note;
    }

    /**
     * Submits order to Central Kitchen (BR-ORD-02).
     */
    public void submit() {
        if (!status.canTransitionTo(StoreOrderStatus.SUBMITTED)) {
            throw new DomainRuleViolationException("Cannot submit order currently in status " + status);
        }
        if (items.isEmpty()) {
            throw new DomainRuleViolationException("Order must contain at least one item before submission");
        }
        validateDeliveryDate(this.requestedDeliveryDate);

        this.status = StoreOrderStatus.SUBMITTED;
        this.submittedAt = Instant.now();
    }

    /**
     * Coordinator locks the order and starts review (BR-ORD-06).
     */
    public void startReview() {
        if (!status.canTransitionTo(StoreOrderStatus.UNDER_REVIEW)) {
            throw new DomainRuleViolationException("Cannot start review on order currently in status " + status);
        }
        this.status = StoreOrderStatus.UNDER_REVIEW;
        this.reviewStartedAt = Instant.now();
    }

    /**
     * Coordinator requests demand revision from Store (BR-ORD-07).
     */
    public void requestRevision(String note) {
        if (!status.canTransitionTo(StoreOrderStatus.REVISION_REQUESTED)) {
            throw new DomainRuleViolationException("Cannot request revision for order currently in status " + status);
        }
        if (note == null || note.trim().isEmpty()) {
            throw new DomainRuleViolationException("Revision note is required when requesting demand revision");
        }
        this.status = StoreOrderStatus.REVISION_REQUESTED;
        this.revisionNote = note.trim();
    }

    /**
     * Approves order, sets approved quantities and freezes immutable unit price snapshot (BR-ORD-08, BR-ORD-09, BR-ORD-10).
     */
    public void approve(Long coordinatorUserId, String coordinatorEmail,
                        Map<Long, BigDecimal> approvedQuantities,
                        Map<Long, BigDecimal> currentCatalogPrices) {
        approve(coordinatorUserId, coordinatorEmail, approvedQuantities, currentCatalogPrices, null);
    }

    /**
     * Approves order with BR-ORD-08 enforcement: Coordinator cannot silently reduce demand
     * without either a prior revision cycle or an explicit traceable adjustment agreement note.
     */
    public void approve(Long coordinatorUserId, String coordinatorEmail,
                        Map<Long, BigDecimal> approvedQuantities,
                        Map<Long, BigDecimal> currentCatalogPrices,
                        String adjustmentAgreementNote) {
        if (!status.canTransitionTo(StoreOrderStatus.APPROVED)) {
            throw new DomainRuleViolationException("Cannot approve order currently in status " + status);
        }
        if (items.isEmpty()) {
            throw new DomainRuleViolationException("Cannot approve an empty order");
        }

        boolean hasQuantityReduction = false;
        for (StoreOrderItem item : items) {
            BigDecimal approvedQty = approvedQuantities != null ? approvedQuantities.get(item.getProductId()) : null;
            if (approvedQty != null && approvedQty.compareTo(item.getRequestedQuantity()) < 0) {
                hasQuantityReduction = true;
                break;
            }
        }

        boolean hasPriorRevision = this.revisionNote != null && !this.revisionNote.trim().isEmpty();
        boolean hasAgreementNote = adjustmentAgreementNote != null && !adjustmentAgreementNote.trim().isEmpty();
        if (hasQuantityReduction && !hasPriorRevision && !hasAgreementNote) {
            throw new DomainRuleViolationException(
                    "Không được âm thầm giảm số lượng đặt hàng (BR-ORD-08). Vui lòng gửi yêu cầu điều chỉnh (REVISION_REQUESTED) hoặc cung cấp bằng chứng thỏa thuận (adjustmentAgreementNote)."
            );
        }

        BigDecimal calculatedTotal = BigDecimal.ZERO.setScale(2);
        for (StoreOrderItem item : items) {
            BigDecimal price = currentCatalogPrices.get(item.getProductId());
            if (price == null) {
                throw new DomainRuleViolationException("Current catalog price not provided for product ID: " + item.getProductId());
            }

            BigDecimal approvedQty = approvedQuantities != null ? approvedQuantities.get(item.getProductId()) : null;
            item.approve(approvedQty, price);
            calculatedTotal = MoneyUtils.roundMoney(calculatedTotal.add(item.getLineTotal()));
        }

        this.totalAmount = calculatedTotal;
        this.status = StoreOrderStatus.APPROVED;
        this.approvedAt = Instant.now();
        this.approvedByUserId = coordinatorUserId;
        this.approvedByEmail = coordinatorEmail;
    }

    /**
     * Coordinator rejects order with mandatory reason (BR-ORD-08).
     */
    public void reject(String reason) {
        if (!status.canTransitionTo(StoreOrderStatus.REJECTED)) {
            throw new DomainRuleViolationException("Cannot reject order currently in status " + status);
        }
        if (reason == null || reason.trim().isEmpty()) {
            throw new DomainRuleViolationException("Rejection reason is mandatory");
        }
        this.status = StoreOrderStatus.REJECTED;
        this.rejectionReason = reason.trim();
    }

    /**
     * Cancels order with reason (BR-ORD-05, BR-ORD-08).
     */
    public void cancel(String reason, boolean isStoreStaff) {
        if (isStoreStaff && !status.isCancellableByStore()) {
            throw new DomainRuleViolationException("Store Staff cannot cancel order once Coordinator has locked review (status: " + status + ")");
        }
        if (!status.canTransitionTo(StoreOrderStatus.CANCELLED)) {
            throw new DomainRuleViolationException("Cannot cancel order currently in status " + status);
        }
        if (reason == null || reason.trim().isEmpty()) {
            throw new DomainRuleViolationException("Cancellation reason is mandatory");
        }
        this.status = StoreOrderStatus.CANCELLED;
        this.cancellationReason = reason.trim();
        this.cancelledAt = Instant.now();
    }

    /**
     * Marks order as fulfilling when shipment dispatch is in progress.
     */
    public void startFulfillment() {
        if (!status.canTransitionTo(StoreOrderStatus.FULFILLING)) {
            throw new DomainRuleViolationException("Cannot start fulfillment for order currently in status " + status);
        }
        this.status = StoreOrderStatus.FULFILLING;
    }

    /**
     * Marks order as completed once receiving, inspection and discrepancy settlement are resolved.
     */
    public void complete() {
        if (!status.canTransitionTo(StoreOrderStatus.COMPLETED)) {
            throw new DomainRuleViolationException("Cannot complete order currently in status " + status);
        }
        this.status = StoreOrderStatus.COMPLETED;
        this.completedAt = Instant.now();
    }

    /**
     * Shifts requested delivery date to the next delivery cycle when submitted after cut-off (OBR-02, BR-ORD-11).
     */
    public void shiftDeliveryDateForCutoff(LocalDate nextCycleDate) {
        validateDeliveryDate(nextCycleDate);
        this.requestedDeliveryDate = nextCycleDate;
    }

    /**
     * Coordinator/Manager authorized cut-off exception with mandatory reason (OBR-02, BR-ORD-11).
     */
    public void applyCutoffOverride(LocalDate requestedDeliveryDate, String overrideReason) {
        if (this.status != StoreOrderStatus.SUBMITTED && this.status != StoreOrderStatus.UNDER_REVIEW) {
            throw new DomainRuleViolationException("Chỉ được ghi đè cut-off cho đơn ở trạng thái SUBMITTED hoặc UNDER_REVIEW (hiện tại: " + this.status + ")");
        }
        if (overrideReason == null || overrideReason.trim().isEmpty()) {
            throw new DomainRuleViolationException("Lý do ghi đè cut-off là bắt buộc");
        }
        validateDeliveryDate(requestedDeliveryDate);
        this.requestedDeliveryDate = requestedDeliveryDate;
        this.cutoffOverridden = true;
        this.cutoffOverrideReason = overrideReason.trim();
    }

    public void applyCutoffOverride(String overrideReason) {
        this.cutoffOverridden = true;
        this.cutoffOverrideReason = overrideReason;
    }

    private void assertStoreEditable() {
        if (!status.isEditableByStore()) {
            throw new DomainRuleViolationException("Order cannot be modified in status " + status + " (Lock Point Active)");
        }
    }

    private void validateDeliveryDate(LocalDate deliveryDate) {
        if (deliveryDate == null) {
            throw new DomainRuleViolationException("Requested delivery date cannot be null");
        }
        if (deliveryDate.isBefore(LocalDate.now())) {
            throw new DomainRuleViolationException("Requested delivery date cannot be in the past");
        }
    }
}
