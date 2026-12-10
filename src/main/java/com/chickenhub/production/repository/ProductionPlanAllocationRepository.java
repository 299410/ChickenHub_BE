package com.chickenhub.production.repository;

import com.chickenhub.production.domain.ProductionPlanAllocation;
import com.chickenhub.production.domain.ProductionPlanStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;

@Repository
public interface ProductionPlanAllocationRepository extends JpaRepository<ProductionPlanAllocation, Long> {

    @Query("""
            SELECT COALESCE(SUM(a.allocatedQuantity), 0)
            FROM ProductionPlanAllocation a
            WHERE a.storeOrderItemId = :storeOrderItemId
              AND a.productionPlan.status <> :cancelledStatus
            """)
    BigDecimal sumActiveAllocatedQuantityByOrderItemId(
            @Param("storeOrderItemId") Long storeOrderItemId,
            @Param("cancelledStatus") ProductionPlanStatus cancelledStatus);
}
