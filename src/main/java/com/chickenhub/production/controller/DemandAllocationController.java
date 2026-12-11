package com.chickenhub.production.controller;

import com.chickenhub.production.dto.request.OverridePriorityRequest;
import com.chickenhub.production.dto.response.DemandAllocationQueueItemResponse;
import com.chickenhub.production.dto.response.OrderFeasibilityResponse;
import com.chickenhub.production.service.DemandAllocationService;
import com.chickenhub.security.CurrentUser;
import com.chickenhub.shared.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@Tag(name = "Demand Allocation & Feasibility", description = "APIs for Order Feasibility (FR-COO-002) and Limited-Supply Priority Queue (OBR-01)")
public class DemandAllocationController {

    private final DemandAllocationService demandAllocationService;

    @GetMapping("/api/v1/demand/allocation-queue")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Hàng đợi phân bổ nguồn cung khan hiếm theo ưu tiên OBR-01 (Delivery Date ASC -> Approved At ASC)")
    public ApiResponse<List<DemandAllocationQueueItemResponse>> getAllocationQueue(
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) Long kitchenWarehouseId) {
        return ApiResponse.success(demandAllocationService.getAllocationQueue(productId, kitchenWarehouseId));
    }

    @PostMapping("/api/v1/demand/allocations/override-priority")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Ghi đè thứ tự ưu tiên phân bổ nguồn cung kèm lý do kiểm toán (OBR-01, FR-DEM-004)")
    public ApiResponse<DemandAllocationQueueItemResponse> overridePriority(
            @Valid @RequestBody OverridePriorityRequest request) {
        DemandAllocationQueueItemResponse response = demandAllocationService.overridePriority(
                request, CurrentUser.getUserId(), CurrentUser.getEmail());
        return ApiResponse.success("Đã ghi đè thứ tự ưu tiên phân bổ thành công", response);
    }

    @GetMapping("/api/v1/orders/{orderId}/feasibility")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Đánh giá khả năng đáp ứng (Feasibility) của đơn hàng theo FG tồn kho, Recipe và Capacity (FR-COO-002)")
    public ApiResponse<OrderFeasibilityResponse> getOrderFeasibility(
            @PathVariable Long orderId,
            @RequestParam Long kitchenWarehouseId) {
        return ApiResponse.success(demandAllocationService.getOrderFeasibility(orderId, kitchenWarehouseId));
    }
}
