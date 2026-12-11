package com.chickenhub.production.repository;

import com.chickenhub.production.domain.ProductionPlan;
import com.chickenhub.production.domain.ProductionPlanStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;

@Repository
public interface ProductionPlanRepository
        extends JpaRepository<ProductionPlan, Long>, JpaSpecificationExecutor<ProductionPlan> {

    /**
     * Sums planned quantity for a kitchen warehouse on a specific date, excluding CANCELLED plans (OBR-04).
     */
    @Query("""
            SELECT COALESCE(SUM(p.plannedQuantity), 0)
            FROM ProductionPlan p
            WHERE p.kitchenWarehouseId = :warehouseId
              AND p.plannedDate = :plannedDate
              AND p.status <> :cancelledStatus
            """)
    BigDecimal sumActivePlannedQuantityByWarehouseAndDate(
            @Param("warehouseId") Long kitchenWarehouseId,
            @Param("plannedDate") LocalDate plannedDate,
            @Param("cancelledStatus") ProductionPlanStatus cancelledStatus);

    /**
     * Same as above, excluding a specific plan ID (used when re-checking capacity on markReady).
     */
    @Query("""
            SELECT COALESCE(SUM(p.plannedQuantity), 0)
            FROM ProductionPlan p
            WHERE p.kitchenWarehouseId = :warehouseId
              AND p.plannedDate = :plannedDate
              AND p.status <> :cancelledStatus
              AND p.id <> :excludePlanId
            """)
    BigDecimal sumActivePlannedQuantityByWarehouseAndDateExcludingPlan(
            @Param("warehouseId") Long kitchenWarehouseId,
            @Param("plannedDate") LocalDate plannedDate,
            @Param("cancelledStatus") ProductionPlanStatus cancelledStatus,
            @Param("excludePlanId") Long excludePlanId);

    /**
     * Sums planned quantity for a specific Product + Planned Date in a kitchen warehouse (OBR-04, BR-PRD-10).
     */
    @Query("""
            SELECT COALESCE(SUM(p.plannedQuantity), 0)
            FROM ProductionPlan p
            WHERE p.kitchenWarehouseId = :warehouseId
              AND p.productId = :productId
              AND p.plannedDate = :plannedDate
              AND p.status <> :cancelledStatus
            """)
    BigDecimal sumActivePlannedQuantityByWarehouseProductAndDate(
            @Param("warehouseId") Long kitchenWarehouseId,
            @Param("productId") Long productId,
            @Param("plannedDate") LocalDate plannedDate,
            @Param("cancelledStatus") ProductionPlanStatus cancelledStatus);

    /**
     * Same as above, excluding a specific plan ID (used when re-checking capacity on markReady).
     */
    @Query("""
            SELECT COALESCE(SUM(p.plannedQuantity), 0)
            FROM ProductionPlan p
            WHERE p.kitchenWarehouseId = :warehouseId
              AND p.productId = :productId
              AND p.plannedDate = :plannedDate
              AND p.status <> :cancelledStatus
              AND p.id <> :excludePlanId
            """)
    BigDecimal sumActivePlannedQuantityByWarehouseProductAndDateExcludingPlan(
            @Param("warehouseId") Long kitchenWarehouseId,
            @Param("productId") Long productId,
            @Param("plannedDate") LocalDate plannedDate,
            @Param("cancelledStatus") ProductionPlanStatus cancelledStatus,
            @Param("excludePlanId") Long excludePlanId);
}
