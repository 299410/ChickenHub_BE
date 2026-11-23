package com.chickenhub.ordering.repository;

import com.chickenhub.ordering.domain.StoreOrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StoreOrderItemRepository extends JpaRepository<StoreOrderItem, Long> {

    List<StoreOrderItem> findByOrderId(Long orderId);

    List<StoreOrderItem> findByProductId(Long productId);
}
