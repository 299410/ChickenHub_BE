package com.chickenhub.ordering.repository;

import com.chickenhub.ordering.domain.StoreOrder;
import com.chickenhub.ordering.domain.StoreOrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface StoreOrderRepository extends JpaRepository<StoreOrder, Long>, JpaSpecificationExecutor<StoreOrder> {

    Optional<StoreOrder> findByOrderNumber(String orderNumber);

    Page<StoreOrder> findByStoreId(Long storeId, Pageable pageable);

    Page<StoreOrder> findByStoreIdAndStatus(Long storeId, StoreOrderStatus status, Pageable pageable);

    Page<StoreOrder> findByStatusIn(Collection<StoreOrderStatus> statuses, Pageable pageable);

    List<StoreOrder> findByRequestedDeliveryDateAndStatusIn(LocalDate deliveryDate, Collection<StoreOrderStatus> statuses);

    List<StoreOrder> findByStatusInOrderByRequestedDeliveryDateAscApprovedAtAsc(Collection<StoreOrderStatus> statuses);

    @Query("SELECT COUNT(o) FROM StoreOrder o WHERE o.requestedDeliveryDate = :date")
    long countByRequestedDeliveryDate(@Param("date") LocalDate date);
}
