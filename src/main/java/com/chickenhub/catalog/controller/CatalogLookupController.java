package com.chickenhub.catalog.controller;

import com.chickenhub.catalog.domain.ProductCategory;
import com.chickenhub.catalog.domain.UnitOfMeasure;
import com.chickenhub.catalog.repository.ProductCategoryRepository;
import com.chickenhub.catalog.repository.UnitOfMeasureRepository;
import com.chickenhub.shared.dto.ApiResponse;
import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.ErrorCode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/catalog-lookups")
@RequiredArgsConstructor
@Tag(name = "Catalog Lookups", description = "Lookups for Categories and Units of Measure")
public class CatalogLookupController {

    private final UnitOfMeasureRepository uomRepository;
    private final ProductCategoryRepository categoryRepository;

    @GetMapping("/uoms")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Lấy danh sách Đơn vị đo lường (UoM)")
    public ApiResponse<List<UnitOfMeasure>> getUoms() {
        return ApiResponse.success(uomRepository.findAll());
    }

    @GetMapping("/categories")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Lấy danh sách Nhóm sản phẩm")
    public ApiResponse<List<ProductCategory>> getCategories() {
        return ApiResponse.success(categoryRepository.findAll());
    }

    @PostMapping("/categories")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "Tạo mới Nhóm sản phẩm (FR-CAT-001)")
    public ApiResponse<ProductCategory> createCategory(@Valid @RequestBody CategoryRequest request) {
        ProductCategory saved = categoryRepository.save(new ProductCategory(request.getName(), request.getDescription()));
        return ApiResponse.success("Tạo nhóm sản phẩm thành công", saved);
    }

    @PatchMapping("/categories/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "Cập nhật Nhóm sản phẩm (FR-CAT-001)")
    public ApiResponse<ProductCategory> updateCategory(@PathVariable Long id, @RequestBody CategoryUpdateRequest request) {
        ProductCategory cat = categoryRepository.findById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy nhóm sản phẩm: " + id));
        cat.update(request.getName(), request.getDescription(), request.getActive());
        return ApiResponse.success("Cập nhật nhóm sản phẩm thành công", categoryRepository.save(cat));
    }

    @PostMapping("/uoms")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "Tạo mới Đơn vị đo lường (FR-CAT-003)")
    public ApiResponse<UnitOfMeasure> createUom(@Valid @RequestBody UomRequest request) {
        String normalizedCode = request.getCode().trim().toUpperCase();
        if (uomRepository.findByCode(normalizedCode).isPresent()) {
            throw new BaseException(ErrorCode.RESOURCE_ALREADY_EXISTS, "Mã đơn vị tính đã tồn tại: " + normalizedCode);
        }
        UnitOfMeasure saved = uomRepository.save(new UnitOfMeasure(normalizedCode, request.getName()));
        return ApiResponse.success("Tạo đơn vị tính thành công", saved);
    }

    @Getter
    @NoArgsConstructor
    public static class CategoryRequest {
        @NotBlank(message = "Tên nhóm sản phẩm không được để trống")
        private String name;
        private String description;
    }

    @Getter
    @NoArgsConstructor
    public static class CategoryUpdateRequest {
        private String name;
        private String description;
        private Boolean active;
    }

    @Getter
    @NoArgsConstructor
    public static class UomRequest {
        @NotBlank(message = "Mã đơn vị tính không được để trống")
        private String code;
        @NotBlank(message = "Tên đơn vị tính không được để trống")
        private String name;
    }
}
