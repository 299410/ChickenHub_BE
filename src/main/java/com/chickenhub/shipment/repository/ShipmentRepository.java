package com.chickenhub.shipment.repository;

import com.chickenhub.shipment.domain.Shipment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ShipmentRepository extends JpaRepository<Shipment, Long>, JpaSpecificationExecutor<Shipment> {

    Optional<Shipment> findByShipmentNumber(String shipmentNumber);

    Optional<Shipment> findByProviderDeliveryId(String providerDeliveryId);
}
