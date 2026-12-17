package com.chickenhub.inventory.material.repository;

import com.chickenhub.inventory.material.domain.MaterialBatch;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface MaterialBatchRepository extends JpaRepository<MaterialBatch, Long> {

    boolean existsByKitchenWarehouseIdAndMaterialIdAndBatchNumber(
            Long kitchenWarehouseId, Long materialId, String batchNumber);

    /**
     * FEFO allocation query with Pessimistic Row Lock (SELECT ... FOR UPDATE).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT b FROM MaterialBatch b
            WHERE b.kitchenWarehouseId = :warehouseId
              AND b.materialId = :materialId
              AND b.expiryDate >= :minExpiryDate
              AND (b.onHandQuantity - b.reservedQuantity) > 0
            ORDER BY b.expiryDate ASC, b.id ASC
            """)
    List<MaterialBatch> findEligibleBatchesForUpdate(
            @Param("warehouseId") Long kitchenWarehouseId,
            @Param("materialId") Long materialId,
            @Param("minExpiryDate") LocalDate minExpiryDate);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM MaterialBatch b WHERE b.id = :id")
    Optional<MaterialBatch> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            SELECT b FROM MaterialBatch b
            WHERE (:warehouseId IS NULL OR b.kitchenWarehouseId = :warehouseId)
              AND (:materialId IS NULL OR b.materialId = :materialId)
            ORDER BY b.expiryDate ASC, b.id ASC
            """)
    List<MaterialBatch> searchBatches(
            @Param("warehouseId") Long kitchenWarehouseId,
            @Param("materialId") Long materialId);
}
