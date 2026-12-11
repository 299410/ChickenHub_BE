package com.chickenhub.inventory.store.repository;

import com.chickenhub.inventory.store.domain.StoreInventoryMovement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StoreInventoryMovementRepository extends JpaRepository<StoreInventoryMovement, Long> {

    List<StoreInventoryMovement> findByStoreInventoryBatchIdOrderByOccurredAtDesc(Long storeInventoryBatchId);
}
