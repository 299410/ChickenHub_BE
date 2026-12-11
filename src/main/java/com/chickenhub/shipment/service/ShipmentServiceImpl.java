package com.chickenhub.shipment.service;

import com.chickenhub.ordering.dto.response.AllocatableOrderItemDto;
import com.chickenhub.ordering.service.StoreOrderService;
import com.chickenhub.organization.dto.StoreDto;
import com.chickenhub.organization.service.KitchenService;
import com.chickenhub.organization.service.StoreService;
import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.exception.ErrorCode;
import com.chickenhub.shared.pagination.PageRequestDto;
import com.chickenhub.shared.pagination.PageResponse;
import com.chickenhub.shared.util.MoneyUtils;
import com.chickenhub.shipment.domain.DeliveryProviderType;
import com.chickenhub.shipment.domain.Shipment;
import com.chickenhub.shipment.domain.ShipmentItem;
import com.chickenhub.shipment.domain.ShipmentStatus;
import com.chickenhub.shipment.dto.request.CancelShipmentRequest;
import com.chickenhub.shipment.dto.request.CreateShipmentRequest;
import com.chickenhub.shipment.dto.response.ShipmentResponse;
import com.chickenhub.shipment.repository.ShipmentItemRepository;
import com.chickenhub.shipment.repository.ShipmentRepository;
import com.chickenhub.shipment.service.port.DeliveryProviderClient;
import com.chickenhub.shipment.service.port.ShipmentFinishedGoodsPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class ShipmentServiceImpl implements ShipmentService {

    private static final DateTimeFormatter SHP_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final ShipmentRepository shipmentRepository;
    private final ShipmentItemRepository shipmentItemRepository;
    private final KitchenService kitchenService;
    private final StoreService storeService;
    private final StoreOrderService storeOrderService;
    private final ShipmentFinishedGoodsPort finishedGoodsPort;
    private final DeliveryProviderClient deliveryProviderClient;

    @Override
    @Transactional
    public ShipmentResponse createShipment(CreateShipmentRequest request, Long actorUserId, String actorEmail) {
        if (!kitchenService.existsWarehouseById(request.getSourceKitchenWarehouseId())) {
            throw new BaseException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy Kho bếp: " + request.getSourceKitchenWarehouseId());
        }

        StoreDto.Response store = storeService.getStoreById(request.getDestinationStoreId());
        if (store.getWarehouseId() == null) {
            throw new DomainRuleViolationException("Cửa hàng đích chưa được cấu hình Kho cửa hàng (StoreWarehouse)");
        }

        String shipmentNumber = generateShipmentNumber(request.getPlannedDeliveryDate());
        Shipment shipment = new Shipment(
                shipmentNumber,
                request.getSourceKitchenWarehouseId(),
                store.getId(),
                store.getWarehouseId(),
                request.getPlannedDeliveryDate(),
                request.getDeliveryProvider(),
                actorUserId,
                request.getNote()
        );

        Map<Long, BigDecimal> pendingQtyByOrderItem = new HashMap<>();
        List<ShipmentFinishedGoodsPort.ShipmentBatchReservationLine> reservationLines = new ArrayList<>();

        for (CreateShipmentRequest.ShipmentItemRequest itemReq : request.getItems()) {
            AllocatableOrderItemDto orderItem = storeOrderService.getAllocatableOrderItem(itemReq.getStoreOrderItemId());

            // BR-SHP-02: All items in a Shipment MUST belong to the exact same destination Franchise Store
            if (!Objects.equals(orderItem.getStoreId(), store.getId())) {
                throw new BaseException(ErrorCode.SHIPMENT_STORE_MISMATCH,
                        String.format("Dòng đơn hàng ID=%d thuộc Store #%d, không khớp cửa hàng đích Store #%d",
                                orderItem.getStoreOrderItemId(), orderItem.getStoreId(), store.getId()));
            }

            // BR-SHP-01 / BR-SHP-05: Partial shipment allowed, but cumulative shipped qty cannot exceed approved_quantity
            BigDecimal alreadyShipped = shipmentItemRepository.sumActiveShippedQuantityByOrderItemId(
                    orderItem.getStoreOrderItemId(), ShipmentStatus.CANCELLED);
            BigDecimal currentBatchAdd = pendingQtyByOrderItem.getOrDefault(orderItem.getStoreOrderItemId(), MoneyUtils.ZERO_QUANTITY);
            BigDecimal projectedShipped = MoneyUtils.roundQuantity(alreadyShipped.add(currentBatchAdd).add(itemReq.getShippedQuantity()));
            if (projectedShipped.compareTo(orderItem.getApprovedQuantity()) > 0) {
                throw new DomainRuleViolationException(
                        String.format("Tổng số lượng giao (%s) cho dòng đơn hàng ID=%d vượt quá approved_quantity (%s)",
                                projectedShipped, orderItem.getStoreOrderItemId(), orderItem.getApprovedQuantity()));
            }
            pendingQtyByOrderItem.put(orderItem.getStoreOrderItemId(),
                    MoneyUtils.roundQuantity(currentBatchAdd.add(itemReq.getShippedQuantity())));

            shipment.addItem(
                    orderItem.getOrderId(),
                    orderItem.getStoreOrderItemId(),
                    orderItem.getProductId(),
                    itemReq.getFinishedGoodsBatchId(),
                    itemReq.getShippedQuantity()
            );

            reservationLines.add(new ShipmentFinishedGoodsPort.ShipmentBatchReservationLine(
                    orderItem.getStoreOrderItemId(),
                    orderItem.getProductId(),
                    itemReq.getFinishedGoodsBatchId(),
                    itemReq.getShippedQuantity(),
                    itemReq.isFefoOverridden(),
                    itemReq.getOverrideReason()
            ));
        }

        Shipment saved = shipmentRepository.save(shipment);

        // Reserve FG batches atomically with FEFO/MRSL checks (ADR-003)
        finishedGoodsPort.reserveBatchesForShipment(
                saved.getId(),
                saved.getSourceKitchenWarehouseId(),
                saved.getPlannedDeliveryDate(),
                reservationLines,
                actorUserId,
                actorEmail
        );

        log.info("Created Shipment {} for Store #{} with {} item(s)",
                saved.getShipmentNumber(), saved.getDestinationStoreId(), saved.getItems().size());
        return ShipmentResponse.fromEntity(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ShipmentResponse> getShipments(
            Long destinationStoreId, ShipmentStatus status, LocalDate plannedDeliveryDate, PageRequestDto pageRequest) {
        Pageable pageable = PageRequest.of(
                pageRequest.getPage(), pageRequest.getSize(), Sort.by(Sort.Direction.DESC, "createdAt"));

        Specification<Shipment> spec = (root, query, cb) -> {
            var predicates = new ArrayList<jakarta.persistence.criteria.Predicate>();
            if (destinationStoreId != null) {
                predicates.add(cb.equal(root.get("destinationStoreId"), destinationStoreId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (plannedDeliveryDate != null) {
                predicates.add(cb.equal(root.get("plannedDeliveryDate"), plannedDeliveryDate));
            }
            return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };

        Page<Shipment> page = shipmentRepository.findAll(spec, pageable);
        return PageResponse.of(page.map(ShipmentResponse::fromEntity));
    }

    @Override
    @Transactional(readOnly = true)
    public ShipmentResponse getShipmentById(Long shipmentId, Long userStoreId, boolean isStoreStaff) {
        Shipment shipment = getShipmentOrThrow(shipmentId);
        if (isStoreStaff && !Objects.equals(shipment.getDestinationStoreId(), userStoreId)) {
            throw new BaseException(ErrorCode.STORE_ACCESS_DENIED);
        }
        return ShipmentResponse.fromEntity(shipment);
    }

    @Override
    @Transactional
    public ShipmentResponse startPacking(Long shipmentId) {
        Shipment shipment = getShipmentOrThrow(shipmentId);
        shipment.startPacking();
        return ShipmentResponse.fromEntity(shipmentRepository.save(shipment));
    }

    @Override
    @Transactional
    public ShipmentResponse readyToDispatch(Long shipmentId) {
        Shipment shipment = getShipmentOrThrow(shipmentId);
        shipment.markReadyToDispatch();
        return ShipmentResponse.fromEntity(shipmentRepository.save(shipment));
    }

    @Override
    @Transactional
    public ShipmentResponse dispatch(Long shipmentId, Long performedByUserId, String performedByEmail) {
        Shipment shipment = getShipmentOrThrow(shipmentId);

        // Validate state READY_TO_DISPATCH -> IN_TRANSIT
        shipment.dispatch();

        // Atomic FG physical stock deduction + MRSL re-validation + SHIPMENT_OUTBOUND movement (BR-SHP-05, FR-SHP-005..006)
        finishedGoodsPort.dispatchReservedForShipment(
                shipment.getId(), shipment.getPlannedDeliveryDate(), performedByUserId);

        // External delivery booking if provider is AHAMOVE
        if (shipment.getDeliveryProvider() == DeliveryProviderType.AHAMOVE) {
            StoreDto.Response store = storeService.getStoreById(shipment.getDestinationStoreId());
            DeliveryProviderClient.DeliveryOrderResult result = deliveryProviderClient.createDelivery(
                    new DeliveryProviderClient.DeliveryOrderRequest(
                            shipment.getId(),
                            shipment.getShipmentNumber(),
                            store.getId(),
                            store.getName(),
                            store.getAddress()
                    )
            );
            shipment.updateProviderTracking(result.providerDeliveryId(), result.providerStatus(), result.trackingUrl());
        } else {
            shipment.updateProviderTracking("INT-" + shipment.getShipmentNumber(), "IN_TRANSIT", null);
        }

        Shipment saved = shipmentRepository.save(shipment);

        // Transition all associated APPROVED StoreOrders -> FULFILLING
        Set<Long> orderIds = new LinkedHashSet<>();
        for (ShipmentItem item : saved.getItems()) {
            orderIds.add(item.getStoreOrderId());
        }
        for (Long orderId : orderIds) {
            storeOrderService.markOrderFulfillingIfApproved(orderId, performedByUserId, performedByEmail);
        }

        log.info("Dispatched Shipment {} (provider={}, trackingId={}) by {}",
                saved.getShipmentNumber(), saved.getDeliveryProvider(), saved.getProviderDeliveryId(), performedByEmail);
        return ShipmentResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public ShipmentResponse markDelivered(Long shipmentId) {
        Shipment shipment = getShipmentOrThrow(shipmentId);
        // BR-SHP-07: DELIVERED only marks transport arrival; never increases Store Inventory or Billing
        shipment.markDelivered();
        shipment.updateProviderTracking(null, "DELIVERED", null);
        return ShipmentResponse.fromEntity(shipmentRepository.save(shipment));
    }

    @Override
    @Transactional
    public ShipmentResponse cancel(Long shipmentId, CancelShipmentRequest request) {
        Shipment shipment = getShipmentOrThrow(shipmentId);
        shipment.cancel(request.getReason());
        finishedGoodsPort.releaseReservedForShipment(shipment.getId());
        log.info("Cancelled Shipment {}. Reason: {}", shipment.getShipmentNumber(), shipment.getCancellationReason());
        return ShipmentResponse.fromEntity(shipmentRepository.save(shipment));
    }

    @Override
    @Transactional
    public ShipmentResponse handleProviderStatusUpdate(String providerDeliveryId, String providerStatus) {
        Shipment shipment = shipmentRepository.findByProviderDeliveryId(providerDeliveryId)
                .orElseThrow(() -> new BaseException(ErrorCode.SHIPMENT_NOT_FOUND,
                        "Không tìm thấy chuyến hàng theo mã vận đơn: " + providerDeliveryId));

        String normalized = providerStatus != null ? providerStatus.trim().toUpperCase() : "";
        shipment.updateProviderTracking(null, normalized, null);

        // BR-SHP-07: Provider DELIVERED/COMPLETED only transitions Shipment -> DELIVERED (NOT Store Accepted!)
        if (("DELIVERED".equals(normalized) || "COMPLETED".equals(normalized))
                && shipment.getStatus() == ShipmentStatus.IN_TRANSIT) {
            shipment.markDelivered();
            log.info("Webhook marked Shipment {} as DELIVERED (providerDeliveryId={})",
                    shipment.getShipmentNumber(), providerDeliveryId);
        }

        return ShipmentResponse.fromEntity(shipmentRepository.save(shipment));
    }

    private Shipment getShipmentOrThrow(Long shipmentId) {
        return shipmentRepository.findById(shipmentId)
                .orElseThrow(() -> new BaseException(ErrorCode.SHIPMENT_NOT_FOUND));
    }

    private String generateShipmentNumber(LocalDate deliveryDate) {
        String datePart = deliveryDate.format(SHP_DATE_FMT);
        String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return "SHP-" + datePart + "-" + suffix;
    }
}
