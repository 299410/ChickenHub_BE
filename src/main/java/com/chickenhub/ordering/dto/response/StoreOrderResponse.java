package com.chickenhub.ordering.dto.response;

import com.chickenhub.ordering.domain.StoreOrderStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StoreOrderResponse {

    private Long id;
    private String orderNumber;
    private Long storeId;
    private String storeCode;
    private String storeName;
    private LocalDate requestedDeliveryDate;
    private StoreOrderStatus status;
    private String statusDescription;
    private BigDecimal totalAmount;
    private String note;
    private String rejectionReason;
    private String cancellationReason;
    private String revisionNote;
    private boolean cutoffOverridden;
    private String cutoffOverrideReason;
    
    private Instant submittedAt;
    private Instant reviewStartedAt;
    private Instant approvedAt;
    private Instant completedAt;
    private Instant cancelledAt;

    private Long approvedByUserId;
    private String approvedByEmail;
    private String createdBy;
    private Instant createdAt;
    private Instant updatedAt;

    private List<StoreOrderItemResponse> items;
    private List<StoreOrderStatusHistoryResponse> statusHistory;
}
