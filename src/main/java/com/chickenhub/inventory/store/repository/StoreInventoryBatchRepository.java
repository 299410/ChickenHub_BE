package com.chickenhub.inventory.store.repository;

import com.chickenhub.inventory.store.domain.StoreInventoryBatch;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StoreInventoryBatchRepository extends JpaRepository<StoreInventoryBatch, Long> {

    Optional<StoreInventoryBatch> findByStoreWarehouseIdAndSourceFinishedGoodsBatchId(
            Long storeWarehouseId, Long sourceFinishedGoodsBatchId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM StoreInventoryBatch b WHERE b.id = :id")
    Optional<StoreInventoryBatch> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            SELECT b FROM StoreInventoryBatch b
            WHERE b.storeId = :storeId
              AND (:productId IS NULL OR b.productId = :productId)
            ORDER BY b.expiryDate ASC, b.id ASC
            """)
    List<StoreInventoryBatch> findByStoreIdAndProductId(
            @Param("storeId") Long storeId,
            @Param("productId") Long productId);
}
