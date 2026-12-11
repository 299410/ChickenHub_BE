package com.chickenhub.receiving.repository;

import com.chickenhub.receiving.domain.ReceivingItem;
import com.chickenhub.receiving.domain.ReceivingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;

@Repository
public interface ReceivingItemRepository extends JpaRepository<ReceivingItem, Long> {

    @Query("""
            SELECT COALESCE(SUM(ri.acceptedQuantity), 0)
            FROM ReceivingItem ri
            JOIN ri.receiving r
            WHERE ri.storeOrderItemId = :orderItemId
              AND r.status = :completedStatus
            """)
    BigDecimal sumCompletedAcceptedQuantityByOrderItemId(
            @Param("orderItemId") Long storeOrderItemId,
            @Param("completedStatus") ReceivingStatus completedStatus);
}
