package com.chickenhub.inventory.material.repository;

import com.chickenhub.inventory.material.domain.MaterialInventoryMovement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MaterialInventoryMovementRepository extends JpaRepository<MaterialInventoryMovement, Long> {

    List<MaterialInventoryMovement> findByMaterialBatchIdOrderByOccurredAtDesc(Long materialBatchId);

    List<MaterialInventoryMovement> findByProductionPlanIdOrderByOccurredAtDesc(Long productionPlanId);
}
