package com.chickenhub.inventory.material.repository;

import com.chickenhub.inventory.material.domain.MaterialReservation;
import com.chickenhub.inventory.shared.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MaterialReservationRepository extends JpaRepository<MaterialReservation, Long> {

    List<MaterialReservation> findByProductionPlanIdAndStatus(Long productionPlanId, ReservationStatus status);

    List<MaterialReservation> findByProductionPlanId(Long productionPlanId);
}
