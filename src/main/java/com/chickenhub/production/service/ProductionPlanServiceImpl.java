package com.chickenhub.production.service;

import com.chickenhub.catalog.dto.ProductDto;
import com.chickenhub.catalog.service.ProductService;
import com.chickenhub.ordering.dto.response.AllocatableOrderItemDto;
import com.chickenhub.ordering.dto.response.ConfirmedDemandResponse;
import com.chickenhub.ordering.service.StoreOrderService;
import com.chickenhub.organization.service.KitchenService;
import com.chickenhub.production.domain.MaterialRequirement;
import com.chickenhub.production.domain.ProductionPlan;
import com.chickenhub.production.domain.ProductionPlanStatus;
import com.chickenhub.production.dto.request.*;
import com.chickenhub.production.dto.response.ProductionPlanResponse;
import com.chickenhub.production.dto.response.SuggestedProductionRequirementResponse;
import com.chickenhub.production.repository.ProductionPlanAllocationRepository;
import com.chickenhub.production.repository.ProductionPlanRepository;
import com.chickenhub.production.service.port.FinishedGoodsInventoryPort;
import com.chickenhub.production.service.port.MaterialInventoryPort;
import com.chickenhub.recipe.dto.RecipeDto;
import com.chickenhub.recipe.service.RecipeService;
import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.exception.ErrorCode;
import com.chickenhub.shared.pagination.PageRequestDto;
import com.chickenhub.shared.pagination.PageResponse;
import com.chickenhub.shared.util.MoneyUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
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
public class ProductionPlanServiceImpl implements ProductionPlanService {

    private static final DateTimeFormatter PLAN_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final ProductionPlanRepository planRepository;
    private final ProductionPlanAllocationRepository allocationRepository;
    private final KitchenService kitchenService;
    private final ProductService productService;
    private final RecipeService recipeService;
    private final StoreOrderService storeOrderService;
    private final MaterialInventoryPort materialInventoryPort;
    private final FinishedGoodsInventoryPort finishedGoodsInventoryPort;

    /**
     * Daily kitchen capacity guardrail (OBR-04). Will be migrated to Policy module in Phase 7.
     */
    @Value("${chickenhub.production.daily-capacity-limit:500.000}")
    private BigDecimal dailyCapacityLimit;

