package com.chickenhub.receiving.repository;

import com.chickenhub.receiving.domain.Receiving;
import com.chickenhub.receiving.domain.ReceivingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ReceivingRepository extends JpaRepository<Receiving, Long> {

    Optional<Receiving> findByShipmentId(Long shipmentId);

    boolean existsByShipmentId(Long shipmentId);

    Page<Receiving> findByStoreId(Long storeId, Pageable pageable);

    Page<Receiving> findByStoreIdAndStatus(Long storeId, ReceivingStatus status, Pageable pageable);

    Page<Receiving> findByStatus(ReceivingStatus status, Pageable pageable);
}
