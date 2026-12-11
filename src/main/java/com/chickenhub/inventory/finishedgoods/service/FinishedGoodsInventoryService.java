package com.chickenhub.inventory.finishedgoods.service;

import com.chickenhub.catalog.dto.ProductDto;
import com.chickenhub.catalog.service.ProductService;
import com.chickenhub.inventory.finishedgoods.domain.FinishedGoodsBatch;
import com.chickenhub.inventory.finishedgoods.domain.FinishedGoodsInventoryMovement;
import com.chickenhub.inventory.finishedgoods.domain.FinishedGoodsMovementType;
import com.chickenhub.inventory.finishedgoods.domain.FinishedGoodsReservation;
import com.chickenhub.inventory.finishedgoods.dto.*;
import com.chickenhub.inventory.finishedgoods.repository.FinishedGoodsBatchRepository;
import com.chickenhub.inventory.finishedgoods.repository.FinishedGoodsInventoryMovementRepository;
import com.chickenhub.inventory.finishedgoods.repository.FinishedGoodsReservationRepository;
import com.chickenhub.inventory.shared.ReservationStatus;
import com.chickenhub.ordering.dto.response.AllocatableOrderItemDto;
import com.chickenhub.ordering.service.StoreOrderService;
import com.chickenhub.production.service.port.FinishedGoodsInventoryPort;
import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.exception.ErrorCode;
import com.chickenhub.shared.util.MoneyUtils;
import com.chickenhub.shipment.service.port.ShipmentFinishedGoodsPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class FinishedGoodsInventoryService implements FinishedGoodsInventoryPort, ShipmentFinishedGoodsPort {

    private static final DateTimeFormatter BATCH_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final FinishedGoodsBatchRepository batchRepository;
    private final FinishedGoodsReservationRepository reservationRepository;
    private final FinishedGoodsInventoryMovementRepository movementRepository;
    private final ProductService productService;
    private final StoreOrderService storeOrderService;

    @Override
    @Transactional
    public CreatedFinishedGoodsBatch recordProductionOutput(
            Long productionPlanId,
            Long kitchenWarehouseId,
            Long productId,
            BigDecimal actualQuantity,
            LocalDate productionDate,
            int shelfLifeDays,
            Long performedByUserId) {

        LocalDate effectiveProdDate = productionDate != null ? productionDate : LocalDate.now();
        LocalDate expiryDate = effectiveProdDate.plusDays(shelfLifeDays);
        String batchNumber = String.format("FG-%s-P%d-%s",
                effectiveProdDate.format(BATCH_DATE_FMT),
                productionPlanId,
                UUID.randomUUID().toString().substring(0, 4).toUpperCase());

        FinishedGoodsBatch batch = new FinishedGoodsBatch(
                kitchenWarehouseId,
                productionPlanId,
                productId,
                batchNumber,
                effectiveProdDate,
                expiryDate,
                actualQuantity
        );
        FinishedGoodsBatch saved = batchRepository.save(batch);

        movementRepository.save(new FinishedGoodsInventoryMovement(
                saved.getId(),
                FinishedGoodsMovementType.PRODUCTION_OUTPUT,
                saved.getProducedQuantity(),
                null,
                performedByUserId,
                "Nhập thành phẩm từ kế hoạch sản xuất #" + productionPlanId
        ));

        log.info("Created FinishedGoodsBatch {} (productId={}, qty={}, expiry={})",
                saved.getBatchNumber(), saved.getProductId(), saved.getProducedQuantity(), saved.getExpiryDate());

        return new CreatedFinishedGoodsBatch(
                saved.getId(),
                saved.getBatchNumber(),
                saved.getProductionDate(),
                saved.getExpiryDate(),
                saved.getProducedQuantity()
        );
    }

    @Transactional(readOnly = true)
    public List<FinishedGoodsBatchResponse> listBatches(Long kitchenWarehouseId, Long productId) {
        return batchRepository.searchBatches(kitchenWarehouseId, productId).stream()
                .map(FinishedGoodsBatchResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public FinishedGoodsBatchResponse getBatchById(Long batchId) {
        FinishedGoodsBatch batch = batchRepository.findById(batchId)
                .orElseThrow(() -> new BaseException(ErrorCode.FG_BATCH_NOT_FOUND));
        return FinishedGoodsBatchResponse.fromEntity(batch);
    }

    @Transactional(readOnly = true)
    public List<FinishedGoodsMovementResponse> listBatchMovements(Long batchId) {
        if (!batchRepository.existsById(batchId)) {
            throw new BaseException(ErrorCode.FG_BATCH_NOT_FOUND);
        }
        return movementRepository.findByFinishedGoodsBatchIdOrderByOccurredAtDesc(batchId).stream()
                .map(FinishedGoodsMovementResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal getAvailableUnreservedQuantity(Long kitchenWarehouseId, Long productId, LocalDate referenceDate) {
        LocalDate ref = referenceDate != null ? referenceDate : LocalDate.now();
        BigDecimal available = batchRepository.sumAvailableUnreservedQuantity(kitchenWarehouseId, productId, ref);
        return available != null ? available : BigDecimal.ZERO;
    }

    /**
     * FEFO + MRSL automatic finished goods reservation for a StoreOrderItem (FR-FGI-002..004, OBR-05).
     */
    @Transactional
    public List<FinishedGoodsReservationResponse> reserveFinishedGoodsFefo(
            Long storeOrderItemId, ReserveFinishedGoodsRequest request) {
        AllocatableOrderItemDto orderItem = storeOrderService.getAllocatableOrderItem(storeOrderItemId);
        ProductDto.Response product = productService.getProductById(orderItem.getProductId());

        LocalDate deliveryDate = request.getPlannedDeliveryDate() != null
                ? request.getPlannedDeliveryDate()
                : orderItem.getRequestedDeliveryDate();
        int mrslDays = product.getMinimumRemainingShelfLifeDays();
        LocalDate minExpiryDate = deliveryDate.plusDays(mrslDays);

        BigDecimal remaining = MoneyUtils.roundQuantity(request.getQuantity());
        List<FinishedGoodsBatch> eligibleBatches = batchRepository.findEligibleBatchesForUpdate(
                request.getKitchenWarehouseId(), orderItem.getProductId(), LocalDate.now(), minExpiryDate);

        List<FinishedGoodsReservationResponse> created = new ArrayList<>();
        for (FinishedGoodsBatch batch : eligibleBatches) {
            if (remaining.compareTo(BigDecimal.ZERO) <= 0) {
                break;
            }
            BigDecimal available = batch.getAvailableQuantity();
            if (available.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            BigDecimal toReserve = available.min(remaining);
            batch.reserve(toReserve, deliveryDate, mrslDays);
            batchRepository.save(batch);

            FinishedGoodsReservation reservation = reservationRepository.save(
                    new FinishedGoodsReservation(storeOrderItemId, batch.getId(), orderItem.getProductId(), toReserve, null)
            );
            created.add(FinishedGoodsReservationResponse.fromEntity(reservation));
            remaining = MoneyUtils.roundQuantity(remaining.subtract(toReserve));
        }

        if (remaining.compareTo(BigDecimal.ZERO) > 0) {
            throw new BaseException(ErrorCode.FG_INSUFFICIENT_AVAILABLE,
                    "Thành phẩm " + product.getProductCode() + " (đạt MRSL " + mrslDays + " ngày) còn thiếu " + remaining);
        }

        log.info("Reserved {} FG batch(es) via FEFO+MRSL for StoreOrderItem {}", created.size(), storeOrderItemId);
        return created;
    }

    /**
     * Controlled FEFO override by COORDINATOR / MANAGER with mandatory audit reason (OBR-06, FR-FGI-005..006).
     * Hard-blocks expired or MRSL-ineligible batches.
     */
    @Transactional
    public FinishedGoodsReservationResponse overrideFefoAndReserve(
            OverrideFefoRequest request, Long actorUserId, String actorEmail) {
        if (request.getReason() == null || request.getReason().trim().isEmpty()) {
            throw new BaseException(ErrorCode.FEFO_OVERRIDE_REQUIRES_REASON);
        }

        AllocatableOrderItemDto orderItem = storeOrderService.getAllocatableOrderItem(request.getStoreOrderItemId());
        ProductDto.Response product = productService.getProductById(orderItem.getProductId());

        FinishedGoodsBatch batch = batchRepository.findByIdForUpdate(request.getFinishedGoodsBatchId())
                .orElseThrow(() -> new BaseException(ErrorCode.FG_BATCH_NOT_FOUND));

        if (!Objects.equals(batch.getProductId(), orderItem.getProductId())) {
            throw new DomainRuleViolationException("Lô thành phẩm không khớp sản phẩm của dòng đơn hàng");
        }

        LocalDate deliveryDate = request.getPlannedDeliveryDate() != null
                ? request.getPlannedDeliveryDate()
                : orderItem.getRequestedDeliveryDate();

        // Enforces non-expired & MRSL hard-block even during FEFO override (FR-FGI-006)
        batch.reserve(request.getQuantity(), deliveryDate, product.getMinimumRemainingShelfLifeDays());
        batchRepository.save(batch);

        FinishedGoodsReservation reservation = new FinishedGoodsReservation(
                orderItem.getStoreOrderItemId(), batch.getId(), orderItem.getProductId(), request.getQuantity(), null);
        reservation.markFefoOverride(actorUserId, actorEmail, request.getReason());
        FinishedGoodsReservation saved = reservationRepository.save(reservation);

        log.info("FEFO Override reservation id={} batch={} orderItem={} by={} reason={}",
                saved.getId(), batch.getBatchNumber(), orderItem.getStoreOrderItemId(), actorEmail, saved.getOverrideReason());
        return FinishedGoodsReservationResponse.fromEntity(saved);
    }

    @Transactional
    public void releaseReservationsForOrderItem(Long storeOrderItemId) {
        List<FinishedGoodsReservation> active = reservationRepository.findByStoreOrderItemIdAndStatus(
                storeOrderItemId, ReservationStatus.ACTIVE);
        for (FinishedGoodsReservation r : active) {
            if (r.getShipmentId() != null) {
                continue; // Shipment-owned reservations must be released by cancelling the Shipment
            }
            FinishedGoodsBatch batch = batchRepository.findByIdForUpdate(r.getFinishedGoodsBatchId())
                    .orElseThrow(() -> new BaseException(ErrorCode.FG_BATCH_NOT_FOUND));
            batch.releaseReserved(r.getReservedQuantity());
            batchRepository.save(batch);
            r.release();
            reservationRepository.save(r);
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // ShipmentFinishedGoodsPort Implementation (Phase 5 Shipment Integration)
    // ═══════════════════════════════════════════════════════════════════════════

    @Override
    @Transactional
    public void reserveBatchesForShipment(
            Long shipmentId,
            Long kitchenWarehouseId,
            LocalDate plannedDeliveryDate,
            List<ShipmentBatchReservationLine> lines,
            Long actorUserId,
            String actorEmail) {

        for (ShipmentBatchReservationLine line : lines) {
            ProductDto.Response product = productService.getProductById(line.productId());
            FinishedGoodsBatch batch = batchRepository.findByIdForUpdate(line.finishedGoodsBatchId())
                    .orElseThrow(() -> new BaseException(ErrorCode.FG_BATCH_NOT_FOUND));

            if (!Objects.equals(batch.getKitchenWarehouseId(), kitchenWarehouseId)) {
                throw new DomainRuleViolationException("Lô thành phẩm " + batch.getBatchNumber() + " không thuộc Kho bếp nguồn của chuyến hàng");
            }
            if (!Objects.equals(batch.getProductId(), line.productId())) {
                throw new DomainRuleViolationException("Lô thành phẩm " + batch.getBatchNumber() + " không khớp sản phẩm của dòng đơn hàng");
            }

            batch.reserve(line.quantity(), plannedDeliveryDate, product.getMinimumRemainingShelfLifeDays());
            batchRepository.save(batch);

            FinishedGoodsReservation reservation = new FinishedGoodsReservation(
                    line.storeOrderItemId(), batch.getId(), line.productId(), line.quantity(), shipmentId);
            if (line.fefoOverridden()) {
                if (line.overrideReason() == null || line.overrideReason().trim().isEmpty()) {
                    throw new BaseException(ErrorCode.FEFO_OVERRIDE_REQUIRES_REASON);
                }
                reservation.markFefoOverride(actorUserId, actorEmail, line.overrideReason());
            }
            reservationRepository.save(reservation);
        }
    }

    @Override
    @Transactional
    public void dispatchReservedForShipment(Long shipmentId, LocalDate plannedDeliveryDate, Long performedByUserId) {
        List<FinishedGoodsReservation> activeReservations = reservationRepository.findByShipmentIdAndStatus(
                shipmentId, ReservationStatus.ACTIVE);
        if (activeReservations.isEmpty()) {
            throw new BaseException(ErrorCode.SHIPMENT_INVALID_STATE,
                    "Không tìm thấy đặt chỗ thành phẩm ACTIVE nào cho chuyến hàng #" + shipmentId);
        }

        for (FinishedGoodsReservation r : activeReservations) {
            ProductDto.Response product = productService.getProductById(r.getProductId());
            FinishedGoodsBatch batch = batchRepository.findByIdForUpdate(r.getFinishedGoodsBatchId())
                    .orElseThrow(() -> new BaseException(ErrorCode.FG_BATCH_NOT_FOUND));

            // Re-validate expiry & MRSL at dispatch time and deduct on_hand_quantity (BR-FGI-07, FR-SHP-005..006)
            batch.dispatchReserved(r.getReservedQuantity(), plannedDeliveryDate, product.getMinimumRemainingShelfLifeDays());
            batchRepository.save(batch);

            r.consume();
            reservationRepository.save(r);

            movementRepository.save(new FinishedGoodsInventoryMovement(
                    batch.getId(),
                    FinishedGoodsMovementType.SHIPMENT_OUTBOUND,
                    r.getReservedQuantity(),
                    shipmentId,
                    performedByUserId,
                    "Xuất kho thành phẩm cho chuyến giao hàng #" + shipmentId
            ));
        }

        log.info("Dispatched {} FG batch reservations for Shipment {}", activeReservations.size(), shipmentId);
    }

    @Override
    @Transactional
    public void releaseReservedForShipment(Long shipmentId) {
        List<FinishedGoodsReservation> activeReservations = reservationRepository.findByShipmentIdAndStatus(
                shipmentId, ReservationStatus.ACTIVE);
        for (FinishedGoodsReservation r : activeReservations) {
            FinishedGoodsBatch batch = batchRepository.findByIdForUpdate(r.getFinishedGoodsBatchId())
                    .orElseThrow(() -> new BaseException(ErrorCode.FG_BATCH_NOT_FOUND));
            batch.releaseReserved(r.getReservedQuantity());
            batchRepository.save(batch);

            r.release();
            reservationRepository.save(r);
        }
        log.info("Released {} FG batch reservations for cancelled Shipment {}", activeReservations.size(), shipmentId);
    }
}
