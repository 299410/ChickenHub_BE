package com.chickenhub.policy.domain;

import com.chickenhub.shared.auditing.BaseAuditableEntity;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Store-specific payment term days overriding global default (OBR-11, FR-POL-004).
 */
@Entity
@Table(name = "store_payment_term_policies")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StorePaymentTermPolicy extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "store_id", nullable = false, unique = true)
    private Long storeId;

    @Column(name = "payment_term_days", nullable = false)
    private int paymentTermDays;

    public StorePaymentTermPolicy(Long storeId, int paymentTermDays) {
        if (storeId == null) {
            throw new DomainRuleViolationException("Store ID không được để trống");
        }
        updatePaymentTermDays(paymentTermDays);
        this.storeId = storeId;
    }

    public void updatePaymentTermDays(int paymentTermDays) {
        if (paymentTermDays < 0) {
            throw new DomainRuleViolationException("Số ngày kỳ hạn thanh toán của cửa hàng phải >= 0");
        }
        this.paymentTermDays = paymentTermDays;
    }
}
