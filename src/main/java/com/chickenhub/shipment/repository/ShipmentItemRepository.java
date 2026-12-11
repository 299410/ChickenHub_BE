package com.chickenhub.shipment.repository;

import com.chickenhub.shipment.domain.ShipmentItem;
import com.chickenhub.shipment.domain.ShipmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;

@Repository
public interface ShipmentItemRepository extends JpaRepository<ShipmentItem, Long> {

    @Query("""
            SELECT COALESCE(SUM(si.shippedQuantity), 0)
            FROM ShipmentItem si
            JOIN si.shipment s
            WHERE si.storeOrderItemId = :orderItemId
              AND s.status <> :cancelledStatus
            """)
    BigDecimal sumActiveShippedQuantityByOrderItemId(
            @Param("orderItemId") Long storeOrderItemId,
            @Param("cancelledStatus") ShipmentStatus cancelledStatus);
}
