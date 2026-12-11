package com.chickenhub.payment.service;

import com.chickenhub.billing.domain.InvoiceStatus;
import com.chickenhub.billing.dto.BillingDto;
import com.chickenhub.billing.service.BillingService;
import com.chickenhub.payment.domain.Payment;
import com.chickenhub.payment.domain.PaymentMethod;
import com.chickenhub.payment.repository.PaymentRepository;
import com.chickenhub.payment.service.port.PaymentProvider;
import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final BillingService billingService;
    private final PaymentProvider paymentProvider;

    @Transactional
    public Payment createPayment(
            Long invoiceId, BigDecimal amount, PaymentMethod method, String transactionReference, String note,
            Long userStoreId, boolean isStoreStaff) {

        BillingDto.InvoiceResponse invoice = billingService.getInvoiceById(invoiceId, userStoreId, isStoreStaff);
        if (invoice.getStatus() == InvoiceStatus.DRAFT || invoice.getStatus() == InvoiceStatus.CANCELLED || invoice.getStatus() == InvoiceStatus.PAID) {
            throw new DomainRuleViolationException("Không thể thanh toán cho hóa đơn ở trạng thái " + invoice.getStatus());
        }

        String normalizedRef = transactionReference.trim().toUpperCase();
        if (paymentRepository.existsByTransactionReference(normalizedRef)) {
            throw new BaseException(ErrorCode.RESOURCE_ALREADY_EXISTS,
                    "Mã tham chiếu giao dịch (transactionReference) đã tồn tại: " + normalizedRef);
        }

        Payment payment = new Payment(invoiceId, amount, method, normalizedRef, note);
        paymentProvider.initiatePayment(payment);
        Payment saved = paymentRepository.save(payment);
        log.info("Created Payment #{} invoiceId={} amount={} ref={}", saved.getId(), invoiceId, saved.getAmount(), saved.getTransactionReference());
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Payment> listPaymentsForInvoice(Long invoiceId, Long userStoreId, boolean isStoreStaff) {
        billingService.getInvoiceById(invoiceId, userStoreId, isStoreStaff);
        return paymentRepository.findByInvoiceIdOrderByPaidAtDesc(invoiceId);
    }

    /**
     * Manager confirms Bank Transfer payment -> recalculates Invoice paid/outstanding & updates PARTIALLY_PAID / PAID (FR-PAY-002..003).
     */
    @Transactional
    public Payment confirmPayment(Long paymentId, String providerTransactionId, Long managerUserId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new BaseException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy giao dịch thanh toán #" + paymentId));

        payment.confirm(managerUserId, providerTransactionId);
        Payment saved = paymentRepository.save(payment);

        billingService.refreshInvoicePaymentStatus(saved.getInvoiceId());
        log.info("Confirmed Payment #{} for Invoice #{} by Manager userId={}", saved.getId(), saved.getInvoiceId(), managerUserId);
        return saved;
    }

    @Transactional
    public Payment rejectPayment(Long paymentId, String reason, Long managerUserId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new BaseException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy giao dịch thanh toán #" + paymentId));

        payment.reject(managerUserId, reason);
        Payment saved = paymentRepository.save(payment);
        log.info("Rejected Payment #{} for Invoice #{} by Manager userId={}", saved.getId(), saved.getInvoiceId(), managerUserId);
        return saved;
    }
}
