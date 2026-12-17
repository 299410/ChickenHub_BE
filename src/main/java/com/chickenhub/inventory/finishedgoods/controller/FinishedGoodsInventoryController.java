package com.chickenhub.inventory.finishedgoods.controller;

import com.chickenhub.inventory.finishedgoods.dto.*;
import com.chickenhub.inventory.finishedgoods.service.FinishedGoodsInventoryService;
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
@Tag(name = "Finished Goods Inventory", description = "APIs for Central Kitchen Finished Goods Batches, FEFO/MRSL Reservations & Overrides")
public class FinishedGoodsInventoryController {

    private final FinishedGoodsInventoryService finishedGoodsInventoryService;

    @GetMapping("/api/v1/finished-goods/batches")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'KITCHEN_STAFF', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Danh sách các lô thành phẩm trong kho Bếp (sắp xếp theo FEFO)")
    public ApiResponse<List<FinishedGoodsBatchResponse>> listBatches(
            @RequestParam(required = false) Long kitchenWarehouseId,
            @RequestParam(required = false) Long productId) {
        return ApiResponse.success(finishedGoodsInventoryService.listBatches(kitchenWarehouseId, productId));
    }

    @GetMapping("/api/v1/finished-goods/batches/{id}/movements")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'KITCHEN_STAFF', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Xem sổ cái biến động tồn kho của một lô thành phẩm")
    public ApiResponse<List<FinishedGoodsMovementResponse>> listBatchMovements(@PathVariable Long id) {
        return ApiResponse.success(finishedGoodsInventoryService.listBatchMovements(id));
    }

    @PostMapping("/api/v1/order-items/{orderItemId}/reserve-finished-goods")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Tự động phong tỏa thành phẩm theo FEFO + MRSL cho dòng đơn hàng (FR-FGI-002..004)")
    public ApiResponse<List<FinishedGoodsReservationResponse>> reserveFinishedGoods(
            @PathVariable Long orderItemId,
            @Valid @RequestBody ReserveFinishedGoodsRequest request) {
        return ApiResponse.success(
                "Phong tỏa thành phẩm thành công theo FEFO + MRSL",
                finishedGoodsInventoryService.reserveFinishedGoodsFefo(orderItemId, request)
        );
    }

    @PostMapping("/api/v1/order-items/{orderItemId}/release-finished-goods")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Giải phóng các đặt chỗ thành phẩm chưa gắn chuyến hàng của dòng đơn hàng")
    public ApiResponse<Void> releaseFinishedGoods(@PathVariable Long orderItemId) {
        finishedGoodsInventoryService.releaseReservationsForOrderItem(orderItemId);
        return ApiResponse.success("Đã giải phóng đặt chỗ thành phẩm", null);
    }

    @PostMapping("/api/v1/inventory/allocations/override-fefo")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Ghi đè thứ tự FEFO có kiểm soát kèm lý do bắt buộc; cấm chọn lô hết hạn hoặc vi phạm MRSL (OBR-06, FR-FGI-005..006)")
    public ApiResponse<FinishedGoodsReservationResponse> overrideFefo(
            @Valid @RequestBody OverrideFefoRequest request) {
        FinishedGoodsReservationResponse response = finishedGoodsInventoryService.overrideFefoAndReserve(
                request, CurrentUser.getUserId(), CurrentUser.getEmail());
        return ApiResponse.success("Ghi đè FEFO và phong tỏa thành phẩm thành công", response);
    }
}
