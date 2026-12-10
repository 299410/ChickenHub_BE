package com.chickenhub.inventory.finishedgoods.controller;

import com.chickenhub.inventory.finishedgoods.dto.FinishedGoodsBatchResponse;
import com.chickenhub.inventory.finishedgoods.service.FinishedGoodsInventoryService;
import com.chickenhub.shared.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/finished-goods")
@RequiredArgsConstructor
@Tag(name = "Finished Goods Inventory", description = "APIs for Central Kitchen Finished Goods Batches")
public class FinishedGoodsInventoryController {

    private final FinishedGoodsInventoryService finishedGoodsInventoryService;

    @GetMapping("/batches")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'KITCHEN_STAFF', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Danh sách các lô thành phẩm trong kho Bếp (sắp xếp theo FEFO)")
    public ApiResponse<List<FinishedGoodsBatchResponse>> listBatches(
            @RequestParam(required = false) Long kitchenWarehouseId,
            @RequestParam(required = false) Long productId) {
        return ApiResponse.success(finishedGoodsInventoryService.listBatches(kitchenWarehouseId, productId));
    }
}
