package com.chickenhub.organization.controller;

import com.chickenhub.organization.dto.StoreDto;
import com.chickenhub.organization.service.StoreService;
import com.chickenhub.shared.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/stores")
@RequiredArgsConstructor
@Tag(name = "Franchise Stores", description = "APIs for Franchise Store Management")
public class StoreController {

    private final StoreService storeService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "Tạo mới Cửa hàng Franchise (Admin / Manager only)")
    public ApiResponse<StoreDto.Response> createStore(@Valid @RequestBody StoreDto.CreateRequest request) {
        StoreDto.Response response = storeService.createStore(request);
        return ApiResponse.success("Tạo cửa hàng thành công", response);
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Lấy danh sách các Cửa hàng Franchise")
    public ApiResponse<List<StoreDto.Response>> getAllStores() {
        return ApiResponse.success(storeService.getAllStores());
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Xem thông tin chi tiết Cửa hàng và Kho đi kèm")
    public ApiResponse<StoreDto.Response> getStoreById(@PathVariable Long id) {
        return ApiResponse.success(storeService.getStoreById(id));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "Cập nhật thông tin Cửa hàng Franchise (Admin / Manager only)")
    public ApiResponse<StoreDto.Response> updateStore(
            @PathVariable Long id,
            @Valid @RequestBody StoreDto.UpdateRequest request) {
        StoreDto.Response response = storeService.updateStore(id, request);
        return ApiResponse.success("Cập nhật cửa hàng thành công", response);
    }
}
