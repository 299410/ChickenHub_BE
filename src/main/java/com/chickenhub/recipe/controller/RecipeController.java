package com.chickenhub.recipe.controller;

import com.chickenhub.recipe.dto.RecipeDto;
import com.chickenhub.recipe.service.RecipeService;
import com.chickenhub.shared.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/recipes")
@RequiredArgsConstructor
@Tag(name = "Recipe Management", description = "APIs for Product Formulation & Versioning")
public class RecipeController {

    private final RecipeService recipeService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'KITCHEN_STAFF')")
    @Operation(summary = "Tạo mới bản thảo công thức sản xuất (Tự tăng Version)")
    public ApiResponse<RecipeDto.Response> createRecipe(@Valid @RequestBody RecipeDto.CreateRequest request) {
        RecipeDto.Response response = recipeService.createRecipe(request);
        return ApiResponse.success("Tạo bản thảo công thức thành công", response);
    }

    @PostMapping("/{id}/activate")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'KITCHEN_STAFF')")
    @Operation(summary = "Kích hoạt công thức (Tự động đưa phiên bản cũ sang RETIRED)")
    public ApiResponse<RecipeDto.Response> activateRecipe(@PathVariable Long id) {
        RecipeDto.Response response = recipeService.activateRecipe(id);
        return ApiResponse.success("Kích hoạt công thức thành công", response);
    }

    @GetMapping("/product/{productId}/active")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Lấy công thức ACTIVE hiện tại của sản phẩm")
    public ApiResponse<RecipeDto.Response> getActiveRecipe(@PathVariable Long productId) {
        return ApiResponse.success(recipeService.getActiveRecipe(productId));
    }

    @GetMapping("/product/{productId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Lấy lịch sử các phiên bản công thức của sản phẩm")
    public ApiResponse<List<RecipeDto.Response>> getRecipeHistory(@PathVariable Long productId) {
        return ApiResponse.success(recipeService.getRecipeHistory(productId));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Xem chi tiết một công thức theo ID")
    public ApiResponse<RecipeDto.Response> getRecipeById(@PathVariable Long id) {
        return ApiResponse.success(recipeService.getRecipeById(id));
    }
}
