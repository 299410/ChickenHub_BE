package com.chickenhub.ordering.dto.response;

import com.chickenhub.ordering.domain.StoreOrderStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StoreOrderStatusHistoryResponse {

    private Long id;
    private StoreOrderStatus fromStatus;
    private StoreOrderStatus toStatus;
    private String toStatusDescription;
    private Long changedBy;
    private String changedByEmail;
    private String reason;
    private Instant changedAt;
}
