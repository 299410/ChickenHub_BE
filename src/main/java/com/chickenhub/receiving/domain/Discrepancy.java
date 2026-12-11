package com.chickenhub.receiving.domain;

import com.chickenhub.shared.auditing.BaseAuditableEntity;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.util.MoneyUtils;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Discrepancy entity (BR-REC-06..11, OBR-08).
 * Always starts with responsible_party = UNDETERMINED; Coordinator assigns liability with evidence/note.
 */
@Entity
@Table(name = "discrepancies")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Discrepancy extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "receiving_id", nullable = false)
    private Long receivingId;

    @Column(name = "receiving_item_id", nullable = false)
    private Long receivingItemId;

    @Column(name = "store_order_id", nullable = false)
    private Long storeOrderId;

    @Column(name = "store_order_item_id", nullable = false)
    private Long storeOrderItemId;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 30)
    private DiscrepancyType type;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private DiscrepancyStatus status = DiscrepancyStatus.OPEN;

    @Column(name = "blocking", nullable = false)
    private boolean blocking = false;

    @Column(name = "quantity", nullable = false, precision = 18, scale = 3)
    private BigDecimal quantity;

    @Column(name = "reason", nullable = false, length = 500)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(name = "responsible_party", nullable = false, length = 30)
    private ResponsibleParty responsibleParty = ResponsibleParty.UNDETERMINED;

    @Column(name = "responsibility_note", length = 500)
    private String responsibilityNote;

    @Column(name = "evidence_url", length = 500)
    private String evidenceUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "resolution_type", length = 30)
    private ResolutionType resolutionType;

    @Column(name = "resolution_note", length = 500)
    private String resolutionNote;

    @Column(name = "resolved_by_user_id")
    private Long resolvedByUserId;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    public Discrepancy(Long receivingId, Long receivingItemId, Long storeOrderId, Long storeOrderItemId,
                       DiscrepancyType type, BigDecimal quantity, String reason, boolean blocking, String evidenceUrl) {
        if (receivingId == null || receivingItemId == null || type == null) {
            throw new DomainRuleViolationException("Thiếu thông tin khi tạo phiếu sai lệch (Discrepancy)");
        }
        if (MoneyUtils.isZeroOrNegative(quantity)) {
            throw new DomainRuleViolationException("Số lượng sai lệch phải lớn hơn 0");
        }
        if (reason == null || reason.trim().isEmpty()) {
            throw new DomainRuleViolationException("Lý do ghi nhận sai lệch không được để trống");
        }
        this.receivingId = receivingId;
        this.receivingItemId = receivingItemId;
        this.storeOrderId = storeOrderId;
        this.storeOrderItemId = storeOrderItemId;
        this.type = type;
        this.quantity = MoneyUtils.roundQuantity(quantity);
        this.reason = reason.trim();
        this.blocking = blocking;
        this.evidenceUrl = evidenceUrl;
        this.status = DiscrepancyStatus.OPEN;
        // OBR-08 / FR-DIS-001: Always starts UNDETERMINED
        this.responsibleParty = ResponsibleParty.UNDETERMINED;
    }

    public void startReview() {
        if (this.status != DiscrepancyStatus.OPEN) {
            throw new DomainRuleViolationException("Chỉ được bắt đầu rà soát Discrepancy đang ở trạng thái OPEN");
        }
        this.status = DiscrepancyStatus.UNDER_REVIEW;
    }

    public void resolve(ResponsibleParty responsibleParty, String responsibilityNote,
                        ResolutionType resolutionType, String resolutionNote, Long resolvedByUserId) {
        if (this.status == DiscrepancyStatus.RESOLVED) {
            throw new DomainRuleViolationException("Phiếu sai lệch đã được giải quyết trước đó");
        }
        if (responsibleParty == null || responsibleParty == ResponsibleParty.UNDETERMINED) {
            throw new DomainRuleViolationException("Bắt buộc phân định bên chịu trách nhiệm (KITCHEN, DELIVERY_PROVIDER, STORE hoặc OTHER) khi giải quyết (OBR-08)");
        }
        if (responsibilityNote == null || responsibilityNote.trim().isEmpty()) {
            throw new DomainRuleViolationException("Bắt buộc ghi bằng chứng/lý do phân định trách nhiệm (OBR-08)");
        }
        if (resolutionType == null) {
            throw new DomainRuleViolationException("Hướng xử lý (ResolutionType) không được để trống");
        }
        if (resolutionType == ResolutionType.ACCEPT_EXTRA && this.type != DiscrepancyType.EXCESS) {
            throw new DomainRuleViolationException("ACCEPT_EXTRA chỉ áp dụng cho sai lệch loại EXCESS (hàng thừa)");
        }
        this.responsibleParty = responsibleParty;
        this.responsibilityNote = responsibilityNote.trim();
        this.resolutionType = resolutionType;
        this.resolutionNote = resolutionNote != null ? resolutionNote.trim() : null;
        this.resolvedByUserId = resolvedByUserId;
        this.resolvedAt = Instant.now();
        this.status = DiscrepancyStatus.RESOLVED;
    }
}
