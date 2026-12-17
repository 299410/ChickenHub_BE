package com.chickenhub.organization.repository;

import com.chickenhub.organization.domain.StoreWarehouse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface StoreWarehouseRepository extends JpaRepository<StoreWarehouse, Long> {
    Optional<StoreWarehouse> findByStoreId(Long storeId);
    Optional<StoreWarehouse> findByWarehouseCode(String warehouseCode);
}
