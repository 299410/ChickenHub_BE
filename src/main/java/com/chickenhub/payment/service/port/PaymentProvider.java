package com.chickenhub.payment.service.port;

import com.chickenhub.payment.domain.Payment;

/**
 * Provider-neutral payment interface (SRS v1.1 Section 10.2 & System Spec v2.0 Section 58).
 * MVP uses BankTransferPaymentProvider; VNPayProvider can plug in later without modifying core domain.
 */
public interface PaymentProvider {
    String providerName();
    String initiatePayment(Payment payment);
}
