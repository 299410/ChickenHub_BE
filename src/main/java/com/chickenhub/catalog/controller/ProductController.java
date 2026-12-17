package com.chickenhub.catalog.controller;

import com.chickenhub.catalog.dto.ProductDto;
import com.chickenhub.catalog.service.ProductService;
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
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
@Tag(name = "Product Catalog", description = "APIs for Finished Goods Products & Pricing")
public class ProductController {

    private final ProductService productService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "Tạo mới Sản phẩm thành phẩm (Admin / Manager only)")
    public ApiResponse<ProductDto.Response> createProduct(@Valid @RequestBody ProductDto.CreateRequest request) {
        ProductDto.Response response = productService.createProduct(request);
        return ApiResponse.success("Tạo sản phẩm thành công", response);
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Lấy danh sách tất cả sản phẩm")
    public ApiResponse<PageResponse<ProductDto.Response>> getProducts(@Valid PageRequestDto pageRequest) {
        return ApiResponse.success(productService.getProducts(pageRequest.toPageable()));
    }

    @GetMapping("/orderable")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Lấy danh sách sản phẩm cửa hàng có thể đặt hàng")
    public ApiResponse<PageResponse<ProductDto.Response>> getOrderableProducts(@Valid PageRequestDto pageRequest) {
        return ApiResponse.success(productService.getOrderableProducts(pageRequest.toPageable()));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Xem chi tiết một sản phẩm")
    public ApiResponse<ProductDto.Response> getProductById(@PathVariable Long id) {
        return ApiResponse.success(productService.getProductById(id));
    }

    @PutMapping("/{id}/price")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "Cập nhật đơn giá niêm yết của sản phẩm")
    public ApiResponse<ProductDto.Response> updatePrice(@PathVariable Long id, @Valid @RequestBody ProductDto.UpdatePriceRequest request) {
        ProductDto.Response response = productService.updatePrice(id, request);
        return ApiResponse.success("Cập nhật giá thành công", response);
    }

    @PutMapping("/{id}/planning-policy")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "Cập nhật định mức tồn kho an toàn (Safety Stock) & trần công suất ngày (OBR-03, OBR-04)")
    public ApiResponse<ProductDto.Response> updatePlanningPolicy(
            @PathVariable Long id,
            @Valid @RequestBody ProductDto.UpdatePlanningPolicyRequest request) {
        ProductDto.Response response = productService.updatePlanningPolicy(id, request);
        return ApiResponse.success("Cập nhật chính sách sản xuất thành công", response);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "Cập nhật thông tin sản phẩm, MRSL, trạng thái orderable (FR-CAT-002, FR-POL-002)")
    public ApiResponse<ProductDto.Response> updateProduct(
            @PathVariable Long id,
            @Valid @RequestBody ProductDto.UpdateRequest request) {
        return ApiResponse.success("Cập nhật sản phẩm thành công", productService.updateProduct(id, request));
    }

    @PostMapping("/{id}/activate")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "Kích hoạt sản phẩm (ACTIVE)")
    public ApiResponse<ProductDto.Response> activateProduct(@PathVariable Long id) {
        return ApiResponse.success("Kích hoạt sản phẩm thành công", productService.activateProduct(id));
    }

    @PostMapping("/{id}/deactivate")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "Ngừng kinh doanh sản phẩm (INACTIVE & orderable=false)")
    public ApiResponse<ProductDto.Response> deactivateProduct(@PathVariable Long id) {
        return ApiResponse.success("Đã ngừng kích hoạt sản phẩm", productService.deactivateProduct(id));
    }
}
