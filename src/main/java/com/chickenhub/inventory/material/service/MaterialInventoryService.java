package com.chickenhub.inventory.material.service;

import com.chickenhub.catalog.service.MaterialService;
import com.chickenhub.inventory.material.domain.MaterialBatch;
import com.chickenhub.inventory.material.domain.MaterialInventoryMovement;
import com.chickenhub.inventory.material.domain.MaterialMovementType;
import com.chickenhub.inventory.material.domain.MaterialReservation;
import com.chickenhub.inventory.material.dto.MaterialBatchResponse;
import com.chickenhub.inventory.material.dto.MaterialReceiptRequest;
import com.chickenhub.inventory.material.repository.MaterialBatchRepository;
import com.chickenhub.inventory.material.repository.MaterialInventoryMovementRepository;
import com.chickenhub.inventory.material.repository.MaterialReservationRepository;
import com.chickenhub.inventory.shared.ReservationStatus;
import com.chickenhub.organization.service.KitchenService;
import com.chickenhub.production.service.port.MaterialInventoryPort;
import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.ErrorCode;
import com.chickenhub.shared.util.MoneyUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class MaterialInventoryService implements MaterialInventoryPort {

    private final MaterialBatchRepository batchRepository;
    private final MaterialReservationRepository reservationRepository;
    private final MaterialInventoryMovementRepository movementRepository;
    private final KitchenService kitchenService;
    private final MaterialService materialService;

    @Transactional
    public MaterialBatchResponse receiveMaterialBatch(MaterialReceiptRequest request, Long performedByUserId) {
        if (!kitchenService.existsWarehouseById(request.getKitchenWarehouseId())) {
            throw new BaseException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy Kho bếp: " + request.getKitchenWarehouseId());
        }
        // Validate material exists via MaterialService
        materialService.getMaterialById(request.getMaterialId());

        String normalizedBatchNumber = request.getBatchNumber().trim().toUpperCase();
        if (batchRepository.existsByKitchenWarehouseIdAndMaterialIdAndBatchNumber(
                request.getKitchenWarehouseId(), request.getMaterialId(), normalizedBatchNumber)) {
            throw new BaseException(ErrorCode.RESOURCE_ALREADY_EXISTS,
                    "Lô nguyên liệu " + normalizedBatchNumber + " đã tồn tại trong kho");
        }

        MaterialBatch batch = new MaterialBatch(
                request.getKitchenWarehouseId(),
                request.getMaterialId(),
                normalizedBatchNumber,
                request.getReceivedDate(),
                request.getExpiryDate(),
                request.getReceivedQuantity()
        );
        MaterialBatch saved = batchRepository.save(batch);

        movementRepository.save(new MaterialInventoryMovement(
                saved.getId(),
                MaterialMovementType.RECEIPT,
                saved.getReceivedQuantity(),
                null,
                performedByUserId,
                request.getNote() != null ? request.getNote() : "Nhập kho lô nguyên liệu " + saved.getBatchNumber()
        ));

        log.info("Received MaterialBatch {} (materialId={}, qty={}, expiry={})",
                saved.getBatchNumber(), saved.getMaterialId(), saved.getReceivedQuantity(), saved.getExpiryDate());
        return MaterialBatchResponse.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public List<MaterialBatchResponse> listBatches(Long kitchenWarehouseId, Long materialId) {
        return batchRepository.searchBatches(kitchenWarehouseId, materialId).stream()
                .map(MaterialBatchResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional
    public List<ReservedAllocationSummary> reserveMaterialsForPlan(
            Long productionPlanId,
            Long kitchenWarehouseId,
            LocalDate plannedDate,
            List<MaterialDemandLine> requirements) {

        // Idempotency guard: if active reservations already exist for this plan, release and re-reserve cleanly
        List<MaterialReservation> existing = reservationRepository.findByProductionPlanIdAndStatus(
                productionPlanId, ReservationStatus.ACTIVE);
        if (!existing.isEmpty()) {
            releaseReservedMaterialsForPlan(productionPlanId);
        }

        LocalDate referenceDate = plannedDate != null ? plannedDate : LocalDate.now();
        List<ReservedAllocationSummary> summaries = new ArrayList<>();

        for (MaterialDemandLine req : requirements) {
            BigDecimal remaining = MoneyUtils.roundQuantity(req.requiredQuantity());
            List<MaterialBatch> eligibleBatches = batchRepository.findEligibleBatchesForUpdate(
                    kitchenWarehouseId, req.materialId(), referenceDate);

            for (MaterialBatch batch : eligibleBatches) {
                if (remaining.compareTo(BigDecimal.ZERO) <= 0) {
                    break;
                }
                BigDecimal available = batch.getAvailableQuantity();
                if (available.compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }
                BigDecimal toReserve = available.min(remaining);
                batch.reserve(toReserve, referenceDate);
                batchRepository.save(batch);

                MaterialReservation reservation = reservationRepository.save(
                        new MaterialReservation(productionPlanId, batch.getId(), req.materialId(), toReserve)
                );

                summaries.add(new ReservedAllocationSummary(
                        reservation.getId(), batch.getId(), req.materialId(), toReserve));
                remaining = MoneyUtils.roundQuantity(remaining.subtract(toReserve));
            }

            if (remaining.compareTo(BigDecimal.ZERO) > 0) {
                throw new BaseException(ErrorCode.MATERIAL_INSUFFICIENT_AVAILABLE,
                        "Nguyên liệu ID=" + req.materialId() + " còn thiếu " + remaining + " để phong tỏa cho kế hoạch sản xuất");
            }
        }

        log.info("Reserved {} batch allocations for ProductionPlan {}", summaries.size(), productionPlanId);
        return summaries;
    }

    @Override
    @Transactional
    public void consumeReservedMaterialsForPlan(Long productionPlanId, Long performedByUserId) {
        List<MaterialReservation> activeReservations = reservationRepository.findByProductionPlanIdAndStatus(
                productionPlanId, ReservationStatus.ACTIVE);
        if (activeReservations.isEmpty()) {
            throw new BaseException(ErrorCode.PRODUCTION_MATERIAL_NOT_READY,
                    "Không tìm thấy bản ghi phong tỏa nguyên liệu ACTIVE cho kế hoạch " + productionPlanId);
        }

        for (MaterialReservation reservation : activeReservations) {
            MaterialBatch batch = batchRepository.findByIdForUpdate(reservation.getMaterialBatchId())
                    .orElseThrow(() -> new BaseException(ErrorCode.MATERIAL_BATCH_NOT_FOUND));

            batch.consumeReserved(reservation.getReservedQuantity());
            batchRepository.save(batch);

            reservation.consume();
            reservationRepository.save(reservation);

            movementRepository.save(new MaterialInventoryMovement(
                    batch.getId(),
                    MaterialMovementType.PRODUCTION_ISSUE,
                    reservation.getReservedQuantity(),
                    productionPlanId,
                    performedByUserId,
                    "Xuất nguyên liệu sản xuất cho kế hoạch #" + productionPlanId
            ));
        }

        log.info("Consumed {} material reservations for ProductionPlan {}", activeReservations.size(), productionPlanId);
    }

    @Override
    @Transactional
    public void releaseReservedMaterialsForPlan(Long productionPlanId) {
        List<MaterialReservation> activeReservations = reservationRepository.findByProductionPlanIdAndStatus(
                productionPlanId, ReservationStatus.ACTIVE);
        if (activeReservations.isEmpty()) {
            return;
        }

        for (MaterialReservation reservation : activeReservations) {
            MaterialBatch batch = batchRepository.findByIdForUpdate(reservation.getMaterialBatchId())
                    .orElseThrow(() -> new BaseException(ErrorCode.MATERIAL_BATCH_NOT_FOUND));

            batch.releaseReserved(reservation.getReservedQuantity());
            batchRepository.save(batch);

            reservation.release();
            reservationRepository.save(reservation);
        }

        log.info("Released {} material reservations for cancelled ProductionPlan {}", activeReservations.size(), productionPlanId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasCompleteActiveReservations(Long productionPlanId, List<MaterialDemandLine> requirements) {
        List<MaterialReservation> activeReservations = reservationRepository.findByProductionPlanIdAndStatus(
                productionPlanId, ReservationStatus.ACTIVE);
        Map<Long, BigDecimal> reservedByMaterial = new HashMap<>();
        for (MaterialReservation r : activeReservations) {
            reservedByMaterial.merge(r.getMaterialId(), r.getReservedQuantity(), BigDecimal::add);
        }
        for (MaterialDemandLine req : requirements) {
            BigDecimal reserved = reservedByMaterial.getOrDefault(req.materialId(), MoneyUtils.ZERO_QUANTITY);
            if (reserved.compareTo(MoneyUtils.roundQuantity(req.requiredQuantity())) < 0) {
                return false;
            }
        }
        return !requirements.isEmpty();
    }
}
