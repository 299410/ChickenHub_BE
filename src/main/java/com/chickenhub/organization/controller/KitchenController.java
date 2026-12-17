package com.chickenhub.organization.controller;

import com.chickenhub.organization.dto.KitchenDto;
import com.chickenhub.organization.service.KitchenService;
import com.chickenhub.shared.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/kitchens")
@RequiredArgsConstructor
@Tag(name = "Central Kitchens", description = "APIs for Central Kitchen Organization")
public class KitchenController {

    private final KitchenService kitchenService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Tạo mới Bếp trung tâm (Admin only)")
    public ApiResponse<KitchenDto.Response> createKitchen(@Valid @RequestBody KitchenDto.CreateRequest request) {
        KitchenDto.Response response = kitchenService.createKitchen(request);
        return ApiResponse.success("Tạo bếp trung tâm thành công", response);
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Lấy danh sách tất cả các Bếp trung tâm")
    public ApiResponse<List<KitchenDto.Response>> getAllKitchens() {
        return ApiResponse.success(kitchenService.getAllKitchens());
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Lấy thông tin chi tiết một Bếp trung tâm")
    public ApiResponse<KitchenDto.Response> getKitchenById(@PathVariable Long id) {
        return ApiResponse.success(kitchenService.getKitchenById(id));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Cập nhật thông tin Bếp trung tâm (Admin only)")
    public ApiResponse<KitchenDto.Response> updateKitchen(
            @PathVariable Long id,
            @Valid @RequestBody KitchenDto.UpdateRequest request) {
        KitchenDto.Response response = kitchenService.updateKitchen(id, request);
        return ApiResponse.success("Cập nhật bếp trung tâm thành công", response);
    }
}
