package com.chickenhub.receiving.controller;

import com.chickenhub.receiving.domain.DiscrepancyStatus;
import com.chickenhub.receiving.domain.ReceivingStatus;
import com.chickenhub.receiving.dto.ReceivingDto;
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

@RestController
@RequiredArgsConstructor
@Tag(name = "Receiving, Discrepancy & Settlement", description = "APIs for Store Receiving, Discrepancy Resolution (OBR-08) & Close Shortfall (OBR-09)")
public class ReceivingController {

    private final ReceivingService receivingService;

    @PostMapping("/api/v1/shipments/{shipmentId}/receiving/start")
    @PreAuthorize("hasAnyRole('STORE_STAFF', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Cửa hàng bắt đầu phiên kiểm nhận hàng cho chuyến hàng DELIVERED (FR-REC-001..002)")
    public ApiResponse<ReceivingDto.ReceivingResponse> startReceiving(
            @PathVariable Long shipmentId,
            @RequestBody(required = false) ReceivingDto.StartReceivingRequest request) {
        ReceivingDto.ReceivingResponse response = receivingService.startReceiving(
                shipmentId, request, CurrentUser.getUserId(), CurrentUser.getStoreId().orElse(null), CurrentUser.isStoreStaff());
        return ApiResponse.success("Đã bắt đầu kiểm nhận hàng tại cửa hàng", response);
    }

    @GetMapping("/api/v1/receivings")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Danh sách biên bản nhận hàng (tự lọc theo cửa hàng nếu là STORE_STAFF)")
    public ApiResponse<PageResponse<ReceivingDto.ReceivingResponse>> listReceivings(
            @RequestParam(required = false) Long storeId,
            @RequestParam(required = false) ReceivingStatus status,
            @Valid PageRequestDto pageRequest) {
        Long effectiveStoreId = storeId;
        if (CurrentUser.isStoreStaff()) {
            effectiveStoreId = CurrentUser.getStoreId()
                    .orElseThrow(() -> new DomainRuleViolationException("Tài khoản chưa được gán vào Cửa hàng"));
        }
        return ApiResponse.success(receivingService.listReceivings(effectiveStoreId, status, pageRequest));
    }

    @GetMapping("/api/v1/receivings/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Chi tiết biên bản nhận hàng")
    public ApiResponse<ReceivingDto.ReceivingResponse> getReceivingById(@PathVariable Long id) {
        return ApiResponse.success(receivingService.getReceivingById(
                id, CurrentUser.getStoreId().orElse(null), CurrentUser.isStoreStaff()));
    }

    @PutMapping("/api/v1/receivings/{id}/items/{itemId}")
    @PreAuthorize("hasAnyRole('STORE_STAFF', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Cập nhật kết quả kiểm đếm từng dòng: Received = Accepted + Rejected (FR-REC-003..004)")
    public ApiResponse<ReceivingDto.ReceivingResponse> inspectItem(
            @PathVariable Long id,
            @PathVariable Long itemId,
            @Valid @RequestBody ReceivingDto.InspectItemRequest request) {
        return ApiResponse.success(
                "Đã cập nhật kết quả kiểm hàng",
                receivingService.inspectItem(id, itemId, request, CurrentUser.getStoreId().orElse(null), CurrentUser.isStoreStaff())
        );
    }

    @PostMapping("/api/v1/receivings/{id}/complete")
    @PreAuthorize("hasAnyRole('STORE_STAFF', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Hoàn tất nhận hàng atomic: chốt Accepted Quantity -> cộng StoreInventory & đánh giá Order COMPLETED (ADR-002)")
    public ApiResponse<ReceivingDto.ReceivingResponse> completeReceiving(@PathVariable Long id) {
        return ApiResponse.success(
                "Hoàn tất nhận hàng và cập nhật tồn kho cửa hàng thành công",
                receivingService.completeReceiving(
                        id, CurrentUser.getUserId(), CurrentUser.getEmail(),
                        CurrentUser.getStoreId().orElse(null), CurrentUser.isStoreStaff())
        );
    }

    // ─── Discrepancy Endpoints ──────────────────────────────────────────────────

    @GetMapping("/api/v1/discrepancies")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'MANAGER', 'ADMIN', 'STORE_STAFF')")
    @Operation(summary = "Danh sách phiếu sai lệch hàng hóa (Discrepancies)")
    public ApiResponse<PageResponse<ReceivingDto.DiscrepancyResponse>> listDiscrepancies(
            @RequestParam(required = false) DiscrepancyStatus status,
            @Valid PageRequestDto pageRequest) {
        return ApiResponse.success(receivingService.listDiscrepancies(status, pageRequest));
    }

    @PostMapping("/api/v1/receiving-items/{itemId}/discrepancies")
    @PreAuthorize("hasAnyRole('STORE_STAFF', 'COORDINATOR', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Ghi nhận sai lệch hàng hóa (MISSING/DAMAGED/EXCESS/WRONG_PRODUCT) với Responsible=UNDETERMINED (FR-DIS-001)")
    public ApiResponse<ReceivingDto.DiscrepancyResponse> createDiscrepancy(
            @PathVariable Long itemId,
            @Valid @RequestBody ReceivingDto.CreateDiscrepancyRequest request) {
        return ApiResponse.success(
                "Đã ghi nhận phiếu sai lệch hàng hóa",
                receivingService.createDiscrepancy(itemId, request, CurrentUser.getStoreId().orElse(null), CurrentUser.isStoreStaff())
        );
    }

    @PostMapping("/api/v1/discrepancies/{id}/start-review")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Coordinator bắt đầu xác minh phiếu sai lệch (OPEN -> UNDER_REVIEW)")
    public ApiResponse<ReceivingDto.DiscrepancyResponse> startDiscrepancyReview(@PathVariable Long id) {
        return ApiResponse.success("Đã tiếp nhận rà soát sai lệch", receivingService.startDiscrepancyReview(id));
    }

    @PostMapping("/api/v1/discrepancies/{id}/resolve")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Giải quyết sai lệch: gán Responsible Party kèm bằng chứng & áp dụng Resolution (bao gồm ACCEPT_EXTRA)")
    public ApiResponse<ReceivingDto.DiscrepancyResponse> resolveDiscrepancy(
            @PathVariable Long id,
            @Valid @RequestBody ReceivingDto.ResolveDiscrepancyRequest request) {
        return ApiResponse.success(
                "Đã giải quyết phiếu sai lệch thành công",
                receivingService.resolveDiscrepancy(id, request, CurrentUser.getUserId(), CurrentUser.getEmail())
        );
    }

    // ─── Fulfillment Settlement (Close Shortfall) ───────────────────────────────

    @PostMapping("/api/v1/order-items/{orderItemId}/settlements")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Chốt đóng phần thiếu hụt không giao bù (Close Shortfall) để hoàn tất nghĩa vụ đơn hàng (ADR-004, OBR-09)")
    public ApiResponse<ReceivingDto.SettlementResponse> closeShortfall(
            @PathVariable Long orderItemId,
            @Valid @RequestBody ReceivingDto.CloseShortfallRequest request) {
        return ApiResponse.success(
                "Đã tất toán phần thiếu hụt (Close Shortfall) thành công",
                receivingService.closeShortfall(orderItemId, request, CurrentUser.getUserId(), CurrentUser.getEmail())
        );
    }
}
