package com.chickenhub.policy.repository;

import com.chickenhub.policy.domain.StorePaymentTermPolicy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface StorePaymentTermPolicyRepository extends JpaRepository<StorePaymentTermPolicy, Long> {
    Optional<StorePaymentTermPolicy> findByStoreId(Long storeId);
}
