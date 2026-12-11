package com.chickenhub.receiving.repository;

import com.chickenhub.receiving.domain.FulfillmentSettlement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface FulfillmentSettlementRepository extends JpaRepository<FulfillmentSettlement, Long> {

    @Query("""
            SELECT COALESCE(SUM(fs.settledShortfallQuantity), 0)
            FROM FulfillmentSettlement fs
            WHERE fs.storeOrderItemId = :orderItemId
            """)
    BigDecimal sumSettledShortfallByOrderItemId(@Param("orderItemId") Long storeOrderItemId);

    List<FulfillmentSettlement> findByStoreOrderId(Long storeOrderId);
}
