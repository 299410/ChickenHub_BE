package com.chickenhub.organization.repository;

import com.chickenhub.organization.domain.KitchenWarehouse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface KitchenWarehouseRepository extends JpaRepository<KitchenWarehouse, Long> {
    Optional<KitchenWarehouse> findByCentralKitchenId(Long centralKitchenId);
    Optional<KitchenWarehouse> findByWarehouseCode(String warehouseCode);
}
