package com.chickenhub.policy.controller;

import com.chickenhub.policy.domain.DailyProductCapacityPolicy;
import com.chickenhub.policy.domain.StorePaymentTermPolicy;
import com.chickenhub.policy.domain.SystemPolicy;
import com.chickenhub.policy.service.PolicyService;
import com.chickenhub.shared.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/policies")
@RequiredArgsConstructor
@Tag(name = "Operational Policies", description = "APIs for Cut-off Time, Payment Terms & Daily Capacity Guardrails (FR-POL-001..005)")
public class PolicyController {

    private final PolicyService policyService;

    @GetMapping("/order-cutoff")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Xem cấu hình giờ chốt đơn (Order Cut-off Policy, OBR-02)")
    public ApiResponse<SystemPolicy> getOrderCutoff() {
        return ApiResponse.success(policyService.getSystemPolicy());
    }

    @PutMapping("/order-cutoff")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "Cập nhật giờ chốt đơn động (OBR-02, FR-POL-005)")
    public ApiResponse<SystemPolicy> updateOrderCutoff(@Valid @RequestBody CutoffUpdateRequest request) {
        return ApiResponse.success("Cập nhật giờ chốt đơn thành công", policyService.updateOrderCutoff(request.getOrderCutoffTime()));
    }

    @GetMapping("/payment-terms")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN', 'COORDINATOR', 'STORE_STAFF')")
    @Operation(summary = "Xem chính sách kỳ hạn thanh toán mặc định và theo từng Cửa hàng (OBR-11)")
    public ApiResponse<Map<String, Object>> getPaymentTerms() {
        SystemPolicy global = policyService.getSystemPolicy();
        List<StorePaymentTermPolicy> storeOverrides = policyService.listStorePaymentTerms();
        return ApiResponse.success(Map.of(
                "defaultPaymentTermDays", global.getDefaultPaymentTermDays(),
                "storeOverrides", storeOverrides
        ));
    }

    @PutMapping("/payment-terms")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "Cập nhật kỳ hạn thanh toán (global nếu không truyền storeId, hoặc theo Store, OBR-11)")
    public ApiResponse<Object> updatePaymentTerms(@Valid @RequestBody PaymentTermUpdateRequest request) {
        if (request.getStoreId() == null) {
            return ApiResponse.success("Cập nhật kỳ hạn thanh toán mặc định thành công",
                    policyService.updateDefaultPaymentTermDays(request.getPaymentTermDays()));
        }
        return ApiResponse.success("Cập nhật kỳ hạn thanh toán của cửa hàng thành công",
                policyService.upsertStorePaymentTerm(request.getStoreId(), request.getPaymentTermDays()));
    }

    @GetMapping("/production-capacity")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN', 'COORDINATOR', 'KITCHEN_STAFF')")
    @Operation(summary = "Danh sách cấu hình trần công suất theo Product + Planned Date (OBR-04)")
    public ApiResponse<List<DailyProductCapacityPolicy>> getDailyCapacities(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate plannedDate) {
        return ApiResponse.success(policyService.listDailyCapacities(plannedDate));
    }

    @PutMapping("/production-capacity")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "Cấu hình trần công suất sản xuất cho Product + Ngày cụ thể (OBR-04, FR-POL-003)")
    public ApiResponse<DailyProductCapacityPolicy> upsertDailyCapacity(@Valid @RequestBody DailyCapacityRequest request) {
        return ApiResponse.success("Cập nhật trần công suất ngày thành công",
                policyService.upsertDailyCapacity(
                        request.getKitchenWarehouseId(), request.getProductId(),
                        request.getPlannedDate(), request.getMaxQuantity()));
    }

    @Data
    public static class CutoffUpdateRequest {
        @NotBlank(message = "Giờ chốt đơn (HH:mm) không được để trống")
        private String orderCutoffTime;
    }

    @Data
    public static class PaymentTermUpdateRequest {
        private Long storeId;
        @Min(value = 0, message = "Số ngày kỳ hạn thanh toán phải >= 0")
        private int paymentTermDays;
    }

    @Data
    public static class DailyCapacityRequest {
        @NotNull private Long kitchenWarehouseId;
        @NotNull private Long productId;
        @NotNull private LocalDate plannedDate;
        @NotNull @DecimalMin("0.001") private BigDecimal maxQuantity;
    }
}
