package com.chickenhub.ordering.controller;

import com.chickenhub.ordering.domain.StoreOrderStatus;
import com.chickenhub.ordering.dto.request.*;
import com.chickenhub.ordering.dto.response.ConfirmedDemandResponse;
import com.chickenhub.ordering.dto.response.StoreOrderResponse;
import com.chickenhub.ordering.service.StoreOrderService;
import com.chickenhub.security.CurrentUser;
import com.chickenhub.shared.dto.ApiResponse;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.pagination.PageRequestDto;
import com.chickenhub.shared.pagination.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
@Tag(name = "Store Ordering & Coordination", description = "APIs for Store Orders, Approval Workflow & Demand Aggregation")
public class StoreOrderController {

    private final StoreOrderService orderService;

    // ==========================================
    // 1. STORE OPERATIONS
    // ==========================================

    @PostMapping
    @PreAuthorize("hasAnyRole('STORE_STAFF', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Cửa hàng tạo mới đơn đặt hàng bản nháp (DRAFT)")
    public ApiResponse<StoreOrderResponse> createOrder(@Valid @RequestBody CreateStoreOrderRequest request) {
        Long storeId = CurrentUser.getStoreId()
                .orElseThrow(() -> new DomainRuleViolationException("Tài khoản chưa được gán vào Cửa hàng nào để đặt hàng"));
        StoreOrderResponse response = orderService.createOrder(request, storeId, CurrentUser.getUserId(), CurrentUser.getEmail());
        return ApiResponse.success("Tạo đơn hàng thành công", response);
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Xem danh sách đơn đặt hàng của Cửa hàng")
    public ApiResponse<PageResponse<StoreOrderResponse>> getStoreOrders(
            @RequestParam(required = false) Long storeId,
            @RequestParam(required = false) StoreOrderStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate deliveryDate,
            @Valid PageRequestDto pageRequest) {

        Long effectiveStoreId = storeId;
        if (CurrentUser.isStoreStaff()) {
            effectiveStoreId = CurrentUser.getStoreId()
                    .orElseThrow(() -> new DomainRuleViolationException("Tài khoản chưa được gán vào Cửa hàng"));
        } else if (effectiveStoreId == null) {
            effectiveStoreId = CurrentUser.getStoreId().orElse(null);
        }

        PageResponse<StoreOrderResponse> response = orderService.getStoreOrders(effectiveStoreId, status, deliveryDate, pageRequest);
        return ApiResponse.success(response);
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Xem chi tiết một đơn đặt hàng")
    public ApiResponse<StoreOrderResponse> getOrderById(@PathVariable Long id) {
        Long userStoreId = CurrentUser.getStoreId().orElse(null);
        boolean isStoreStaff = CurrentUser.isStoreStaff();
        StoreOrderResponse response = orderService.getOrderById(id, userStoreId, isStoreStaff);
        return ApiResponse.success(response);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('STORE_STAFF', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Cửa hàng cập nhật nội dung đơn hàng (DRAFT / REVISION_REQUESTED / SUBMITTED trước khi bị khóa)")
    public ApiResponse<StoreOrderResponse> updateOrder(@PathVariable Long id, @Valid @RequestBody UpdateStoreOrderRequest request) {
        Long storeId = CurrentUser.getStoreId().orElse(null);
        StoreOrderResponse response = orderService.updateOrder(id, request, storeId, CurrentUser.getUserId(), CurrentUser.getEmail());
        return ApiResponse.success("Cập nhật đơn hàng thành công", response);
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAnyRole('STORE_STAFF', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Cửa hàng gửi đơn hàng lên Bếp trung tâm (DRAFT -> SUBMITTED)")
    public ApiResponse<StoreOrderResponse> submitOrder(@PathVariable Long id) {
        Long storeId = CurrentUser.getStoreId().orElse(null);
        StoreOrderResponse response = orderService.submitOrder(id, storeId, CurrentUser.getUserId(), CurrentUser.getEmail());
        return ApiResponse.success("Gửi đơn hàng thành công", response);
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Hủy đơn hàng kèm lý do bắt buộc (Store Staff hoặc Coordinator/Manager)")
    public ApiResponse<StoreOrderResponse> cancelOrder(@PathVariable Long id, @Valid @RequestBody CancelOrderRequest request) {
        Long userStoreId = CurrentUser.getStoreId().orElse(null);
        boolean isStoreStaff = CurrentUser.isStoreStaff();
        StoreOrderResponse response = orderService.cancelOrder(id, request, CurrentUser.getUserId(), CurrentUser.getEmail(), userStoreId, isStoreStaff);
        return ApiResponse.success("Hủy đơn hàng thành công", response);
    }

    // ==========================================
    // 2. COORDINATOR APPROVAL WORKFLOW
    // ==========================================

    @GetMapping("/approvals")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Danh sách đơn hàng chờ duyệt toàn hệ thống (SUBMITTED, UNDER_REVIEW, REVISION_REQUESTED)")
    public ApiResponse<PageResponse<StoreOrderResponse>> getOrdersForApproval(
            @RequestParam(required = false) StoreOrderStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate deliveryDate,
            @RequestParam(required = false) Long storeId,
            @Valid PageRequestDto pageRequest) {

        PageResponse<StoreOrderResponse> response = orderService.getOrdersForApproval(status, deliveryDate, storeId, pageRequest);
        return ApiResponse.success(response);
    }

    @PostMapping("/{id}/override-cutoff")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Điều phối viên/Quản lý ghi đè giờ chốt đơn (cut-off override) kèm lý do kiểm toán (OBR-02)")
    public ApiResponse<StoreOrderResponse> overrideCutoff(
            @PathVariable Long id,
            @Valid @RequestBody OverrideCutoffRequest request) {
        StoreOrderResponse response = orderService.overrideCutoff(id, request, CurrentUser.getUserId(), CurrentUser.getEmail());
        return ApiResponse.success("Đã ghi đè giờ chốt đơn thành công", response);
    }

    @PostMapping("/{id}/start-review")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Điều phối viên tiếp nhận rà soát và khóa quyền sửa đổi của Cửa hàng (SUBMITTED -> UNDER_REVIEW)")
    public ApiResponse<StoreOrderResponse> startReview(@PathVariable Long id) {
        StoreOrderResponse response = orderService.startReview(id, CurrentUser.getUserId(), CurrentUser.getEmail());
        return ApiResponse.success("Đã khóa đơn hàng và bắt đầu rà soát", response);
    }

    @PostMapping("/{id}/request-revision")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Điều phối viên yêu cầu Cửa hàng điều chỉnh lại nhu cầu đặt hàng (UNDER_REVIEW -> REVISION_REQUESTED)")
    public ApiResponse<StoreOrderResponse> requestRevision(@PathVariable Long id, @Valid @RequestBody RevisionOrderRequest request) {
        StoreOrderResponse response = orderService.requestRevision(id, request, CurrentUser.getUserId(), CurrentUser.getEmail());
        return ApiResponse.success("Đã gửi yêu cầu điều chỉnh đơn hàng tới Cửa hàng", response);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Điều phối viên phê duyệt đơn hàng, xác nhận số lượng cam kết và chốt giá snapshot (UNDER_REVIEW -> APPROVED)")
    public ApiResponse<StoreOrderResponse> approveOrder(@PathVariable Long id, @RequestBody(required = false) ApproveOrderRequest request) {
        StoreOrderResponse response = orderService.approveOrder(id, request, CurrentUser.getUserId(), CurrentUser.getEmail());
        return ApiResponse.success("Phê duyệt đơn hàng thành công", response);
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Điều phối viên từ chối đơn hàng kèm lý do bắt buộc (UNDER_REVIEW -> REJECTED)")
    public ApiResponse<StoreOrderResponse> rejectOrder(@PathVariable Long id, @Valid @RequestBody RejectOrderRequest request) {
        StoreOrderResponse response = orderService.rejectOrder(id, request, CurrentUser.getUserId(), CurrentUser.getEmail());
        return ApiResponse.success("Từ chối đơn hàng thành công", response);
    }

    // ==========================================
    // 3. DEMAND READ MODEL FOR PRODUCTION PLANNING
    // ==========================================

    @GetMapping("/confirmed-demand")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'MANAGER', 'ADMIN', 'KITCHEN_STAFF')")
    @Operation(summary = "Truy vấn tổng nhu cầu đã phê duyệt (Confirmed Demand) phục vụ Lập kế hoạch sản xuất Phase 4")
    public ApiResponse<List<ConfirmedDemandResponse>> getConfirmedDemand(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate deliveryDate,
            @RequestParam(required = false) Long productId) {

        List<ConfirmedDemandResponse> response = orderService.getConfirmedDemand(deliveryDate, productId);
        return ApiResponse.success(response);
    }
}
