package com.chickenhub.ordering.service;

import com.chickenhub.ordering.domain.StoreOrderStatus;
import com.chickenhub.ordering.dto.request.*;
import com.chickenhub.ordering.dto.response.AllocatableOrderItemDto;
import com.chickenhub.ordering.dto.response.ConfirmedDemandResponse;
import com.chickenhub.ordering.dto.response.StoreOrderResponse;
import com.chickenhub.shared.pagination.PageRequestDto;
import com.chickenhub.shared.pagination.PageResponse;

import java.time.LocalDate;
import java.util.List;

public interface StoreOrderService {

    /**
     * Store creates a new DRAFT order (BR-ORD-01).
     */
    StoreOrderResponse createOrder(CreateStoreOrderRequest request, Long authenticatedStoreId, Long userId, String userEmail);

    /**
     * Store submits order to Central Kitchen (BR-ORD-02).
     */
    StoreOrderResponse submitOrder(Long orderId, Long authenticatedStoreId, Long userId, String userEmail);

    /**
     * Store updates items or delivery date (BR-ORD-04, BR-ORD-05).
     */
    StoreOrderResponse updateOrder(Long orderId, UpdateStoreOrderRequest request, Long authenticatedStoreId, Long userId, String userEmail);

    /**
     * Coordinator/Manager overrides order cut-off policy with mandatory audit reason (OBR-02, BR-ORD-11).
     */
    StoreOrderResponse overrideCutoff(Long orderId, OverrideCutoffRequest request, Long coordinatorUserId, String coordinatorEmail);

    /**
     * Coordinator locks the order and starts review (BR-ORD-06).
     */
    StoreOrderResponse startReview(Long orderId, Long coordinatorUserId, String coordinatorEmail);

    /**
     * Coordinator requests demand revision from Store (BR-ORD-07).
     */
    StoreOrderResponse requestRevision(Long orderId, RevisionOrderRequest request, Long coordinatorUserId, String coordinatorEmail);

    /**
     * Coordinator approves order, confirms quantities, and freezes unit price snapshot (BR-ORD-09, BR-ORD-10).
     */
    StoreOrderResponse approveOrder(Long orderId, ApproveOrderRequest request, Long coordinatorUserId, String coordinatorEmail);

    /**
     * Coordinator rejects order with mandatory reason (BR-ORD-08).
     */
    StoreOrderResponse rejectOrder(Long orderId, RejectOrderRequest request, Long coordinatorUserId, String coordinatorEmail);

    /**
     * Store Staff or Coordinator cancels order with mandatory reason (BR-ORD-05, BR-ORD-08).
     */
    StoreOrderResponse cancelOrder(Long orderId, CancelOrderRequest request, Long actorUserId, String actorEmail, Long userStoreId, boolean isStoreStaff);

    /**
     * Retrieves single order by ID with permission checks (BR-ORD-03).
     */
    StoreOrderResponse getOrderById(Long orderId, Long userStoreId, boolean isStoreStaff);

    /**
     * Retrieves paginated orders for a specific Franchise Store.
     */
    PageResponse<StoreOrderResponse> getStoreOrders(Long storeId, StoreOrderStatus status, LocalDate deliveryDate, PageRequestDto pageRequest);

    /**
     * Retrieves paginated orders awaiting review/approval for Coordinator.
     */
    PageResponse<StoreOrderResponse> getOrdersForApproval(StoreOrderStatus status, LocalDate deliveryDate, Long storeId, PageRequestDto pageRequest);

    /**
     * Demand Read Model: aggregates confirmed demand for Phase 4 (BR-DEM-01, BR-DEM-02).
     */
    List<ConfirmedDemandResponse> getConfirmedDemand(LocalDate deliveryDate, Long productId);

    /**
     * Cross-module Query: returns an order item if its parent order is APPROVED or FULFILLING (BR-DEM-01).
     */
    AllocatableOrderItemDto getAllocatableOrderItem(Long storeOrderItemId);

    /**
     * Cross-module Query: returns all APPROVED/FULFILLING order items sorted by OBR-01 priority
     * (Requested Delivery Date ASC, then Approved At ASC).
     */
    List<AllocatableOrderItemDto> getApprovedDemandQueue(Long productId);

    /**
     * Cross-module Command: transitions an APPROVED order to FULFILLING upon first Shipment dispatch.
     * Idempotent if the order is already in FULFILLING state.
     */
    void markOrderFulfillingIfApproved(Long orderId, Long actorUserId, String actorEmail);

    /**
     * Cross-module Command: transitions a FULFILLING order to COMPLETED once all items satisfy
     * SUM(Accepted) + SUM(SettledShortfall) >= Approved and no blocking discrepancy remains (INV-FUL-03).
     */
    void markOrderCompletedIfFulfilling(Long orderId, Long actorUserId, String actorEmail, String reason);
}
