package com.chickenhub.organization.repository;

import com.chickenhub.organization.domain.FranchiseStore;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface FranchiseStoreRepository extends JpaRepository<FranchiseStore, Long> {
    Optional<FranchiseStore> findByStoreCode(String storeCode);
    boolean existsByStoreCode(String storeCode);
}
