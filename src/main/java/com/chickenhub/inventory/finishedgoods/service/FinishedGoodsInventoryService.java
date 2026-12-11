package com.chickenhub.inventory.finishedgoods.service;

import com.chickenhub.inventory.finishedgoods.domain.FinishedGoodsBatch;
import com.chickenhub.inventory.finishedgoods.domain.FinishedGoodsInventoryMovement;
import com.chickenhub.inventory.finishedgoods.domain.FinishedGoodsMovementType;
import com.chickenhub.inventory.finishedgoods.dto.FinishedGoodsBatchResponse;
import com.chickenhub.inventory.finishedgoods.repository.FinishedGoodsBatchRepository;
import com.chickenhub.inventory.finishedgoods.repository.FinishedGoodsInventoryMovementRepository;
import com.chickenhub.production.service.port.FinishedGoodsInventoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class FinishedGoodsInventoryService implements FinishedGoodsInventoryPort {

    private static final DateTimeFormatter BATCH_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final FinishedGoodsBatchRepository batchRepository;
    private final FinishedGoodsInventoryMovementRepository movementRepository;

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

    @Override
    @Transactional(readOnly = true)
    public BigDecimal getAvailableUnreservedQuantity(Long kitchenWarehouseId, Long productId, LocalDate referenceDate) {
        LocalDate ref = referenceDate != null ? referenceDate : LocalDate.now();
        BigDecimal available = batchRepository.sumAvailableUnreservedQuantity(kitchenWarehouseId, productId, ref);
        return available != null ? available : BigDecimal.ZERO;
    }
}
