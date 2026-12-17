package com.chickenhub.production.service;

import com.chickenhub.production.domain.ProductionPlanStatus;
import com.chickenhub.production.dto.request.CancelProductionPlanRequest;
import com.chickenhub.production.dto.request.CompleteProductionRequest;
import com.chickenhub.production.dto.request.CreateProductionPlanRequest;
import com.chickenhub.production.dto.response.ProductionPlanResponse;
import com.chickenhub.production.dto.response.SuggestedProductionRequirementResponse;
import com.chickenhub.shared.pagination.PageRequestDto;
import com.chickenhub.shared.pagination.PageResponse;

import java.time.LocalDate;
import java.util.List;

public interface ProductionPlanService {

    ProductionPlanResponse createPlan(CreateProductionPlanRequest request, Long actorUserId, boolean isManagerOrAdmin);

    PageResponse<ProductionPlanResponse> getPlans(
            LocalDate plannedDate, ProductionPlanStatus status, Long productId, PageRequestDto pageRequest);

    ProductionPlanResponse getPlanById(Long planId);

    ProductionPlanResponse reserveMaterials(Long planId);

    ProductionPlanResponse markReady(Long planId);

    ProductionPlanResponse startProduction(Long planId, Long performedByUserId);

    ProductionPlanResponse completeProduction(Long planId, CompleteProductionRequest request, Long performedByUserId);

    ProductionPlanResponse cancelPlan(Long planId, CancelProductionPlanRequest request);

    /**
     * Suggests Net Production Requirements per Product for a delivery date (OBR-03, BR-PRD-06).
     */
    List<SuggestedProductionRequirementResponse> getSuggestedRequirements(LocalDate deliveryDate, Long kitchenWarehouseId);
}
