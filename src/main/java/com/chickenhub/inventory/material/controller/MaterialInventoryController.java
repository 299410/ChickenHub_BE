package com.chickenhub.inventory.material.controller;

import com.chickenhub.inventory.material.dto.MaterialBatchResponse;
import com.chickenhub.inventory.material.dto.MaterialReceiptRequest;
import com.chickenhub.inventory.material.service.MaterialInventoryService;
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
@Tag(name = "Material Inventory", description = "APIs for Central Kitchen Material Batches & Receipts")
public class MaterialInventoryController {

    private final MaterialInventoryService materialInventoryService;

    @GetMapping("/api/v1/material-batches")
    @PreAuthorize("hasAnyRole('KITCHEN_STAFF', 'COORDINATOR', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Danh sách các lô nguyên liệu Bếp (sắp xếp theo FEFO)")
    public ApiResponse<List<MaterialBatchResponse>> listBatches(
            @RequestParam(required = false) Long kitchenWarehouseId,
            @RequestParam(required = false) Long materialId) {
        return ApiResponse.success(materialInventoryService.listBatches(kitchenWarehouseId, materialId));
    }

    @PostMapping("/api/v1/material-receipts")
    @PreAuthorize("hasAnyRole('KITCHEN_STAFF', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Nhập kho lô nguyên liệu mới từ nhà cung cấp")
    public ApiResponse<MaterialBatchResponse> receiveMaterialBatch(
            @Valid @RequestBody MaterialReceiptRequest request) {
        MaterialBatchResponse response = materialInventoryService.receiveMaterialBatch(request, CurrentUser.getUserId());
        return ApiResponse.success("Nhập kho lô nguyên liệu thành công", response);
    }
}
