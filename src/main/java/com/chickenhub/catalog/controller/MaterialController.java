package com.chickenhub.catalog.controller;

import com.chickenhub.catalog.dto.MaterialDto;
import com.chickenhub.catalog.service.MaterialService;
import com.chickenhub.shared.dto.ApiResponse;
import com.chickenhub.shared.pagination.PageRequestDto;
import com.chickenhub.shared.pagination.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/materials")
@RequiredArgsConstructor
@Tag(name = "Material Catalog", description = "APIs for Raw Materials (Kitchen only)")
public class MaterialController {

    private final MaterialService materialService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'KITCHEN_STAFF')")
    @Operation(summary = "Tạo mới Nguyên liệu thô")
    public ApiResponse<MaterialDto.Response> createMaterial(@Valid @RequestBody MaterialDto.CreateRequest request) {
        MaterialDto.Response response = materialService.createMaterial(request);
        return ApiResponse.success("Tạo nguyên liệu thành công", response);
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Lấy danh sách nguyên liệu thô")
    public ApiResponse<PageResponse<MaterialDto.Response>> getMaterials(@Valid PageRequestDto pageRequest) {
        return ApiResponse.success(materialService.getMaterials(pageRequest.toPageable()));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Xem chi tiết nguyên liệu")
    public ApiResponse<MaterialDto.Response> getMaterialById(@PathVariable Long id) {
        return ApiResponse.success(materialService.getMaterialById(id));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'KITCHEN_STAFF')")
    @Operation(summary = "Cập nhật thông tin nguyên liệu (FR-CAT-003)")
    public ApiResponse<MaterialDto.Response> updateMaterial(
            @PathVariable Long id,
            @Valid @RequestBody MaterialDto.UpdateRequest request) {
        return ApiResponse.success("Cập nhật nguyên liệu thành công", materialService.updateMaterial(id, request));
    }
}
