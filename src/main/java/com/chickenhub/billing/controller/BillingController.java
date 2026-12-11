package com.chickenhub.billing.controller;

import com.chickenhub.billing.domain.BillableTransaction;
import com.chickenhub.billing.domain.InvoiceStatus;
import com.chickenhub.billing.dto.BillingDto;
import com.chickenhub.billing.service.BillingService;
import com.chickenhub.receiving.service.ReceivingService;
import com.chickenhub.security.CurrentUser;
import com.chickenhub.shared.dto.ApiResponse;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.pagination.PageRequestDto;
import com.chickenhub.shared.pagination.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@Tag(name = "Billing, Invoices & Monthly Statements", description = "APIs for Billable Transactions, Invoices (OBR-10/11), Adjustments & Statements (OBR-12)")
public class BillingController {

    private final BillingService billingService;
    private final ReceivingService receivingService;

    @GetMapping("/api/v1/billable-transactions")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN', 'COORDINATOR', 'STORE_STAFF')")
    @Operation(summary = "Danh sách giao dịch tính tiền phát sinh từ Accepted Quantity (ADR-002)")
    public ApiResponse<List<BillableTransaction>> listBillableTransactions(@RequestParam(required = false) Long storeId) {
        Long effectiveStoreId = CurrentUser.isStoreStaff() ? CurrentUser.getStoreId().orElse(null) : storeId;
        return ApiResponse.success(billingService.listBillableTransactions(effectiveStoreId));
    }

    @PostMapping("/api/v1/receivings/{receivingId}/invoice")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "Tạo Hóa đơn (DRAFT) cho 1 đợt Receiving đã COMPLETED (OBR-10: max 1 Invoice/Receiving)")
    public ApiResponse<BillingDto.InvoiceResponse> createInvoiceForReceiving(@PathVariable Long receivingId) {
        return ApiResponse.success("Tạo hóa đơn thành công",
                billingService.createInvoiceForReceiving(receivingId, receivingService));
    }

    @GetMapping("/api/v1/invoices")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Danh sách Hóa đơn (tự lọc theo Store nếu là STORE_STAFF)")
    public ApiResponse<PageResponse<BillingDto.InvoiceResponse>> listInvoices(
            @RequestParam(required = false) Long storeId,
            @RequestParam(required = false) InvoiceStatus status,
            @Valid PageRequestDto pageRequest) {
        Long effectiveStoreId = storeId;
        if (CurrentUser.isStoreStaff()) {
            effectiveStoreId = CurrentUser.getStoreId()
                    .orElseThrow(() -> new DomainRuleViolationException("Tài khoản chưa được gán vào Cửa hàng"));
        }
        return ApiResponse.success(billingService.listInvoices(effectiveStoreId, status, pageRequest));
    }

    @GetMapping("/api/v1/invoices/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Chi tiết Hóa đơn kèm BillableTransactions, Adjustments và công nợ còn lại")
    public ApiResponse<BillingDto.InvoiceResponse> getInvoiceById(@PathVariable Long id) {
        return ApiResponse.success(billingService.getInvoiceById(
                id, CurrentUser.getStoreId().orElse(null), CurrentUser.isStoreStaff()));
    }

    @PostMapping("/api/v1/invoices/{id}/issue")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "Phát hành Hóa đơn: đóng băng tổng tiền & tính Due Date (DRAFT -> ISSUED, OBR-11)")
    public ApiResponse<BillingDto.InvoiceResponse> issueInvoice(@PathVariable Long id) {
        return ApiResponse.success("Phát hành hóa đơn thành công", billingService.issueInvoice(id));
    }

    @PostMapping("/api/v1/invoices/{id}/cancel")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "Hủy Hóa đơn có kiểm soát kèm lý do bắt buộc")
    public ApiResponse<BillingDto.InvoiceResponse> cancelInvoice(
            @PathVariable Long id,
            @Valid @RequestBody BillingDto.CancelInvoiceRequest request) {
        return ApiResponse.success("Đã hủy hóa đơn", billingService.cancelInvoice(id, request));
    }

    @PostMapping("/api/v1/invoices/{id}/adjustments")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "Tạo phiếu điều chỉnh tài chính (CREDIT / DEBIT / CORRECTION) cho Hóa đơn (BR-BIL-07)")
    public ApiResponse<BillingDto.InvoiceResponse> addAdjustment(
            @PathVariable Long id,
            @Valid @RequestBody BillingDto.AdjustmentRequest request) {
        return ApiResponse.success("Đã áp dụng điều chỉnh hóa đơn",
                billingService.addAdjustment(id, request, CurrentUser.getUserId()));
    }

    @GetMapping("/api/v1/billing-statements")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN', 'STORE_STAFF')")
    @Operation(summary = "Danh sách Bảng kê tài chính tháng")
    public ApiResponse<List<BillingDto.StatementResponse>> listStatements(@RequestParam(required = false) Long storeId) {
        Long effectiveStoreId = CurrentUser.isStoreStaff() ? CurrentUser.getStoreId().orElse(null) : storeId;
        return ApiResponse.success(billingService.listStatements(effectiveStoreId));
    }

    @PostMapping("/api/v1/billing-statements")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "Tạo Bảng kê tháng (DRAFT) gom các Hóa đơn của 1 Cửa hàng trong tháng (FR-BST-001)")
    public ApiResponse<BillingDto.StatementResponse> createStatement(@Valid @RequestBody BillingDto.CreateStatementRequest request) {
        return ApiResponse.success("Tạo bảng kê tháng thành công", billingService.createMonthlyStatement(request));
    }

    @PostMapping("/api/v1/billing-statements/{id}/issue")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "Phát hành Bảng kê tháng (DRAFT -> ISSUED, FR-BST-002)")
    public ApiResponse<BillingDto.StatementResponse> issueStatement(@PathVariable Long id) {
        return ApiResponse.success("Phát hành bảng kê tháng thành công", billingService.issueStatement(id));
    }

    @PostMapping("/api/v1/billing-statements/{id}/close")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "Khép kỳ Bảng kê tháng khi 100% Hóa đơn đã PAID/CANCELLED & hết tranh chấp (ISSUED -> CLOSED, OBR-12)")
    public ApiResponse<BillingDto.StatementResponse> closeStatement(@PathVariable Long id) {
        return ApiResponse.success("Khép kỳ bảng kê tháng thành công", billingService.closeStatement(id));
    }
}
