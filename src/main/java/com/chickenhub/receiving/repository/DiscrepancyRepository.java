package com.chickenhub.receiving.repository;

import com.chickenhub.receiving.domain.Discrepancy;
import com.chickenhub.receiving.domain.DiscrepancyStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DiscrepancyRepository extends JpaRepository<Discrepancy, Long> {

    List<Discrepancy> findByReceivingId(Long receivingId);

    List<Discrepancy> findByStoreOrderId(Long storeOrderId);

    boolean existsByReceivingIdAndBlockingTrueAndStatusNot(Long receivingId, DiscrepancyStatus status);

    boolean existsByStoreOrderIdAndBlockingTrueAndStatusNot(Long storeOrderId, DiscrepancyStatus status);

    Page<Discrepancy> findByStatus(DiscrepancyStatus status, Pageable pageable);
}
