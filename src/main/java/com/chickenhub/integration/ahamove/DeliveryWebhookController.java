package com.chickenhub.integration.ahamove;

import com.chickenhub.shared.dto.ApiResponse;
import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.ErrorCode;
import com.chickenhub.shipment.dto.response.ShipmentResponse;
import com.chickenhub.shipment.service.ShipmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * External Delivery Provider Webhook endpoint (System Spec v2.0, Section 41 & FR-SHP-007).
 * Enforces secret validation and event deduplication.
 * DELIVERED updates Shipment transport state only — never creates Store Inventory or Billing (BR-SHP-07).
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/integrations/delivery")
@RequiredArgsConstructor
@Tag(name = "Delivery Integrations", description = "Webhooks for External Logistics Providers (Ahamove)")
public class DeliveryWebhookController {

    private final ShipmentService shipmentService;
    private final Set<String> processedEventIds = ConcurrentHashMap.newKeySet();

    @Value("${chickenhub.ahamove.webhook-secret:chickenhub-dev-webhook-secret}")
    private String webhookSecret;

    @PostMapping("/{provider}/webhook")
    @Operation(summary = "Nhận Webhook cập nhật trạng thái giao hàng từ đối tác (Ahamove)")
    public ApiResponse<ShipmentResponse> handleWebhook(
            @PathVariable String provider,
            @RequestHeader(value = "X-Webhook-Secret", required = false) String secretHeader,
            @Valid @RequestBody DeliveryWebhookPayload payload) {

        if (webhookSecret != null && !webhookSecret.isBlank() && !webhookSecret.equals(secretHeader)) {
            throw new BaseException(ErrorCode.UNAUTHORIZED, "Chữ ký Webhook đối tác không hợp lệ");
        }

        if (payload.getEventId() != null && !payload.getEventId().isBlank()) {
            if (!processedEventIds.add(provider.toLowerCase() + ":" + payload.getEventId().trim())) {
                log.info("Ignored duplicate delivery webhook eventId={} provider={}", payload.getEventId(), provider);
                return ApiResponse.success("Sự kiện webhook trùng lặp đã được bỏ qua (idempotent)", null);
            }
        }

        ShipmentResponse updated = shipmentService.handleProviderStatusUpdate(
                payload.getProviderDeliveryId(), payload.getStatus());
        return ApiResponse.success("Cập nhật trạng thái vận đơn thành công", updated);
    }

    @Data
    public static class DeliveryWebhookPayload {
        private String eventId;

        @NotBlank(message = "providerDeliveryId không được để trống")
        private String providerDeliveryId;

        @NotBlank(message = "status không được để trống")
        private String status;
    }
}
