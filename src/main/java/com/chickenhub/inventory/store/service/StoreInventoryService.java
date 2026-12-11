package com.chickenhub.inventory.store.service;

import com.chickenhub.inventory.store.domain.StoreInventoryBatch;
import com.chickenhub.inventory.store.domain.StoreInventoryMovement;
import com.chickenhub.inventory.store.domain.StoreMovementType;
import com.chickenhub.inventory.store.dto.StoreInventoryDto;
import com.chickenhub.inventory.store.repository.StoreInventoryBatchRepository;
import com.chickenhub.inventory.store.repository.StoreInventoryMovementRepository;
import com.chickenhub.receiving.service.port.ReceivingStoreInventoryPort;
import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class StoreInventoryService implements ReceivingStoreInventoryPort {

    private final StoreInventoryBatchRepository batchRepository;
    private final StoreInventoryMovementRepository movementRepository;

    @Override
    @Transactional
    public void recordStoreReceipt(
            Long storeId,
            Long storeWarehouseId,
            Long sourceFinishedGoodsBatchId,
            Long productId,
            String batchNumber,
            LocalDate expiryDate,
            BigDecimal acceptedQuantity,
            Long receivingItemId,
            Long performedByUserId) {

        StoreInventoryBatch batch = batchRepository
                .findByStoreWarehouseIdAndSourceFinishedGoodsBatchId(storeWarehouseId, sourceFinishedGoodsBatchId)
                .orElseGet(() -> new StoreInventoryBatch(
                        storeId, storeWarehouseId, sourceFinishedGoodsBatchId, productId, batchNumber, expiryDate));

        batch.recordReceipt(acceptedQuantity);
        StoreInventoryBatch saved = batchRepository.save(batch);

        movementRepository.save(new StoreInventoryMovement(
                saved.getId(),
                StoreMovementType.STORE_RECEIPT,
                acceptedQuantity,
                receivingItemId,
                null,
                performedByUserId,
                "Nhập kho cửa hàng từ ReceivingItem #" + receivingItemId
        ));
        log.info("Recorded STORE_RECEIPT storeId={} fgBatch={} qty={}", storeId, sourceFinishedGoodsBatchId, acceptedQuantity);
    }

    @Override
    @Transactional
    public void recordAcceptExtra(
            Long storeId,
            Long storeWarehouseId,
            Long sourceFinishedGoodsBatchId,
            Long productId,
            String batchNumber,
            LocalDate expiryDate,
            BigDecimal extraQuantity,
            Long receivingItemId,
            Long discrepancyId,
            Long performedByUserId,
            String note) {

        StoreInventoryBatch batch = batchRepository
                .findByStoreWarehouseIdAndSourceFinishedGoodsBatchId(storeWarehouseId, sourceFinishedGoodsBatchId)
                .orElseGet(() -> new StoreInventoryBatch(
                        storeId, storeWarehouseId, sourceFinishedGoodsBatchId, productId, batchNumber, expiryDate));

        batch.recordReceipt(extraQuantity);
        StoreInventoryBatch saved = batchRepository.save(batch);

        movementRepository.save(new StoreInventoryMovement(
                saved.getId(),
                StoreMovementType.ACCEPT_EXTRA,
                extraQuantity,
                receivingItemId,
                discrepancyId,
                performedByUserId,
                note != null ? note : "Chấp nhận hàng thừa (ACCEPT_EXTRA) từ Discrepancy #" + discrepancyId
        ));
        log.info("Recorded ACCEPT_EXTRA storeId={} fgBatch={} qty={} discrepancyId={}",
                storeId, sourceFinishedGoodsBatchId, extraQuantity, discrepancyId);
    }

    @Transactional(readOnly = true)
    public List<StoreInventoryDto.BatchResponse> getStoreBatches(Long storeId, Long productId) {
        return batchRepository.findByStoreIdAndProductId(storeId, productId).stream()
                .map(StoreInventoryDto.BatchResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<StoreInventoryDto.MovementResponse> getBatchMovements(Long batchId, Long userStoreId, boolean isStoreStaff) {
        StoreInventoryBatch batch = batchRepository.findById(batchId)
                .orElseThrow(() -> new BaseException(ErrorCode.BATCH_NOT_FOUND));
        if (isStoreStaff && !Objects.equals(batch.getStoreId(), userStoreId)) {
            throw new BaseException(ErrorCode.STORE_ACCESS_DENIED);
        }
        return movementRepository.findByStoreInventoryBatchIdOrderByOccurredAtDesc(batchId).stream()
                .map(StoreInventoryDto.MovementResponse::fromEntity)
                .toList();
    }

    @Transactional
    public StoreInventoryDto.BatchResponse adjustStoreBatch(
            Long batchId, StoreInventoryDto.AdjustmentRequest request, Long userStoreId, boolean isStoreStaff, Long performedByUserId) {
        StoreInventoryBatch batch = batchRepository.findByIdForUpdate(batchId)
                .orElseThrow(() -> new BaseException(ErrorCode.BATCH_NOT_FOUND));
        if (isStoreStaff && !Objects.equals(batch.getStoreId(), userStoreId)) {
            throw new BaseException(ErrorCode.STORE_ACCESS_DENIED);
        }

        StoreMovementType type = request.getMovementType();
        if (type == StoreMovementType.ADJUSTMENT_IN) {
            batch.recordReceipt(request.getQuantity());
        } else if (type == StoreMovementType.ADJUSTMENT_OUT || type == StoreMovementType.DISPOSAL) {
            batch.adjustOut(request.getQuantity());
        } else {
            throw new DomainRuleViolationException("Chỉ hỗ trợ điều chỉnh thủ công: ADJUSTMENT_IN, ADJUSTMENT_OUT, DISPOSAL");
        }

        StoreInventoryBatch saved = batchRepository.save(batch);
        movementRepository.save(new StoreInventoryMovement(
                saved.getId(),
                type,
                request.getQuantity(),
                null,
                null,
                performedByUserId,
                request.getReason().trim()
        ));
        return StoreInventoryDto.BatchResponse.fromEntity(saved);
    }
}
