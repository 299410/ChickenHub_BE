package com.chickenhub.policy.repository;

import com.chickenhub.policy.domain.DailyProductCapacityPolicy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface DailyProductCapacityPolicyRepository extends JpaRepository<DailyProductCapacityPolicy, Long> {

    Optional<DailyProductCapacityPolicy> findByKitchenWarehouseIdAndProductIdAndPlannedDate(
            Long kitchenWarehouseId, Long productId, LocalDate plannedDate);

    List<DailyProductCapacityPolicy> findByPlannedDate(LocalDate plannedDate);
}
