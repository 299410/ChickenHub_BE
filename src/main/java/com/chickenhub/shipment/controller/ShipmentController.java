package com.chickenhub.shipment.controller;

import com.chickenhub.security.CurrentUser;
import com.chickenhub.shared.dto.ApiResponse;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.pagination.PageRequestDto;
import com.chickenhub.shared.pagination.PageResponse;
import com.chickenhub.shipment.domain.ShipmentStatus;
import com.chickenhub.shipment.dto.request.CancelShipmentRequest;
import com.chickenhub.shipment.dto.request.CreateShipmentRequest;
import com.chickenhub.shipment.dto.response.ShipmentResponse;
import com.chickenhub.shipment.service.ShipmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/shipments")
@RequiredArgsConstructor
@Tag(name = "Shipment & Logistics", description = "APIs for Cold-Chain Shipment Planning, Packing, Dispatch & Delivery Tracking")
public class ShipmentController {

    private final ShipmentService shipmentService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Danh sách chuyến giao hàng (tự động lọc theo cửa hàng nếu là STORE_STAFF)")
    public ApiResponse<PageResponse<ShipmentResponse>> getShipments(
            @RequestParam(required = false) Long destinationStoreId,
            @RequestParam(required = false) ShipmentStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate plannedDeliveryDate,
            @Valid PageRequestDto pageRequest) {
        Long effectiveStoreId = destinationStoreId;
        if (CurrentUser.isStoreStaff()) {
            effectiveStoreId = CurrentUser.getStoreId()
                    .orElseThrow(() -> new DomainRuleViolationException("Tài khoản chưa được gán vào Cửa hàng"));
        }
        return ApiResponse.success(shipmentService.getShipments(effectiveStoreId, status, plannedDeliveryDate, pageRequest));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('COORDINATOR', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Tạo chuyến giao hàng mới (gán OrderItems + FG Batches đạt FEFO/MRSL, cùng 1 Store đích)")
    public ApiResponse<ShipmentResponse> createShipment(@Valid @RequestBody CreateShipmentRequest request) {
        ShipmentResponse response = shipmentService.createShipment(
                request, CurrentUser.getUserId(), CurrentUser.getEmail());
        return ApiResponse.success("Tạo chuyến giao hàng thành công", response);
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Chi tiết chuyến giao hàng")
    public ApiResponse<ShipmentResponse> getShipmentById(@PathVariable Long id) {
        Long userStoreId = CurrentUser.getStoreId().orElse(null);
        return ApiResponse.success(shipmentService.getShipmentById(id, userStoreId, CurrentUser.isStoreStaff()));
    }

    @PostMapping("/{id}/start-packing")
    @PreAuthorize("hasAnyRole('KITCHEN_STAFF', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Bếp bắt đầu đóng gói chuyến hàng (PLANNED -> PACKING)")
    public ApiResponse<ShipmentResponse> startPacking(@PathVariable Long id) {
        return ApiResponse.success("Đã bắt đầu đóng gói chuyến hàng", shipmentService.startPacking(id));
    }

    @PostMapping("/{id}/ready-to-dispatch")
    @PreAuthorize("hasAnyRole('KITCHEN_STAFF', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Đóng gói hoàn tất, sẵn sàng bàn giao xe (PACKING -> READY_TO_DISPATCH)")
    public ApiResponse<ShipmentResponse> readyToDispatch(@PathVariable Long id) {
        return ApiResponse.success("Chuyến hàng đã sẵn sàng xuất kho", shipmentService.readyToDispatch(id));
    }

    @PostMapping("/{id}/dispatch")
    @PreAuthorize("hasAnyRole('KITCHEN_STAFF', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Xuất kho giao hàng atomic: trừ FG On-Hand, tạo vận đơn và chuyển Order -> FULFILLING (READY_TO_DISPATCH -> IN_TRANSIT)")
    public ApiResponse<ShipmentResponse> dispatch(@PathVariable Long id) {
        ShipmentResponse response = shipmentService.dispatch(id, CurrentUser.getUserId(), CurrentUser.getEmail());
        return ApiResponse.success("Xuất kho và bàn giao vận chuyển thành công", response);
    }

    @PostMapping("/{id}/mark-delivered")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'KITCHEN_STAFF', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Xác nhận xe đã giao tới cửa hàng cho đội xe nội bộ (IN_TRANSIT -> DELIVERED, chưa tăng kho Store)")
    public ApiResponse<ShipmentResponse> markDelivered(@PathVariable Long id) {
        return ApiResponse.success("Chuyến hàng đã tới cửa hàng (chờ Store kiểm nhận)", shipmentService.markDelivered(id));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Hủy chuyến hàng (PLANNED/PACKING) và giải phóng đặt chỗ thành phẩm")
    public ApiResponse<ShipmentResponse> cancel(
            @PathVariable Long id,
            @Valid @RequestBody CancelShipmentRequest request) {
        return ApiResponse.success("Đã hủy chuyến hàng và giải phóng tồn kho thành phẩm", shipmentService.cancel(id, request));
    }
}
