package com.chickenhub.ordering.repository;

import com.chickenhub.ordering.domain.StoreOrderStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StoreOrderStatusHistoryRepository extends JpaRepository<StoreOrderStatusHistory, Long> {

    List<StoreOrderStatusHistory> findByOrderIdOrderByChangedAtAsc(Long orderId);
}
