package com.chickenhub.billing.dto;

import com.chickenhub.billing.domain.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public class BillingDto {

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AdjustmentRequest {
        private Long discrepancyId;

        @NotNull(message = "Loại điều chỉnh (CREDIT, DEBIT, CORRECTION) không được để trống")
        private BillingAdjustmentType type;

        @NotNull(message = "Số tiền điều chỉnh không được để trống")
        @DecimalMin(value = "0.01", message = "Số tiền điều chỉnh phải lớn hơn 0")
        private BigDecimal amount;

        @NotBlank(message = "Lý do điều chỉnh hóa đơn là bắt buộc (BR-BIL-07)")
        private String reason;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CancelInvoiceRequest {
        @NotBlank(message = "Lý do hủy hóa đơn là bắt buộc")
        private String reason;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreateStatementRequest {
        @NotNull(message = "Store ID không được để trống")
        private Long storeId;

        @NotNull(message = "Năm bảng kê không được để trống")
        private Integer year;

        @NotNull(message = "Tháng bảng kê (1..12) không được để trống")
        private Integer month;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class InvoiceResponse {
        private Long id;
        private String invoiceNumber;
        private Long storeId;
        private Long receivingId;
        private Long billingStatementId;
        private LocalDate invoiceDate;
        private LocalDate dueDate;
        private BigDecimal subtotal;
        private BigDecimal adjustmentTotal;
        private BigDecimal totalAmount;
        private BigDecimal confirmedPaidAmount;
        private BigDecimal outstandingAmount;
        private InvoiceStatus status;
        private Instant issuedAt;
        private String cancellationReason;
        private List<BillableTransaction> transactions;
        private List<BillingAdjustment> adjustments;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StatementResponse {
        private Long id;
        private String statementNumber;
        private Long storeId;
        private LocalDate periodStart;
        private LocalDate periodEnd;
        private BillingStatementStatus status;
        private Instant issuedAt;
        private Instant closedAt;
        private int invoiceCount;
        private BigDecimal totalAmount;
        private List<InvoiceResponse> invoices;
    }
}
