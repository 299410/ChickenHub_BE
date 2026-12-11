package com.chickenhub.inventory.finishedgoods.repository;

import com.chickenhub.inventory.finishedgoods.domain.FinishedGoodsReservation;
import com.chickenhub.inventory.shared.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FinishedGoodsReservationRepository extends JpaRepository<FinishedGoodsReservation, Long> {

    List<FinishedGoodsReservation> findByStoreOrderItemIdAndStatus(Long storeOrderItemId, ReservationStatus status);

    List<FinishedGoodsReservation> findByShipmentIdAndStatus(Long shipmentId, ReservationStatus status);
}
