package com.chickenhub.catalog.controller;

import com.chickenhub.catalog.domain.ProductCategory;
import com.chickenhub.catalog.domain.UnitOfMeasure;
import com.chickenhub.catalog.repository.ProductCategoryRepository;
import com.chickenhub.catalog.repository.UnitOfMeasureRepository;
import com.chickenhub.shared.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
}
