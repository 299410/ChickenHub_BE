package com.chickenhub.inventory.material.service;

import com.chickenhub.catalog.service.MaterialService;
import com.chickenhub.inventory.material.domain.MaterialBatch;
import com.chickenhub.inventory.material.domain.MaterialInventoryMovement;
import com.chickenhub.inventory.material.domain.MaterialMovementType;
import com.chickenhub.inventory.material.domain.MaterialReservation;
import com.chickenhub.inventory.material.dto.MaterialAdjustmentRequest;
import com.chickenhub.inventory.material.dto.MaterialBatchResponse;
import com.chickenhub.inventory.material.dto.MaterialMovementResponse;
import com.chickenhub.inventory.material.dto.MaterialReceiptRequest;
import com.chickenhub.inventory.material.repository.MaterialBatchRepository;
import com.chickenhub.inventory.material.repository.MaterialInventoryMovementRepository;
import com.chickenhub.inventory.material.repository.MaterialReservationRepository;
import com.chickenhub.inventory.shared.ReservationStatus;
import com.chickenhub.organization.service.KitchenService;
import com.chickenhub.production.service.port.MaterialInventoryPort;
import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.DomainRuleViolationException;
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

    @Transactional(readOnly = true)
    public List<MaterialMovementResponse> getBatchMovements(Long batchId) {
        if (!batchRepository.existsById(batchId)) {
            throw new BaseException(ErrorCode.MATERIAL_BATCH_NOT_FOUND);
        }
        return movementRepository.findByMaterialBatchIdOrderByOccurredAtDesc(batchId).stream()
                .map(MaterialMovementResponse::fromEntity)
                .toList();
    }

    @Transactional
    public MaterialBatchResponse adjustMaterialBatch(Long batchId, MaterialAdjustmentRequest request, Long performedByUserId) {
        MaterialBatch batch = batchRepository.findByIdForUpdate(batchId)
                .orElseThrow(() -> new BaseException(ErrorCode.MATERIAL_BATCH_NOT_FOUND));

        MaterialMovementType type = request.getMovementType();
        if (type == MaterialMovementType.ADJUSTMENT_IN) {
            batch.returnUnused(request.getQuantity());
        } else if (type == MaterialMovementType.ADJUSTMENT_OUT) {
            batch.deductUnreserved(request.getQuantity(), LocalDate.now());
        } else if (type == MaterialMovementType.DISPOSAL) {
            batch.dispose(request.getQuantity());
        } else {
            throw new DomainRuleViolationException("Chỉ hỗ trợ loại điều chỉnh thủ công: ADJUSTMENT_IN, ADJUSTMENT_OUT, DISPOSAL");
        }

        MaterialBatch saved = batchRepository.save(batch);
        movementRepository.save(new MaterialInventoryMovement(
                saved.getId(),
                type,
                request.getQuantity(),
                null,
                performedByUserId,
                request.getReason().trim()
        ));
        log.info("Adjusted MaterialBatch {} type={} qty={} by user {}", saved.getBatchNumber(), type, request.getQuantity(), performedByUserId);
        return MaterialBatchResponse.fromEntity(saved);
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

    @Override
    @Transactional
    public void reconcileMaterialVarianceForPlan(
            Long productionPlanId,
            Long kitchenWarehouseId,
            Map<Long, BigDecimal> actualConsumptionByMaterialId,
            Long performedByUserId) {
        if (actualConsumptionByMaterialId == null || actualConsumptionByMaterialId.isEmpty()) {
            return;
        }

        List<MaterialReservation> consumedReservations = reservationRepository.findByProductionPlanIdAndStatus(
                productionPlanId, ReservationStatus.CONSUMED);

        Map<Long, BigDecimal> issuedByMaterial = new HashMap<>();
        Map<Long, List<Long>> issuedBatchIdsByMaterial = new HashMap<>();
        for (MaterialReservation r : consumedReservations) {
            issuedByMaterial.merge(r.getMaterialId(), r.getReservedQuantity(), BigDecimal::add);
            issuedBatchIdsByMaterial.computeIfAbsent(r.getMaterialId(), k -> new ArrayList<>())
                    .add(r.getMaterialBatchId());
        }

        LocalDate today = LocalDate.now();
        for (Map.Entry<Long, BigDecimal> entry : actualConsumptionByMaterialId.entrySet()) {
            Long materialId = entry.getKey();
            BigDecimal actualQty = MoneyUtils.roundQuantity(entry.getValue());
            BigDecimal issuedQty = MoneyUtils.roundQuantity(issuedByMaterial.getOrDefault(materialId, MoneyUtils.ZERO_QUANTITY));
            BigDecimal variance = MoneyUtils.roundQuantity(actualQty.subtract(issuedQty));

            if (variance.compareTo(BigDecimal.ZERO) == 0) {
                continue;
            }

            if (variance.compareTo(BigDecimal.ZERO) < 0) {
                // Used LESS than issued -> return unused quantity to physical stock
                BigDecimal returnQty = variance.abs();
                List<Long> issuedBatchIds = issuedBatchIdsByMaterial.get(materialId);
                if (issuedBatchIds == null || issuedBatchIds.isEmpty()) {
                    continue;
                }
                Long targetBatchId = issuedBatchIds.get(issuedBatchIds.size() - 1);
                MaterialBatch batch = batchRepository.findByIdForUpdate(targetBatchId)
                        .orElseThrow(() -> new BaseException(ErrorCode.MATERIAL_BATCH_NOT_FOUND));

                batch.returnUnused(returnQty);
                batchRepository.save(batch);

                movementRepository.save(new MaterialInventoryMovement(
                        batch.getId(),
                        MaterialMovementType.RETURN,
                        returnQty,
                        productionPlanId,
                        performedByUserId,
                        String.format("Hoàn trả nguyên liệu thừa sau đối soát hoàn tất kế hoạch #%d (xuất=%s, thực tế=%s)",
                                productionPlanId, issuedQty, actualQty)
                ));
                log.info("Returned unused material {} qty={} to batch {} for Plan {}",
                        materialId, returnQty, batch.getBatchNumber(), productionPlanId);
            } else {
                // Used MORE than issued -> deduct extra variance via FEFO
                BigDecimal remainingExtra = variance;
                List<MaterialBatch> eligibleBatches = batchRepository.findEligibleBatchesForUpdate(
                        kitchenWarehouseId, materialId, today);

                for (MaterialBatch batch : eligibleBatches) {
                    if (remainingExtra.compareTo(BigDecimal.ZERO) <= 0) {
                        break;
                    }
                    BigDecimal available = batch.getAvailableQuantity();
                    if (available.compareTo(BigDecimal.ZERO) <= 0) {
                        continue;
                    }
                    BigDecimal toDeduct = available.min(remainingExtra);
                    batch.deductUnreserved(toDeduct, today);
                    batchRepository.save(batch);

                    movementRepository.save(new MaterialInventoryMovement(
                            batch.getId(),
                            MaterialMovementType.ADJUSTMENT_OUT,
                            toDeduct,
                            productionPlanId,
                            performedByUserId,
                            String.format("Xuất bổ sung chênh lệch tiêu hao thực tế kế hoạch #%d (xuất=%s, thực tế=%s)",
                                    productionPlanId, issuedQty, actualQty)
                    ));
                    remainingExtra = MoneyUtils.roundQuantity(remainingExtra.subtract(toDeduct));
                }

                if (remainingExtra.compareTo(BigDecimal.ZERO) > 0) {
                    throw new BaseException(ErrorCode.MATERIAL_INSUFFICIENT_AVAILABLE,
                            "Không đủ nguyên liệu khả dụng (materialId=" + materialId + ") để bù phần tiêu hao vượt định mức (" + remainingExtra + ")");
                }
                log.info("Deducted extra variance material {} qty={} for Plan {}",
                        materialId, variance, productionPlanId);
            }
        }
    }
}
