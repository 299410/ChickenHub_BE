package com.chickenhub.production.service;

import com.chickenhub.production.domain.ProductionPlanStatus;
import com.chickenhub.production.dto.request.CancelProductionPlanRequest;
import com.chickenhub.production.dto.request.CompleteProductionRequest;
import com.chickenhub.production.dto.request.CreateProductionPlanRequest;
import com.chickenhub.production.dto.response.ProductionPlanResponse;
import com.chickenhub.shared.pagination.PageRequestDto;
import com.chickenhub.shared.pagination.PageResponse;

import java.time.LocalDate;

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
}
