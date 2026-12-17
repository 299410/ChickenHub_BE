package com.chickenhub.production.repository;

import com.chickenhub.production.domain.AllocationPriorityOverride;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface AllocationPriorityOverrideRepository extends JpaRepository<AllocationPriorityOverride, Long> {

    Optional<AllocationPriorityOverride> findByStoreOrderItemId(Long storeOrderItemId);

    List<AllocationPriorityOverride> findByStoreOrderItemIdIn(Collection<Long> storeOrderItemIds);
}