    @Override
    @Transactional
    public ProductionPlanResponse createPlan(
            CreateProductionPlanRequest request, Long actorUserId, boolean isManagerOrAdmin) {

        if (!kitchenService.existsWarehouseById(request.getKitchenWarehouseId())) {
            throw new BaseException(ErrorCode.RESOURCE_NOT_FOUND,
                    "Không tìm thấy Kho bếp: " + request.getKitchenWarehouseId());
        }

        // Validate Product exists & load product-level capacity guardrail (OBR-04)
        ProductDto.Response product = productService.getProductById(request.getProductId());

        // BR-PRD-01: Must have an ACTIVE Recipe version
        RecipeDto.Response activeRecipe = recipeService.findActiveRecipe(request.getProductId())
                .orElseThrow(() -> new BaseException(ErrorCode.RECIPE_NOT_ACTIVE));

        // OBR-04 / BR-PRD-10: Capacity guardrail per Product + Planned Date
        BigDecimal effectiveCapacityLimit = product.getDailyCapacityLimit() != null
                ? product.getDailyCapacityLimit()
                : dailyCapacityLimit;
        BigDecimal existingProductDailyPlanned = planRepository.sumActivePlannedQuantityByWarehouseProductAndDate(
                request.getKitchenWarehouseId(), request.getProductId(), request.getPlannedDate(), ProductionPlanStatus.CANCELLED);
        BigDecimal projectedDailyTotal = MoneyUtils.roundQuantity(existingProductDailyPlanned.add(request.getPlannedQuantity()));

        boolean exceedsCapacity = effectiveCapacityLimit != null && projectedDailyTotal.compareTo(effectiveCapacityLimit) > 0;
        if (exceedsCapacity) {
            boolean hasOverrideReason = request.getCapacityOverrideReason() != null
                    && !request.getCapacityOverrideReason().trim().isEmpty();
            if (!isManagerOrAdmin || !hasOverrideReason) {
                throw new BaseException(ErrorCode.PRODUCTION_CAPACITY_EXCEEDED,
                        String.format("Tổng sản lượng sản phẩm %s ngày %s (%s) vượt trần công suất (%s). Chỉ MANAGER được ghi đè kèm lý do.",
                                product.getProductCode(), request.getPlannedDate(), projectedDailyTotal, effectiveCapacityLimit));
            }
        }

        String planNumber = generatePlanNumber(request.getPlannedDate());
        ProductionPlan plan = new ProductionPlan(
                planNumber,
                request.getKitchenWarehouseId(),
                request.getProductId(),
                activeRecipe.getId(),
                activeRecipe.getVersionNumber(),
                request.getPlannedQuantity(),
                request.getPlannedDate(),
                actorUserId,
                request.getNote()
        );

        if (exceedsCapacity) {
            plan.applyCapacityOverride(request.getCapacityOverrideReason());
        }

        // BR-PRD-02: Snapshot MaterialRequirements from ACTIVE recipe
        for (RecipeDto.DetailResponse detail : activeRecipe.getDetails()) {
            plan.snapshotMaterialRequirement(
                    detail.getMaterialId(),
                    detail.getRequiredQuantity(),
                    activeRecipe.getStandardYield()
            );
        }

        // Validate & link StoreOrderItem allocations (BR-DEM-01)
        if (request.getAllocations() != null && !request.getAllocations().isEmpty()) {
            BigDecimal totalAllocatedInPlan = MoneyUtils.ZERO_QUANTITY;
            for (PlanAllocationRequest allocReq : request.getAllocations()) {
                AllocatableOrderItemDto orderItem = storeOrderService.getAllocatableOrderItem(allocReq.getStoreOrderItemId());
                if (!Objects.equals(orderItem.getProductId(), request.getProductId())) {
                    throw new DomainRuleViolationException(
                            "Dòng đơn hàng ID=" + allocReq.getStoreOrderItemId()
                                    + " không khớp sản phẩm ID=" + request.getProductId() + " của kế hoạch sản xuất");
                }
                BigDecimal alreadyAllocated = allocationRepository.sumActiveAllocatedQuantityByOrderItemId(
                        allocReq.getStoreOrderItemId(), ProductionPlanStatus.CANCELLED);
                BigDecimal newTotalForItem = MoneyUtils.roundQuantity(alreadyAllocated.add(allocReq.getAllocatedQuantity()));
                if (newTotalForItem.compareTo(orderItem.getApprovedQuantity()) > 0) {
                    throw new DomainRuleViolationException(
                            String.format("Tổng số lượng phân bổ (%s) cho dòng đơn hàng ID=%d vượt quá approved_quantity (%s)",
                                    newTotalForItem, allocReq.getStoreOrderItemId(), orderItem.getApprovedQuantity()));
                }
                plan.addAllocation(allocReq.getStoreOrderItemId(), allocReq.getAllocatedQuantity());
                totalAllocatedInPlan = MoneyUtils.roundQuantity(totalAllocatedInPlan.add(allocReq.getAllocatedQuantity()));
            }
            if (totalAllocatedInPlan.compareTo(plan.getPlannedQuantity()) > 0) {
                throw new DomainRuleViolationException(
                        String.format("Tổng số lượng phân bổ đơn hàng (%s) không được vượt quá planned_quantity (%s)",
                                totalAllocatedInPlan, plan.getPlannedQuantity()));
            }
        }

        ProductionPlan saved = planRepository.save(plan);
        log.info("Created ProductionPlan {} (productId={}, recipeId={}, v{}, plannedQty={})",
                saved.getPlanNumber(), saved.getProductId(), saved.getRecipeId(),
                saved.getRecipeVersionSnapshot(), saved.getPlannedQuantity());
        return ProductionPlanResponse.fromEntity(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ProductionPlanResponse> getPlans(
            LocalDate plannedDate, ProductionPlanStatus status, Long productId, PageRequestDto pageRequest) {
        Pageable pageable = PageRequest.of(
                pageRequest.getPage(), pageRequest.getSize(), Sort.by(Sort.Direction.DESC, "createdAt"));

        Specification<ProductionPlan> spec = (root, query, cb) -> {
            var predicates = new ArrayList<jakarta.persistence.criteria.Predicate>();
            if (plannedDate != null) {
                predicates.add(cb.equal(root.get("plannedDate"), plannedDate));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (productId != null) {
                predicates.add(cb.equal(root.get("productId"), productId));
            }
            return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };

        Page<ProductionPlan> page = planRepository.findAll(spec, pageable);
        return PageResponse.of(page.map(ProductionPlanResponse::fromEntity));
    }

    @Override
    @Transactional(readOnly = true)
    public ProductionPlanResponse getPlanById(Long planId) {
        return ProductionPlanResponse.fromEntity(getPlanOrThrow(planId));
    }

    @Override
    @Transactional
    public ProductionPlanResponse reserveMaterials(Long planId) {
        ProductionPlan plan = getPlanOrThrow(planId);
        if (plan.getStatus() != ProductionPlanStatus.PLANNED) {
            throw new BaseException(ErrorCode.PRODUCTION_PLAN_INVALID_STATE,
                    "Chỉ được phong tỏa nguyên liệu khi kế hoạch ở trạng thái PLANNED (hiện tại: " + plan.getStatus() + ")");
        }

        List<MaterialInventoryPort.MaterialDemandLine> demandLines = toDemandLines(plan);
        materialInventoryPort.reserveMaterialsForPlan(
                plan.getId(), plan.getKitchenWarehouseId(), plan.getPlannedDate(), demandLines);

        plan.markMaterialsReserved();
        ProductionPlan saved = planRepository.save(plan);
        log.info("Materials reserved for ProductionPlan {}", saved.getPlanNumber());
        return ProductionPlanResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public ProductionPlanResponse markReady(Long planId) {
        ProductionPlan plan = getPlanOrThrow(planId);

        // Re-verify Product + Planned Date capacity guardrail unless explicitly overridden by MANAGER (OBR-04)
        ProductDto.Response product = productService.getProductById(plan.getProductId());
        BigDecimal effectiveCapacityLimit = product.getDailyCapacityLimit() != null
                ? product.getDailyCapacityLimit()
                : dailyCapacityLimit;
        if (!plan.isCapacityOverridden() && effectiveCapacityLimit != null) {
            BigDecimal othersProductDailyPlanned = planRepository.sumActivePlannedQuantityByWarehouseProductAndDateExcludingPlan(
                    plan.getKitchenWarehouseId(), plan.getProductId(), plan.getPlannedDate(), ProductionPlanStatus.CANCELLED, plan.getId());
            BigDecimal projectedTotal = MoneyUtils.roundQuantity(othersProductDailyPlanned.add(plan.getPlannedQuantity()));
            if (projectedTotal.compareTo(effectiveCapacityLimit) > 0) {
                throw new BaseException(ErrorCode.PRODUCTION_CAPACITY_EXCEEDED,
                        String.format("Tổng sản lượng sản phẩm %s ngày %s (%s) vượt trần công suất (%s)",
                                product.getProductCode(), plan.getPlannedDate(), projectedTotal, effectiveCapacityLimit));
            }
        }

        boolean completeReservations = materialInventoryPort.hasCompleteActiveReservations(
                plan.getId(), toDemandLines(plan));
        plan.markReady(completeReservations);

        ProductionPlan saved = planRepository.save(plan);
        log.info("ProductionPlan {} transitioned to READY_TO_PRODUCE", saved.getPlanNumber());
        return ProductionPlanResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public ProductionPlanResponse startProduction(Long planId, Long performedByUserId) {
        ProductionPlan plan = getPlanOrThrow(planId);

        // Validate READY_TO_PRODUCE before consuming physical stock
        plan.startProduction();

        // Atomic physical stock deduction (OBR-07, BR-MAT-03)
        materialInventoryPort.consumeReservedMaterialsForPlan(plan.getId(), performedByUserId);

        ProductionPlan saved = planRepository.save(plan);
        log.info("ProductionPlan {} started (IN_PRODUCTION) by user {}", saved.getPlanNumber(), performedByUserId);
        return ProductionPlanResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public ProductionPlanResponse completeProduction(
            Long planId, CompleteProductionRequest request, Long performedByUserId) {
        ProductionPlan plan = getPlanOrThrow(planId);

        Map<Long, BigDecimal> actualConsumptionMap = new HashMap<>();
        if (request.getActualMaterialConsumptions() != null) {
            for (MaterialConsumptionRequest item : request.getActualMaterialConsumptions()) {
                actualConsumptionMap.put(item.getMaterialId(), item.getActualConsumedQuantity());
            }
        }

        plan.completeProduction(request.getActualQuantity(), actualConsumptionMap);

        // OBR-07 / BR-MAT-09: Reconcile actual material usage variance with physical MaterialBatch stock
        if (!actualConsumptionMap.isEmpty()) {
            materialInventoryPort.reconcileMaterialVarianceForPlan(
                    plan.getId(),
                    plan.getKitchenWarehouseId(),
                    actualConsumptionMap,
                    performedByUserId
            );
        }

        ProductDto.Response product = productService.getProductById(plan.getProductId());
        LocalDate productionDate = request.getProductionDate() != null ? request.getProductionDate() : LocalDate.now();

        // BR-FGI-01: Create FinishedGoodsBatch & record PRODUCTION_OUTPUT movement
        FinishedGoodsInventoryPort.CreatedFinishedGoodsBatch createdBatch =
                finishedGoodsInventoryPort.recordProductionOutput(
                        plan.getId(),
                        plan.getKitchenWarehouseId(),
                        plan.getProductId(),
                        plan.getActualQuantity(),
                        productionDate,
                        product.getShelfLifeDays(),
                        performedByUserId
                );

        ProductionPlan saved = planRepository.save(plan);
        log.info("ProductionPlan {} completed (actualQty={}, fgBatch={})",
                saved.getPlanNumber(), saved.getActualQuantity(), createdBatch.batchNumber());
        return ProductionPlanResponse.fromEntity(saved, createdBatch);
    }

    @Override
    @Transactional
    public ProductionPlanResponse cancelPlan(Long planId, CancelProductionPlanRequest request) {
        ProductionPlan plan = getPlanOrThrow(planId);
        boolean hadReservations = plan.isMaterialsReserved();

        plan.cancel(request.getReason());

        if (hadReservations) {
            materialInventoryPort.releaseReservedMaterialsForPlan(plan.getId());
        }

        ProductionPlan saved = planRepository.save(plan);
        log.info("ProductionPlan {} cancelled. Reason: {}", saved.getPlanNumber(), saved.getCancellationReason());
        return ProductionPlanResponse.fromEntity(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SuggestedProductionRequirementResponse> getSuggestedRequirements(LocalDate deliveryDate, Long kitchenWarehouseId) {
        if (!kitchenService.existsWarehouseById(kitchenWarehouseId)) {
            throw new BaseException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy Kho bếp: " + kitchenWarehouseId);
        }

        List<ConfirmedDemandResponse> confirmedDemands = storeOrderService.getConfirmedDemand(deliveryDate, null);
        List<SuggestedProductionRequirementResponse> suggestions = new ArrayList<>();

        for (ConfirmedDemandResponse demand : confirmedDemands) {
            ProductDto.Response product = productService.getProductById(demand.getProductId());

            BigDecimal confirmedQty = MoneyUtils.roundQuantity(demand.getTotalConfirmedQuantity());
            BigDecimal existingPlanned = MoneyUtils.roundQuantity(
                    planRepository.sumActivePlannedQuantityByWarehouseProductAndDate(
                            kitchenWarehouseId, demand.getProductId(), deliveryDate, ProductionPlanStatus.CANCELLED)
            );
            BigDecimal uncoveredDemand = MoneyUtils.roundQuantity(
                    confirmedQty.subtract(existingPlanned).max(BigDecimal.ZERO)
            );
            BigDecimal targetSafetyStock = product.getSafetyStockTarget() != null
                    ? MoneyUtils.roundQuantity(product.getSafetyStockTarget())
                    : MoneyUtils.ZERO_QUANTITY;
            BigDecimal availableUnreservedFg = MoneyUtils.roundQuantity(
                    finishedGoodsInventoryPort.getAvailableUnreservedQuantity(kitchenWarehouseId, demand.getProductId(), deliveryDate)
            );

            // OBR-03 / BR-PRD-06: Net Production Requirement = max(0, Uncovered Approved Demand + Target Safety Stock - Available Unreserved FG)
            BigDecimal netSuggested = MoneyUtils.roundQuantity(
                    uncoveredDemand.add(targetSafetyStock).subtract(availableUnreservedFg).max(BigDecimal.ZERO)
            );
            BigDecimal effectiveCapacityLimit = product.getDailyCapacityLimit() != null
                    ? product.getDailyCapacityLimit()
                    : dailyCapacityLimit;

            suggestions.add(SuggestedProductionRequirementResponse.builder()
                    .deliveryDate(deliveryDate)
                    .kitchenWarehouseId(kitchenWarehouseId)
                    .productId(demand.getProductId())
                    .productCode(demand.getProductCode())
                    .productName(demand.getProductName())
                    .uomCode(demand.getUomCode())
                    .confirmedDemand(confirmedQty)
                    .existingPlannedQuantity(existingPlanned)
                    .uncoveredApprovedDemand(uncoveredDemand)
                    .targetSafetyStock(targetSafetyStock)
                    .availableUnreservedFg(availableUnreservedFg)
                    .suggestedNetProductionRequirement(netSuggested)
                    .dailyCapacityLimit(effectiveCapacityLimit)
                    .build());
        }

        return suggestions;
    }

    private ProductionPlan getPlanOrThrow(Long planId) {
        return planRepository.findById(planId)
                .orElseThrow(() -> new BaseException(ErrorCode.PRODUCTION_PLAN_NOT_FOUND));
    }

    private List<MaterialInventoryPort.MaterialDemandLine> toDemandLines(ProductionPlan plan) {
        return plan.getMaterialRequirements().stream()
                .map(r -> new MaterialInventoryPort.MaterialDemandLine(r.getMaterialId(), r.getRequiredQuantity()))
                .toList();
    }

    private String generatePlanNumber(LocalDate plannedDate) {
        String datePart = plannedDate.format(PLAN_DATE_FMT);
        String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return "PP-" + datePart + "-" + suffix;
    }
}
