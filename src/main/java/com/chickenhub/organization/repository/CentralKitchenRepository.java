package com.chickenhub.organization.repository;

import com.chickenhub.organization.domain.CentralKitchen;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CentralKitchenRepository extends JpaRepository<CentralKitchen, Long> {
    Optional<CentralKitchen> findByKitchenCode(String kitchenCode);
    boolean existsByKitchenCode(String kitchenCode);
}
