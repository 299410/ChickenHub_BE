package com.chickenhub.inventory.finishedgoods.repository;

import com.chickenhub.inventory.finishedgoods.domain.FinishedGoodsInventoryMovement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FinishedGoodsInventoryMovementRepository extends JpaRepository<FinishedGoodsInventoryMovement, Long> {

    List<FinishedGoodsInventoryMovement> findByFinishedGoodsBatchIdOrderByOccurredAtDesc(Long finishedGoodsBatchId);
}
