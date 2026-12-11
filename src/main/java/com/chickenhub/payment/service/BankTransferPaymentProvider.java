package com.chickenhub.payment.service;

import com.chickenhub.payment.domain.Payment;
import com.chickenhub.payment.service.port.PaymentProvider;
import org.springframework.stereotype.Component;

@Component
public class BankTransferPaymentProvider implements PaymentProvider {

    @Override
    public String providerName() {
        return "BANK_TRANSFER";
    }

    @Override
    public String initiatePayment(Payment payment) {
        return "BT-" + payment.getTransactionReference();
    }
}
