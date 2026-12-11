package com.chickenhub.billing.domain;

import com.chickenhub.shared.auditing.BaseAuditableEntity;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Monthly Billing Statement per Franchise Store (OBR-12, BR-BST-01..02, FR-BST-001..003).
 * Lifecycle: DRAFT -> ISSUED -> CLOSED (or CANCELLED).
 */
@Entity
@Table(name = "billing_statements", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"store_id", "period_start", "period_end"})
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BillingStatement extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "statement_number", nullable = false, unique = true, length = 50)
    private String statementNumber;

    @Column(name = "store_id", nullable = false)
    private Long storeId;

    @Column(name = "period_start", nullable = false)
    private LocalDate periodStart;

    @Column(name = "period_end", nullable = false)
    private LocalDate periodEnd;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private BillingStatementStatus status = BillingStatementStatus.DRAFT;

    @Column(name = "issued_at")
    private Instant issuedAt;

    @Column(name = "closed_at")
    private Instant closedAt;

    public BillingStatement(String statementNumber, Long storeId, LocalDate periodStart, LocalDate periodEnd) {
        if (statementNumber == null || statementNumber.isBlank() || storeId == null || periodStart == null || periodEnd == null) {
            throw new DomainRuleViolationException("Thiếu thông tin kỳ bảng kê tháng");
        }
        if (periodEnd.isBefore(periodStart)) {
            throw new DomainRuleViolationException("Ngày kết thúc kỳ bảng kê phải lớn hơn hoặc bằng ngày bắt đầu");
        }
        this.statementNumber = statementNumber.trim().toUpperCase();
        this.storeId = storeId;
        this.periodStart = periodStart;
        this.periodEnd = periodEnd;
        this.status = BillingStatementStatus.DRAFT;
    }

    public void issue() {
        if (this.status != BillingStatementStatus.DRAFT) {
            throw new DomainRuleViolationException("Chỉ được phát hành (ISSUE) bảng kê ở trạng thái DRAFT");
        }
        this.status = BillingStatementStatus.ISSUED;
        this.issuedAt = Instant.now();
    }

    public void close(boolean allInvoicesTerminal, boolean hasUnresolvedDisputes) {
        if (this.status != BillingStatementStatus.ISSUED) {
            throw new DomainRuleViolationException("Chỉ được khép kỳ (CLOSE) bảng kê đang ở trạng thái ISSUED");
        }
        if (!allInvoicesTerminal) {
            throw new DomainRuleViolationException("Không thể khép kỳ bảng kê: vẫn còn Hóa đơn chưa ở trạng thái PAID hoặc CANCELLED (OBR-12)");
        }
        if (hasUnresolvedDisputes) {
            throw new DomainRuleViolationException("Không thể khép kỳ bảng kê: vẫn còn sai lệch/tranh chấp tài chính chưa được giải quyết (OBR-12)");
        }
        this.status = BillingStatementStatus.CLOSED;
        this.closedAt = Instant.now();
    }
}
