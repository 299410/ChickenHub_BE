package com.chickenhub.inventory.store.controller;

import com.chickenhub.inventory.store.dto.StoreInventoryDto;
import com.chickenhub.inventory.store.service.StoreInventoryService;
import com.chickenhub.security.CurrentUser;
import com.chickenhub.shared.dto.ApiResponse;
import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.ErrorCode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Objects;

@RestController
@RequiredArgsConstructor
@Tag(name = "Store Inventory", description = "APIs for Franchise Store Inventory Batches & Traceability Movements (FR-SINV-001..003)")
public class StoreInventoryController {

    private final StoreInventoryService storeInventoryService;

    @GetMapping("/api/v1/stores/{storeId}/inventory/batches")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Danh sách các lô tồn kho của Cửa hàng nhượng quyền (truy vết nguồn gốc FG Batch)")
    public ApiResponse<List<StoreInventoryDto.BatchResponse>> getStoreBatches(
            @PathVariable Long storeId,
            @RequestParam(required = false) Long productId) {
        if (CurrentUser.isStoreStaff() && !Objects.equals(CurrentUser.getStoreId().orElse(null), storeId)) {
            throw new BaseException(ErrorCode.STORE_ACCESS_DENIED);
        }
        return ApiResponse.success(storeInventoryService.getStoreBatches(storeId, productId));
    }

    @GetMapping("/api/v1/store-inventory/batches/{id}/movements")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Xem sổ cái biến động tồn kho của một lô tại Cửa hàng")
    public ApiResponse<List<StoreInventoryDto.MovementResponse>> getBatchMovements(@PathVariable Long id) {
        return ApiResponse.success(storeInventoryService.getBatchMovements(
                id, CurrentUser.getStoreId().orElse(null), CurrentUser.isStoreStaff()));
    }

    @PostMapping("/api/v1/store-inventory/batches/{id}/adjustments")
    @PreAuthorize("hasAnyRole('STORE_STAFF', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Điều chỉnh hoặc hủy tồn kho tại Cửa hàng (ADJUSTMENT_IN/OUT, DISPOSAL)")
    public ApiResponse<StoreInventoryDto.BatchResponse> adjustStoreBatch(
            @PathVariable Long id,
            @Valid @RequestBody StoreInventoryDto.AdjustmentRequest request) {
        return ApiResponse.success(
                "Điều chỉnh tồn kho cửa hàng thành công",
                storeInventoryService.adjustStoreBatch(
                        id, request, CurrentUser.getStoreId().orElse(null), CurrentUser.isStoreStaff(), CurrentUser.getUserId())
        );
    }
}
