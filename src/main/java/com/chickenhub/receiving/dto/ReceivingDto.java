package com.chickenhub.receiving.dto;

import com.chickenhub.receiving.domain.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public class ReceivingDto {

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StartReceivingRequest {
        private String note;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class InspectItemRequest {
        @NotNull(message = "receivedQuantity không được để trống")
        @DecimalMin(value = "0.0", message = "receivedQuantity phải >= 0")
        private BigDecimal receivedQuantity;

        @NotNull(message = "acceptedQuantity không được để trống")
        @DecimalMin(value = "0.0", message = "acceptedQuantity phải >= 0")
        private BigDecimal acceptedQuantity;

        @NotNull(message = "rejectedQuantity không được để trống")
        @DecimalMin(value = "0.0", message = "rejectedQuantity phải >= 0")
        private BigDecimal rejectedQuantity;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreateDiscrepancyRequest {
        @NotNull(message = "Loại sai lệch (MISSING, DAMAGED, EXCESS, WRONG_PRODUCT) không được để trống")
        private DiscrepancyType type;

        @NotNull(message = "Số lượng sai lệch không được để trống")
        @DecimalMin(value = "0.001", message = "Số lượng sai lệch phải lớn hơn 0")
        private BigDecimal quantity;

        @NotBlank(message = "Lý do sai lệch là bắt buộc")
        private String reason;

        private boolean blocking;
        private String evidenceUrl;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ResolveDiscrepancyRequest {
        @NotNull(message = "Bên chịu trách nhiệm không được để trống (OBR-08)")
        private ResponsibleParty responsibleParty;

        @NotBlank(message = "Bằng chứng/lý do phân định trách nhiệm là bắt buộc (OBR-08)")
        private String responsibilityNote;

        @NotNull(message = "Hướng xử lý (ResolutionType) không được để trống")
        private ResolutionType resolutionType;

        private String resolutionNote;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CloseShortfallRequest {
        private Long discrepancyId;

        @NotNull(message = "Số lượng tất toán thiếu hụt không được để trống")
        @DecimalMin(value = "0.001", message = "Số lượng tất toán thiếu hụt phải lớn hơn 0")
        private BigDecimal settledShortfallQuantity;

        @NotNull(message = "Loại tất toán (CLOSE_SHORTFALL, CREDIT_AND_CLOSE, NO_REPLACEMENT) không được để trống")
        private SettlementType settlementType;

        @NotBlank(message = "Lý do đóng phần thiếu hụt là bắt buộc (OBR-09)")
        private String reason;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReceivingItemResponse {
        private Long id;
        private Long shipmentItemId;
        private Long storeOrderId;
        private Long storeOrderItemId;
        private Long productId;
        private Long finishedGoodsBatchId;
        private BigDecimal shippedQuantity;
        private BigDecimal receivedQuantity;
        private BigDecimal acceptedQuantity;
        private BigDecimal rejectedQuantity;

        public static ReceivingItemResponse fromEntity(ReceivingItem i) {
            return ReceivingItemResponse.builder()
                    .id(i.getId())
                    .shipmentItemId(i.getShipmentItemId())
                    .storeOrderId(i.getStoreOrderId())
                    .storeOrderItemId(i.getStoreOrderItemId())
                    .productId(i.getProductId())
                    .finishedGoodsBatchId(i.getFinishedGoodsBatchId())
                    .shippedQuantity(i.getShippedQuantity())
                    .receivedQuantity(i.getReceivedQuantity())
                    .acceptedQuantity(i.getAcceptedQuantity())
                    .rejectedQuantity(i.getRejectedQuantity())
                    .build();
        }
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReceivingResponse {
        private Long id;
        private Long shipmentId;
        private Long storeId;
        private Long storeWarehouseId;
        private ReceivingStatus status;
        private Long receivedByUserId;
        private Instant startedAt;
        private Instant completedAt;
        private String note;
        private List<ReceivingItemResponse> items;

        public static ReceivingResponse fromEntity(Receiving r) {
            return ReceivingResponse.builder()
                    .id(r.getId())
                    .shipmentId(r.getShipmentId())
                    .storeId(r.getStoreId())
                    .storeWarehouseId(r.getStoreWarehouseId())
                    .status(r.getStatus())
                    .receivedByUserId(r.getReceivedByUserId())
                    .startedAt(r.getStartedAt())
                    .completedAt(r.getCompletedAt())
                    .note(r.getNote())
                    .items(r.getItems().stream().map(ReceivingItemResponse::fromEntity).toList())
                    .build();
        }
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DiscrepancyResponse {
        private Long id;
        private Long receivingId;
        private Long receivingItemId;
        private Long storeOrderId;
        private Long storeOrderItemId;
        private DiscrepancyType type;
        private DiscrepancyStatus status;
        private boolean blocking;
        private BigDecimal quantity;
        private String reason;
        private ResponsibleParty responsibleParty;
        private String responsibilityNote;
        private String evidenceUrl;
        private ResolutionType resolutionType;
        private String resolutionNote;
        private Long resolvedByUserId;
        private Instant resolvedAt;
        private Instant createdAt;

        public static DiscrepancyResponse fromEntity(Discrepancy d) {
            return DiscrepancyResponse.builder()
                    .id(d.getId())
                    .receivingId(d.getReceivingId())
                    .receivingItemId(d.getReceivingItemId())
                    .storeOrderId(d.getStoreOrderId())
                    .storeOrderItemId(d.getStoreOrderItemId())
                    .type(d.getType())
                    .status(d.getStatus())
                    .blocking(d.isBlocking())
                    .quantity(d.getQuantity())
                    .reason(d.getReason())
                    .responsibleParty(d.getResponsibleParty())
                    .responsibilityNote(d.getResponsibilityNote())
                    .evidenceUrl(d.getEvidenceUrl())
                    .resolutionType(d.getResolutionType())
                    .resolutionNote(d.getResolutionNote())
                    .resolvedByUserId(d.getResolvedByUserId())
                    .resolvedAt(d.getResolvedAt())
                    .createdAt(d.getCreatedAt())
                    .build();
        }
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SettlementResponse {
        private Long id;
        private Long storeOrderId;
        private Long storeOrderItemId;
        private Long discrepancyId;
        private BigDecimal settledShortfallQuantity;
        private SettlementType settlementType;
        private String reason;
        private Long approvedByUserId;
        private Instant approvedAt;

        public static SettlementResponse fromEntity(FulfillmentSettlement s) {
            return SettlementResponse.builder()
                    .id(s.getId())
                    .storeOrderId(s.getStoreOrderId())
                    .storeOrderItemId(s.getStoreOrderItemId())
                    .discrepancyId(s.getDiscrepancyId())
                    .settledShortfallQuantity(s.getSettledShortfallQuantity())
                    .settlementType(s.getSettlementType())
                    .reason(s.getReason())
                    .approvedByUserId(s.getApprovedByUserId())
                    .approvedAt(s.getApprovedAt())
                    .build();
        }
    }
}
