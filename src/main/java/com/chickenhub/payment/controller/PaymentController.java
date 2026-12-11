package com.chickenhub.payment.controller;

import com.chickenhub.payment.domain.Payment;
import com.chickenhub.payment.domain.PaymentMethod;
import com.chickenhub.payment.service.PaymentService;
import com.chickenhub.security.CurrentUser;
import com.chickenhub.shared.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequiredArgsConstructor
@Tag(name = "Payments", description = "APIs for Bank Transfer Payments, Partial Payments & Manager Confirmation (FR-PAY-001..003)")
public class PaymentController {

    private final PaymentService paymentService;

    @GetMapping("/api/v1/invoices/{invoiceId}/payments")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Danh sách các đợt thanh toán của một Hóa đơn")
    public ApiResponse<List<Payment>> listPayments(@PathVariable Long invoiceId) {
        return ApiResponse.success(paymentService.listPaymentsForInvoice(
                invoiceId, CurrentUser.getStoreId().orElse(null), CurrentUser.isStoreStaff()));
    }

    @PostMapping("/api/v1/invoices/{invoiceId}/payments")
    @PreAuthorize("hasAnyRole('STORE_STAFF', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Ghi nhận giao dịch chuyển khoản cho Hóa đơn (hỗ trợ Partial Payment, trạng thái PENDING_CONFIRMATION)")
    public ApiResponse<Payment> createPayment(
            @PathVariable Long invoiceId,
            @Valid @RequestBody CreatePaymentRequest request) {
        Payment payment = paymentService.createPayment(
                invoiceId, request.getAmount(), request.getPaymentMethod(),
                request.getTransactionReference(), request.getNote(),
                CurrentUser.getStoreId().orElse(null), CurrentUser.isStoreStaff()
        );
        return ApiResponse.success("Đã ghi nhận yêu cầu thanh toán, chờ Manager xác nhận", payment);
    }

    @PostMapping("/api/v1/payments/{id}/confirm")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "Manager xác nhận tiền đã về ngân hàng (CONFIRMED -> tự động cập nhật PARTIALLY_PAID / PAID)")
    public ApiResponse<Payment> confirmPayment(
            @PathVariable Long id,
            @RequestBody(required = false) ConfirmPaymentRequest request) {
        String providerTxId = request != null ? request.getProviderTransactionId() : null;
        return ApiResponse.success("Xác nhận thanh toán thành công",
                paymentService.confirmPayment(id, providerTxId, CurrentUser.getUserId()));
    }

    @PostMapping("/api/v1/payments/{id}/reject")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "Manager từ chối giao dịch thanh toán không hợp lệ kèm lý do")
    public ApiResponse<Payment> rejectPayment(
            @PathVariable Long id,
            @Valid @RequestBody RejectPaymentRequest request) {
        return ApiResponse.success("Đã từ chối giao dịch thanh toán",
                paymentService.rejectPayment(id, request.getReason(), CurrentUser.getUserId()));
    }

    @Data
    public static class CreatePaymentRequest {
        @NotNull @DecimalMin("0.01") private BigDecimal amount;
        private PaymentMethod paymentMethod = PaymentMethod.BANK_TRANSFER;
        @NotBlank(message = "Mã tham chiếu giao dịch không được để trống")
        private String transactionReference;
        private String note;
    }

    @Data
    public static class ConfirmPaymentRequest {
        private String providerTransactionId;
    }

    @Data
    public static class RejectPaymentRequest {
        @NotBlank(message = "Lý do từ chối thanh toán là bắt buộc")
        private String reason;
    }
}
