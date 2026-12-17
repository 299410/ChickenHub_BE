package com.chickenhub.policy.domain;

import com.chickenhub.shared.auditing.BaseAuditableEntity;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalTime;

/**
 * Global operational policies (OBR-02 Order Cut-off & OBR-11 Global Payment Terms fallback).
 */
@Entity
@Table(name = "system_policies")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SystemPolicy extends BaseAuditableEntity {

    public static final String DEFAULT_KEY = "GLOBAL_OPERATIONS";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "policy_key", nullable = false, unique = true, length = 50)
    private String policyKey = DEFAULT_KEY;

    @Column(name = "order_cutoff_time", nullable = false, length = 10)
    private String orderCutoffTime = "16:00";

    @Column(name = "default_payment_term_days", nullable = false)
    private int defaultPaymentTermDays = 15;

    public SystemPolicy(String orderCutoffTime, int defaultPaymentTermDays) {
        updateOrderCutoff(orderCutoffTime);
        updateDefaultPaymentTermDays(defaultPaymentTermDays);
    }

    public void updateOrderCutoff(String orderCutoffTime) {
        if (orderCutoffTime == null || orderCutoffTime.isBlank()) {
            throw new DomainRuleViolationException("Giờ chốt đơn (orderCutoffTime) không được để trống");
        }
        try {
            LocalTime.parse(orderCutoffTime.trim());
        } catch (Exception e) {
            throw new DomainRuleViolationException("Định dạng giờ chốt đơn phải là HH:mm (ví dụ: 16:00)");
        }
        this.orderCutoffTime = orderCutoffTime.trim();
    }

    public void updateDefaultPaymentTermDays(int days) {
        if (days < 0) {
            throw new DomainRuleViolationException("Số ngày kỳ hạn thanh toán mặc định phải >= 0");
        }
        this.defaultPaymentTermDays = days;
    }
}
