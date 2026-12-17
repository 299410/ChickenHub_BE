package com.chickenhub.inventory.finishedgoods.repository;

import com.chickenhub.inventory.finishedgoods.domain.FinishedGoodsBatch;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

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

    @Query("""
            SELECT COALESCE(SUM(b.onHandQuantity - b.reservedQuantity), 0)
            FROM FinishedGoodsBatch b
            WHERE b.kitchenWarehouseId = :warehouseId
              AND b.productId = :productId
              AND b.expiryDate >= :referenceDate
              AND b.onHandQuantity > b.reservedQuantity
            """)
    BigDecimal sumAvailableUnreservedQuantity(
            @Param("warehouseId") Long kitchenWarehouseId,
            @Param("productId") Long productId,
            @Param("referenceDate") LocalDate referenceDate);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM FinishedGoodsBatch b WHERE b.id = :id")
    Optional<FinishedGoodsBatch> findByIdForUpdate(@Param("id") Long id);

    /**
     * FEFO + MRSL eligible batches query with Pessimistic Row Lock (ADR-003, OBR-05).
     * minExpiryDate = plannedDeliveryDate.plusDays(mrslDays).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT b FROM FinishedGoodsBatch b
            WHERE b.kitchenWarehouseId = :warehouseId
              AND b.productId = :productId
              AND b.expiryDate >= :today
              AND b.expiryDate >= :minExpiryDate
              AND b.onHandQuantity > b.reservedQuantity
            ORDER BY b.expiryDate ASC, b.id ASC
            """)
    List<FinishedGoodsBatch> findEligibleBatchesForUpdate(
            @Param("warehouseId") Long kitchenWarehouseId,
            @Param("productId") Long productId,
            @Param("today") LocalDate today,
            @Param("minExpiryDate") LocalDate minExpiryDate);
}
