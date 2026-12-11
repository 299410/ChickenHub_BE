package com.chickenhub.production.service;

import com.chickenhub.catalog.dto.ProductDto;
import com.chickenhub.catalog.service.ProductService;
import com.chickenhub.ordering.dto.response.AllocatableOrderItemDto;
import com.chickenhub.ordering.dto.response.StoreOrderItemResponse;
import com.chickenhub.ordering.dto.response.StoreOrderResponse;
import com.chickenhub.ordering.service.StoreOrderService;
import com.chickenhub.organization.service.KitchenService;
import com.chickenhub.production.domain.AllocationPriorityOverride;
import com.chickenhub.production.domain.ProductionPlanStatus;
import com.chickenhub.production.dto.request.OverridePriorityRequest;
import com.chickenhub.production.dto.response.DemandAllocationQueueItemResponse;
import com.chickenhub.production.dto.response.OrderFeasibilityResponse;
import com.chickenhub.production.repository.AllocationPriorityOverrideRepository;
import com.chickenhub.production.repository.ProductionPlanRepository;
import com.chickenhub.production.service.port.FinishedGoodsInventoryPort;
import com.chickenhub.recipe.service.RecipeService;
import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.ErrorCode;
import com.chickenhub.shared.util.MoneyUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Provides Limited-Supply Allocation Priority Queue (OBR-01, FR-DEM-003, FR-DEM-004)
 * and Order Review Feasibility Summary (FR-COO-002).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DemandAllocationService {

    private final StoreOrderService storeOrderService;
    private final ProductService productService;
    private final RecipeService recipeService;
    private final KitchenService kitchenService;
    private final ProductionPlanRepository planRepository;
    private final AllocationPriorityOverrideRepository overrideRepository;
    private final FinishedGoodsInventoryPort finishedGoodsInventoryPort;

    @Value("${chickenhub.production.daily-capacity-limit:500.000}")
    private BigDecimal defaultDailyCapacityLimit;

    @Transactional(readOnly = true)
    public List<DemandAllocationQueueItemResponse> getAllocationQueue(Long productId, Long kitchenWarehouseId) {
        if (kitchenWarehouseId != null && !kitchenService.existsWarehouseById(kitchenWarehouseId)) {
            throw new BaseException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy Kho bếp: " + kitchenWarehouseId);
        }

        List<AllocatableOrderItemDto> items = storeOrderService.getApprovedDemandQueue(productId);
        if (items.isEmpty()) {
            return List.of();
        }

        List<Long> itemIds = items.stream().map(AllocatableOrderItemDto::getStoreOrderItemId).toList();
        Map<Long, AllocationPriorityOverride> overrideMap = overrideRepository.findByStoreOrderItemIdIn(itemIds)
                .stream()
                .collect(Collectors.toMap(AllocationPriorityOverride::getStoreOrderItemId, Function.identity()));

        // OBR-01 sorting: (1) explicit priority override rank ASC, (2) RequestedDeliveryDate ASC, (3) ApprovedAt ASC
        List<AllocatableOrderItemDto> sorted = new ArrayList<>(items);
        sorted.sort(Comparator
                .comparing((AllocatableOrderItemDto item) -> {
                    AllocationPriorityOverride ov = overrideMap.get(item.getStoreOrderItemId());
                    return ov != null ? ov.getPriorityRank() : Integer.MAX_VALUE;
                })
                .thenComparing(AllocatableOrderItemDto::getRequestedDeliveryDate)
                .thenComparing(item -> item.getApprovedAt() != null ? item.getApprovedAt() : Instant.MAX));

        // Track remaining available FG per product to simulate limited-supply allocation proposal
        Map<Long, BigDecimal> remainingFgByProduct = new HashMap<>();
        Map<Long, ProductDto.Response> productCache = new HashMap<>();

        List<DemandAllocationQueueItemResponse> result = new ArrayList<>();
        int rank = 1;
        for (AllocatableOrderItemDto item : sorted) {
            ProductDto.Response product = productCache.computeIfAbsent(item.getProductId(), productService::getProductById);
            BigDecimal availableFg = remainingFgByProduct.computeIfAbsent(item.getProductId(), pid -> {
                if (kitchenWarehouseId == null) {
                    return MoneyUtils.ZERO_QUANTITY;
                }
                return MoneyUtils.roundQuantity(
                        finishedGoodsInventoryPort.getAvailableUnreservedQuantity(kitchenWarehouseId, pid, LocalDate.now())
                );
            });

            BigDecimal approvedQty = MoneyUtils.roundQuantity(item.getApprovedQuantity());
            BigDecimal proposedAlloc = MoneyUtils.roundQuantity(availableFg.min(approvedQty));
            BigDecimal uncovered = MoneyUtils.roundQuantity(approvedQty.subtract(proposedAlloc));
            remainingFgByProduct.put(item.getProductId(), MoneyUtils.roundQuantity(availableFg.subtract(proposedAlloc)));

            AllocationPriorityOverride ov = overrideMap.get(item.getStoreOrderItemId());
            result.add(DemandAllocationQueueItemResponse.builder()
                    .effectiveRank(rank++)
                    .orderId(item.getOrderId())
                    .orderNumber(item.getOrderNumber())
                    .storeOrderItemId(item.getStoreOrderItemId())
                    .storeId(item.getStoreId())
                    .productId(item.getProductId())
                    .productCode(product.getProductCode())
                    .productName(product.getName())
                    .approvedQuantity(approvedQty)
                    .proposedFgAllocation(proposedAlloc)
                    .uncoveredShortfall(uncovered)
                    .requestedDeliveryDate(item.getRequestedDeliveryDate())
                    .approvedAt(item.getApprovedAt())
                    .priorityOverridden(ov != null)
                    .overridePriorityRank(ov != null ? ov.getPriorityRank() : null)
                    .overrideReason(ov != null ? ov.getOverrideReason() : null)
                    .overrideByEmail(ov != null ? ov.getOverrideByEmail() : null)
                    .overrideAt(ov != null ? ov.getOverrideAt() : null)
                    .build());
        }

        return result;
    }

    @Transactional
    public DemandAllocationQueueItemResponse overridePriority(
            OverridePriorityRequest request, Long actorUserId, String actorEmail) {
        AllocatableOrderItemDto item = storeOrderService.getAllocatableOrderItem(request.getStoreOrderItemId());

        AllocationPriorityOverride override = overrideRepository.findByStoreOrderItemId(item.getStoreOrderItemId())
                .map(existing -> {
                    existing.updateOverride(request.getPriorityRank(), actorUserId, actorEmail, request.getReason());
                    return existing;
                })
                .orElseGet(() -> new AllocationPriorityOverride(
                        item.getStoreOrderItemId(),
                        request.getPriorityRank(),
                        actorUserId,
                        actorEmail,
                        request.getReason()
                ));

        AllocationPriorityOverride saved = overrideRepository.save(override);
        ProductDto.Response product = productService.getProductById(item.getProductId());

        log.info("Allocation priority overridden for orderItemId={} rank={} by={} reason={}",
                item.getStoreOrderItemId(), saved.getPriorityRank(), actorEmail, saved.getOverrideReason());

        return DemandAllocationQueueItemResponse.builder()
                .effectiveRank(saved.getPriorityRank())
                .orderId(item.getOrderId())
                .orderNumber(item.getOrderNumber())
                .storeOrderItemId(item.getStoreOrderItemId())
                .storeId(item.getStoreId())
                .productId(item.getProductId())
                .productCode(product.getProductCode())
                .productName(product.getName())
                .approvedQuantity(item.getApprovedQuantity())
                .requestedDeliveryDate(item.getRequestedDeliveryDate())
                .approvedAt(item.getApprovedAt())
                .priorityOverridden(true)
                .overridePriorityRank(saved.getPriorityRank())
                .overrideReason(saved.getOverrideReason())
                .overrideByEmail(saved.getOverrideByEmail())
                .overrideAt(saved.getOverrideAt())
                .build();
    }

    @Transactional(readOnly = true)
    public OrderFeasibilityResponse getOrderFeasibility(Long orderId, Long kitchenWarehouseId) {
        if (!kitchenService.existsWarehouseById(kitchenWarehouseId)) {
            throw new BaseException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy Kho bếp: " + kitchenWarehouseId);
        }

        StoreOrderResponse order = storeOrderService.getOrderById(orderId, null, false);
        LocalDate deliveryDate = order.getRequestedDeliveryDate();

        List<OrderFeasibilityResponse.ItemFeasibility> itemResults = new ArrayList<>();
        boolean overallFeasible = true;

        for (StoreOrderItemResponse item : order.getItems()) {
            ProductDto.Response product = productService.getProductById(item.getProductId());
            BigDecimal requestedQty = MoneyUtils.roundQuantity(item.getRequestedQuantity());
            BigDecimal availableFg = MoneyUtils.roundQuantity(
                    finishedGoodsInventoryPort.getAvailableUnreservedQuantity(kitchenWarehouseId, item.getProductId(), deliveryDate)
            );
            BigDecimal shortfall = MoneyUtils.roundQuantity(requestedQty.subtract(availableFg).max(BigDecimal.ZERO));

            boolean hasActiveRecipe = recipeService.findActiveRecipe(item.getProductId()).isPresent();
            BigDecimal capLimit = product.getDailyCapacityLimit() != null
                    ? product.getDailyCapacityLimit()
                    : defaultDailyCapacityLimit;
            BigDecimal existingPlanned = MoneyUtils.roundQuantity(
                    planRepository.sumActivePlannedQuantityByWarehouseProductAndDate(
                            kitchenWarehouseId, item.getProductId(), deliveryDate, ProductionPlanStatus.CANCELLED)
            );
            BigDecimal remainingCapacity = capLimit != null
                    ? MoneyUtils.roundQuantity(capLimit.subtract(existingPlanned).max(BigDecimal.ZERO))
                    : BigDecimal.valueOf(Double.MAX_VALUE);

            boolean itemFeasible;
            String note;
            if (shortfall.compareTo(BigDecimal.ZERO) == 0) {
                itemFeasible = true;
                note = "Đủ tồn kho thành phẩm khả dụng để giao ngay";
            } else if (!hasActiveRecipe) {
                itemFeasible = false;
                note = "Thiếu FG (" + shortfall + ") và sản phẩm chưa có công thức ACTIVE để sản xuất";
            } else if (capLimit != null && remainingCapacity.compareTo(shortfall) < 0) {
                itemFeasible = false;
                note = "Thiếu FG (" + shortfall + ") và vượt trần công suất ngày còn lại (" + remainingCapacity + ")";
            } else {
                itemFeasible = true;
                note = "Có thể đáp ứng qua tồn kho FG (" + availableFg + ") + sản xuất bổ sung (" + shortfall + ")";
            }

            if (!itemFeasible) {
                overallFeasible = false;
            }

            itemResults.add(OrderFeasibilityResponse.ItemFeasibility.builder()
                    .productId(item.getProductId())
                    .productCode(product.getProductCode())
                    .productName(product.getName())
                    .requestedQuantity(requestedQty)
                    .availableUnreservedFg(availableFg)
                    .shortfallToProduce(shortfall)
                    .hasActiveRecipe(hasActiveRecipe)
                    .dailyCapacityLimit(capLimit)
                    .existingPlannedQuantity(existingPlanned)
                    .remainingDailyCapacity(remainingCapacity)
                    .feasible(itemFeasible)
                    .note(note)
                    .build());
        }

        return OrderFeasibilityResponse.builder()
                .orderId(order.getId())
                .orderNumber(order.getOrderNumber())
                .requestedDeliveryDate(deliveryDate)
                .kitchenWarehouseId(kitchenWarehouseId)
                .overallFeasible(overallFeasible)
                .items(itemResults)
                .build();
    }
}
