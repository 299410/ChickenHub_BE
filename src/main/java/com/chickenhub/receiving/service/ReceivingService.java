package com.chickenhub.receiving.service;

import com.chickenhub.inventory.finishedgoods.dto.FinishedGoodsBatchResponse;
import com.chickenhub.inventory.finishedgoods.service.FinishedGoodsInventoryService;
import com.chickenhub.ordering.dto.response.AllocatableOrderItemDto;
import com.chickenhub.ordering.dto.response.StoreOrderItemResponse;
import com.chickenhub.ordering.dto.response.StoreOrderResponse;
import com.chickenhub.ordering.service.StoreOrderService;
import com.chickenhub.receiving.domain.*;
import com.chickenhub.receiving.dto.ReceivingDto;
import com.chickenhub.receiving.repository.DiscrepancyRepository;
import com.chickenhub.receiving.repository.FulfillmentSettlementRepository;
import com.chickenhub.receiving.repository.ReceivingItemRepository;
import com.chickenhub.receiving.repository.ReceivingRepository;
import com.chickenhub.receiving.service.port.ReceivingBillingPort;
import com.chickenhub.receiving.service.port.ReceivingStoreInventoryPort;
import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.exception.ErrorCode;
import com.chickenhub.shared.pagination.PageRequestDto;
import com.chickenhub.shared.pagination.PageResponse;
import com.chickenhub.shared.util.MoneyUtils;
import com.chickenhub.shipment.domain.ShipmentStatus;
import com.chickenhub.shipment.dto.response.ShipmentResponse;
import com.chickenhub.shipment.service.ShipmentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReceivingService {

    private final ReceivingRepository receivingRepository;
    private final ReceivingItemRepository receivingItemRepository;
    private final DiscrepancyRepository discrepancyRepository;
    private final FulfillmentSettlementRepository settlementRepository;
    private final ShipmentService shipmentService;
    private final StoreOrderService storeOrderService;
    private final FinishedGoodsInventoryService finishedGoodsInventoryService;
    private final ReceivingStoreInventoryPort storeInventoryPort;
    private final ReceivingBillingPort billingPort;

    /**
     * Starts Store Receiving inspection for a DELIVERED Shipment (BR-REC-01, BR-SHP-08).
     */
    @Transactional
    public ReceivingDto.ReceivingResponse startReceiving(
            Long shipmentId, ReceivingDto.StartReceivingRequest request,
            Long actorUserId, Long userStoreId, boolean isStoreStaff) {

        ShipmentResponse shipment = shipmentService.getShipmentById(shipmentId, userStoreId, isStoreStaff);
        if (isStoreStaff && !Objects.equals(shipment.getDestinationStoreId(), userStoreId)) {
            throw new BaseException(ErrorCode.STORE_ACCESS_DENIED);
        }
        if (shipment.getStatus() != ShipmentStatus.DELIVERED) {
            throw new DomainRuleViolationException(
                    "Chỉ được bắt đầu kiểm nhận khi chuyến hàng đã ở trạng thái DELIVERED (hiện tại: " + shipment.getStatus() + ")");
        }
        if (receivingRepository.existsByShipmentId(shipmentId)) {
            throw new BaseException(ErrorCode.RESOURCE_ALREADY_EXISTS,
                    "Chuyến hàng #" + shipmentId + " đã có biên bản nhận hàng (BR-SHP-08: tối đa 1 Receiving / Shipment)");
        }

        Receiving receiving = new Receiving(
                shipment.getId(),
                shipment.getDestinationStoreId(),
                shipment.getDestinationStoreWarehouseId(),
                actorUserId,
                request != null ? request.getNote() : null
        );
        for (ShipmentResponse.ShipmentItemResponse si : shipment.getItems()) {
            receiving.addItem(
                    si.getId(),
                    si.getStoreOrderId(),
                    si.getStoreOrderItemId(),
                    si.getProductId(),
                    si.getFinishedGoodsBatchId(),
                    si.getShippedQuantity()
            );
        }

        Receiving saved = receivingRepository.save(receiving);
        log.info("Started Receiving #{} for Shipment #{} at Store #{}", saved.getId(), shipmentId, saved.getStoreId());
        return ReceivingDto.ReceivingResponse.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<ReceivingDto.ReceivingResponse> listReceivings(
            Long storeId, ReceivingStatus status, PageRequestDto pageRequest) {
        Pageable pageable = PageRequest.of(
                pageRequest.getPage(), pageRequest.getSize(), Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Receiving> page;
        if (storeId != null && status != null) {
            page = receivingRepository.findByStoreIdAndStatus(storeId, status, pageable);
        } else if (storeId != null) {
            page = receivingRepository.findByStoreId(storeId, pageable);
        } else if (status != null) {
            page = receivingRepository.findByStatus(status, pageable);
        } else {
            page = receivingRepository.findAll(pageable);
        }
        return PageResponse.of(page.map(ReceivingDto.ReceivingResponse::fromEntity));
    }

    @Transactional(readOnly = true)
    public ReceivingDto.ReceivingResponse getReceivingById(Long receivingId, Long userStoreId, boolean isStoreStaff) {
        Receiving receiving = getReceivingOrThrow(receivingId);
        assertStoreAccess(receiving, userStoreId, isStoreStaff);
        return ReceivingDto.ReceivingResponse.fromEntity(receiving);
    }

    @Transactional
    public ReceivingDto.ReceivingResponse inspectItem(
            Long receivingId, Long receivingItemId, ReceivingDto.InspectItemRequest request,
            Long userStoreId, boolean isStoreStaff) {
        Receiving receiving = getReceivingOrThrow(receivingId);
        assertStoreAccess(receiving, userStoreId, isStoreStaff);

        receiving.inspectItem(
                receivingItemId,
                request.getReceivedQuantity(),
                request.getAcceptedQuantity(),
                request.getRejectedQuantity()
        );
        Receiving saved = receivingRepository.save(receiving);
        return ReceivingDto.ReceivingResponse.fromEntity(saved);
    }

    /**
     * Atomic Complete Receiving transaction (System Spec v2.0 Section 6.6.1, ADR-002):
     * 1. Reject if any blocking discrepancy is still OPEN/UNDER_REVIEW (BR-REC-09).
     * 2. Mark Receiving COMPLETED.
     * 3. Increment StoreInventoryBatch strictly by acceptedQuantity + STORE_RECEIPT movement.
     * 4. Re-evaluate fulfillment obligations for every associated StoreOrder (INV-FUL-03).
     */
    @Transactional
    public ReceivingDto.ReceivingResponse completeReceiving(
            Long receivingId, Long actorUserId, String actorEmail, Long userStoreId, boolean isStoreStaff) {
        Receiving receiving = getReceivingOrThrow(receivingId);
        assertStoreAccess(receiving, userStoreId, isStoreStaff);

        if (discrepancyRepository.existsByReceivingIdAndBlockingTrueAndStatusNot(receivingId, DiscrepancyStatus.RESOLVED)) {
            throw new DomainRuleViolationException(
                    "Không thể hoàn tất Receiving khi vẫn còn phiếu sai lệch chặn hoàn tất (blocking discrepancy) chưa được giải quyết");
        }

        receiving.complete();
        Receiving saved = receivingRepository.save(receiving);

        Set<Long> affectedOrderIds = new LinkedHashSet<>();
        for (ReceivingItem item : saved.getItems()) {
            affectedOrderIds.add(item.getStoreOrderId());
            if (item.getAcceptedQuantity().compareTo(BigDecimal.ZERO) > 0) {
                FinishedGoodsBatchResponse fgBatch = finishedGoodsInventoryService.getBatchById(item.getFinishedGoodsBatchId());
                storeInventoryPort.recordStoreReceipt(
                        saved.getStoreId(),
                        saved.getStoreWarehouseId(),
                        item.getFinishedGoodsBatchId(),
                        item.getProductId(),
                        fgBatch.getBatchNumber(),
                        fgBatch.getExpiryDate(),
                        item.getAcceptedQuantity(),
                        item.getId(),
                        actorUserId
                );
                // ADR-002 / BR-BIL-01: Generate BillableTransaction strictly from Accepted Quantity x Unit Price Snapshot
                AllocatableOrderItemDto orderItemDto = storeOrderService.getAllocatableOrderItem(item.getStoreOrderItemId());
                billingPort.recordBillableTransaction(
                        saved.getStoreId(),
                        saved.getId(),
                        item.getId(),
                        item.getStoreOrderItemId(),
                        null,
                        "RECEIVING",
                        item.getAcceptedQuantity(),
                        orderItemDto.getUnitPriceSnapshot()
                );
            }
        }

        // Evaluate whether any involved StoreOrder now satisfies INV-FUL-03 -> COMPLETED
        for (Long orderId : affectedOrderIds) {
            evaluateAndCompleteOrderIfFulfilled(orderId, actorUserId, actorEmail);
        }

        log.info("Completed Receiving #{} for Shipment #{} by {}", saved.getId(), saved.getShipmentId(), actorEmail);
        return ReceivingDto.ReceivingResponse.fromEntity(saved);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // Discrepancy & ACCEPT_EXTRA (FR-DIS-001..004, BR-REC-06..11, OBR-08)
    // ═══════════════════════════════════════════════════════════════════════════

    @Transactional
    public ReceivingDto.DiscrepancyResponse createDiscrepancy(
            Long receivingItemId, ReceivingDto.CreateDiscrepancyRequest request,
            Long userStoreId, boolean isStoreStaff) {
        ReceivingItem item = receivingItemRepository.findById(receivingItemId)
                .orElseThrow(() -> new BaseException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy ReceivingItem #" + receivingItemId));
        Receiving receiving = item.getReceiving();
        assertStoreAccess(receiving, userStoreId, isStoreStaff);

        Discrepancy discrepancy = new Discrepancy(
                receiving.getId(),
                item.getId(),
                item.getStoreOrderId(),
                item.getStoreOrderItemId(),
                request.getType(),
                request.getQuantity(),
                request.getReason(),
                request.isBlocking(),
                request.getEvidenceUrl()
        );
        Discrepancy saved = discrepancyRepository.save(discrepancy);
        log.info("Created Discrepancy #{} type={} qty={} (UNDETERMINED) on ReceivingItem #{}",
                saved.getId(), saved.getType(), saved.getQuantity(), receivingItemId);
        return ReceivingDto.DiscrepancyResponse.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<ReceivingDto.DiscrepancyResponse> listDiscrepancies(
            DiscrepancyStatus status, PageRequestDto pageRequest) {
        Pageable pageable = PageRequest.of(
                pageRequest.getPage(), pageRequest.getSize(), Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Discrepancy> page = status != null
                ? discrepancyRepository.findByStatus(status, pageable)
                : discrepancyRepository.findAll(pageable);
        return PageResponse.of(page.map(ReceivingDto.DiscrepancyResponse::fromEntity));
    }

    @Transactional
    public ReceivingDto.DiscrepancyResponse startDiscrepancyReview(Long discrepancyId) {
        Discrepancy discrepancy = discrepancyRepository.findById(discrepancyId)
                .orElseThrow(() -> new BaseException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy Discrepancy #" + discrepancyId));
        discrepancy.startReview();
        return ReceivingDto.DiscrepancyResponse.fromEntity(discrepancyRepository.save(discrepancy));
    }

    @Transactional
    public ReceivingDto.DiscrepancyResponse resolveDiscrepancy(
            Long discrepancyId, ReceivingDto.ResolveDiscrepancyRequest request,
            Long actorUserId, String actorEmail) {
        Discrepancy discrepancy = discrepancyRepository.findById(discrepancyId)
                .orElseThrow(() -> new BaseException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy Discrepancy #" + discrepancyId));

        discrepancy.resolve(
                request.getResponsibleParty(),
                request.getResponsibilityNote(),
                request.getResolutionType(),
                request.getResolutionNote(),
                actorUserId
        );
        Discrepancy saved = discrepancyRepository.save(discrepancy);

        // BR-REC-08: ACCEPT_EXTRA adds extra stock to StoreInventory with ACCEPT_EXTRA movement
        if (saved.getResolutionType() == ResolutionType.ACCEPT_EXTRA) {
            ReceivingItem item = receivingItemRepository.findById(saved.getReceivingItemId())
                    .orElseThrow(() -> new BaseException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy ReceivingItem"));
            Receiving receiving = item.getReceiving();
            FinishedGoodsBatchResponse fgBatch = finishedGoodsInventoryService.getBatchById(item.getFinishedGoodsBatchId());
            storeInventoryPort.recordAcceptExtra(
                    receiving.getStoreId(),
                    receiving.getStoreWarehouseId(),
                    item.getFinishedGoodsBatchId(),
                    item.getProductId(),
                    fgBatch.getBatchNumber(),
                    fgBatch.getExpiryDate(),
                    saved.getQuantity(),
                    item.getId(),
                    saved.getId(),
                    actorUserId,
                    saved.getResolutionNote()
            );
            // BR-REC-08 / BR-BIL-04: ACCEPT_EXTRA generates an independent BillableTransaction
            AllocatableOrderItemDto orderItemDto = storeOrderService.getAllocatableOrderItem(item.getStoreOrderItemId());
            billingPort.recordBillableTransaction(
                    receiving.getStoreId(),
                    receiving.getId(),
                    item.getId(),
                    item.getStoreOrderItemId(),
                    saved.getId(),
                    "ACCEPT_EXTRA",
                    saved.getQuantity(),
                    orderItemDto.getUnitPriceSnapshot()
            );
        }

        // Re-evaluate order completion in case a blocking discrepancy was just resolved
        evaluateAndCompleteOrderIfFulfilled(saved.getStoreOrderId(), actorUserId, actorEmail);

        log.info("Resolved Discrepancy #{} party={} resolution={} by {}",
                saved.getId(), saved.getResponsibleParty(), saved.getResolutionType(), actorEmail);
        return ReceivingDto.DiscrepancyResponse.fromEntity(saved);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // Fulfillment Settlement — Close Shortfall (ADR-004, OBR-09, FR-FUL-001..003)
    // ═══════════════════════════════════════════════════════════════════════════

    @Transactional
    public ReceivingDto.SettlementResponse closeShortfall(
            Long storeOrderItemId, ReceivingDto.CloseShortfallRequest request,
            Long actorUserId, String actorEmail) {
        AllocatableOrderItemDto orderItem = storeOrderService.getAllocatableOrderItem(storeOrderItemId);

        BigDecimal acceptedTotal = MoneyUtils.roundQuantity(
                receivingItemRepository.sumCompletedAcceptedQuantityByOrderItemId(storeOrderItemId, ReceivingStatus.COMPLETED));
        BigDecimal alreadySettled = MoneyUtils.roundQuantity(
                settlementRepository.sumSettledShortfallByOrderItemId(storeOrderItemId));
        BigDecimal remainingObligation = MoneyUtils.roundQuantity(
                orderItem.getApprovedQuantity().subtract(acceptedTotal).subtract(alreadySettled));

        if (remainingObligation.compareTo(BigDecimal.ZERO) <= 0) {
            throw new DomainRuleViolationException("Dòng đơn hàng ID=" + storeOrderItemId + " đã hoàn tất nghĩa vụ, không còn phần thiếu hụt để đóng");
        }
        if (request.getSettledShortfallQuantity().compareTo(remainingObligation) > 0) {
            throw new DomainRuleViolationException(
                    String.format("Số lượng Close Shortfall (%s) vượt quá phần thiếu hụt còn lại (%s)",
                            request.getSettledShortfallQuantity(), remainingObligation));
        }

        FulfillmentSettlement settlement = new FulfillmentSettlement(
                orderItem.getOrderId(),
                storeOrderItemId,
                request.getDiscrepancyId(),
                request.getSettledShortfallQuantity(),
                request.getSettlementType(),
                request.getReason(),
                actorUserId
        );
        FulfillmentSettlement saved = settlementRepository.save(settlement);

        // Re-evaluate whether the StoreOrder can now cleanly transition FULFILLING -> COMPLETED (ADR-004)
        evaluateAndCompleteOrderIfFulfilled(orderItem.getOrderId(), actorUserId, actorEmail);

        log.info("Closed shortfall for OrderItem #{} qty={} type={} by {}",
                storeOrderItemId, saved.getSettledShortfallQuantity(), saved.getSettlementType(), actorEmail);
        return ReceivingDto.SettlementResponse.fromEntity(saved);
    }

    private void evaluateAndCompleteOrderIfFulfilled(Long orderId, Long actorUserId, String actorEmail) {
        if (discrepancyRepository.existsByStoreOrderIdAndBlockingTrueAndStatusNot(orderId, DiscrepancyStatus.RESOLVED)) {
            return;
        }
        StoreOrderResponse order = storeOrderService.getOrderById(orderId, null, false);
        if (order.getItems() == null || order.getItems().isEmpty()) {
            return;
        }

        for (StoreOrderItemResponse item : order.getItems()) {
            BigDecimal approved = item.getApprovedQuantity() != null ? item.getApprovedQuantity() : BigDecimal.ZERO;
            BigDecimal accepted = receivingItemRepository.sumCompletedAcceptedQuantityByOrderItemId(
                    item.getId(), ReceivingStatus.COMPLETED);
            BigDecimal settled = settlementRepository.sumSettledShortfallByOrderItemId(item.getId());
            if (accepted.add(settled).compareTo(approved) < 0) {
                return; // At least one item still has unsettled obligation
            }
        }

        storeOrderService.markOrderCompletedIfFulfilling(
                orderId, actorUserId, actorEmail,
                "Tất cả dòng sản phẩm đã hoàn tất (SUM(Accepted) + SUM(SettledShortfall) >= Approved, 0 blocking discrepancy)"
        );
    }

    private Receiving getReceivingOrThrow(Long receivingId) {
        return receivingRepository.findById(receivingId)
                .orElseThrow(() -> new BaseException(ErrorCode.RECEIVING_NOT_FOUND));
    }

    private void assertStoreAccess(Receiving receiving, Long userStoreId, boolean isStoreStaff) {
        if (isStoreStaff && !Objects.equals(receiving.getStoreId(), userStoreId)) {
            throw new BaseException(ErrorCode.STORE_ACCESS_DENIED);
        }
    }
}
