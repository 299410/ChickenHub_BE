package com.chickenhub.production.controller;

import com.chickenhub.production.domain.ProductionPlanStatus;
import com.chickenhub.production.dto.request.CancelProductionPlanRequest;
import com.chickenhub.production.dto.request.CompleteProductionRequest;
import com.chickenhub.production.dto.request.CreateProductionPlanRequest;
import com.chickenhub.production.dto.response.ProductionPlanResponse;
import com.chickenhub.production.dto.response.SuggestedProductionRequirementResponse;
import com.chickenhub.production.service.ProductionPlanService;
import com.chickenhub.security.CurrentUser;
import com.chickenhub.shared.dto.ApiResponse;
import com.chickenhub.shared.pagination.PageRequestDto;
import com.chickenhub.shared.pagination.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/production-plans")
@RequiredArgsConstructor
@Tag(name = "Production Planning", description = "APIs for Central Kitchen Production Planning & Execution")
public class ProductionPlanController {

    private final ProductionPlanService productionPlanService;

    @GetMapping
    @PreAuthorize("hasAnyRole('COORDINATOR', 'MANAGER', 'KITCHEN_STAFF', 'ADMIN')")
    @Operation(summary = "Danh sách kế hoạch sản xuất theo ngày / trạng thái / sản phẩm")
    public ApiResponse<PageResponse<ProductionPlanResponse>> getPlans(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate plannedDate,
            @RequestParam(required = false) ProductionPlanStatus status,
            @RequestParam(required = false) Long productId,
            @Valid PageRequestDto pageRequest) {
        return ApiResponse.success(productionPlanService.getPlans(plannedDate, status, productId, pageRequest));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('COORDINATOR', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Tạo mới kế hoạch sản xuất (snapshot Recipe ACTIVE, phân bổ đơn hàng & kiểm tra công suất)")
    public ApiResponse<ProductionPlanResponse> createPlan(@Valid @RequestBody CreateProductionPlanRequest request) {
        ProductionPlanResponse response = productionPlanService.createPlan(
                request, CurrentUser.getUserId(), CurrentUser.isAdminOrManager());
        return ApiResponse.success("Tạo kế hoạch sản xuất thành công", response);
    }

    @GetMapping("/suggested-requirements")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'MANAGER', 'KITCHEN_STAFF', 'ADMIN')")
    @Operation(summary = "Đề xuất Nhu cầu sản xuất ròng (Net Production Requirement) theo Confirmed Demand + Safety Stock - Available FG (OBR-03)")
    public ApiResponse<List<SuggestedProductionRequirementResponse>> getSuggestedRequirements(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate deliveryDate,
            @RequestParam Long kitchenWarehouseId) {
        return ApiResponse.success(productionPlanService.getSuggestedRequirements(deliveryDate, kitchenWarehouseId));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'MANAGER', 'KITCHEN_STAFF', 'ADMIN')")
    @Operation(summary = "Chi tiết kế hoạch sản xuất kèm định mức vật tư snapshot và danh sách phân bổ")
    public ApiResponse<ProductionPlanResponse> getPlanById(@PathVariable Long id) {
        return ApiResponse.success(productionPlanService.getPlanById(id));
    }

    @PostMapping("/{id}/reserve-materials")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Phong tỏa 100% nguyên liệu theo định mức snapshot (FEFO + row lock)")
    public ApiResponse<ProductionPlanResponse> reserveMaterials(@PathVariable Long id) {
        ProductionPlanResponse response = productionPlanService.reserveMaterials(id);
        return ApiResponse.success("Phong tỏa nguyên liệu thành công", response);
    }

    @PostMapping("/{id}/mark-ready")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Chuyển kế hoạch sang READY_TO_PRODUCE sau khi đủ vật tư và đạt trần công suất")
    public ApiResponse<ProductionPlanResponse> markReady(@PathVariable Long id) {
        ProductionPlanResponse response = productionPlanService.markReady(id);
        return ApiResponse.success("Kế hoạch đã sẵn sàng sản xuất (READY_TO_PRODUCE)", response);
    }

    @PostMapping("/{id}/start")
    @PreAuthorize("hasAnyRole('KITCHEN_STAFF', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Bắt đầu sản xuất (IN_PRODUCTION) và trừ tồn kho nguyên liệu vật lý")
    public ApiResponse<ProductionPlanResponse> startProduction(@PathVariable Long id) {
        ProductionPlanResponse response = productionPlanService.startProduction(id, CurrentUser.getUserId());
        return ApiResponse.success("Đã bắt đầu sản xuất và xuất kho nguyên liệu", response);
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasAnyRole('KITCHEN_STAFF', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Hoàn tất sản xuất (COMPLETED), đối soát vật tư và tạo Lô thành phẩm (FG Batch)")
    public ApiResponse<ProductionPlanResponse> completeProduction(
            @PathVariable Long id,
            @Valid @RequestBody CompleteProductionRequest request) {
        ProductionPlanResponse response = productionPlanService.completeProduction(id, request, CurrentUser.getUserId());
        return ApiResponse.success("Hoàn tất sản xuất và nhập kho thành phẩm thành công", response);
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Hủy kế hoạch sản xuất (PLANNED/READY_TO_PRODUCE) và giải phóng nguyên liệu đã phong tỏa")
    public ApiResponse<ProductionPlanResponse> cancelPlan(
            @PathVariable Long id,
            @Valid @RequestBody CancelProductionPlanRequest request) {
        ProductionPlanResponse response = productionPlanService.cancelPlan(id, request);
        return ApiResponse.success("Đã hủy kế hoạch sản xuất", response);
    }
}
