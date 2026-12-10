package com.chickenhub.inventory.finishedgoods.repository;

import com.chickenhub.inventory.finishedgoods.domain.FinishedGoodsBatch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FinishedGoodsBatchRepository extends JpaRepository<FinishedGoodsBatch, Long> {

    @Query("""
            SELECT b FROM FinishedGoodsBatch b
            WHERE (:warehouseId IS NULL OR b.kitchenWarehouseId = :warehouseId)
              AND (:productId IS NULL OR b.productId = :productId)
            ORDER BY b.expiryDate ASC, b.id ASC
            """)
    List<FinishedGoodsBatch> searchBatches(
            @Param("warehouseId") Long kitchenWarehouseId,
            @Param("productId") Long productId);
}
