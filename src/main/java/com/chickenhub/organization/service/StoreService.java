package com.chickenhub.organization.service;

import com.chickenhub.organization.domain.FranchiseStore;
import com.chickenhub.organization.domain.StoreWarehouse;
import com.chickenhub.organization.dto.StoreDto;
import com.chickenhub.organization.repository.FranchiseStoreRepository;
import com.chickenhub.organization.repository.StoreWarehouseRepository;
import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class StoreService {

    private final FranchiseStoreRepository storeRepository;
    private final StoreWarehouseRepository warehouseRepository;

    @Transactional
    public StoreDto.Response createStore(StoreDto.CreateRequest request) {
        String code = request.getStoreCode().trim().toUpperCase();
        if (storeRepository.existsByStoreCode(code)) {
            throw new BaseException(ErrorCode.RESOURCE_ALREADY_EXISTS, "Mã cửa hàng đã tồn tại: " + code);
        }

        FranchiseStore store = new FranchiseStore(
                code,
                request.getName(),
                request.getAddress(),
                request.getPhoneNumber(),
                request.getEmail(),
                request.getLatitude(),
                request.getLongitude()
        );
        FranchiseStore savedStore = storeRepository.save(store);

        // Auto-provision standard Store Warehouse
        StoreWarehouse warehouse = new StoreWarehouse(
                savedStore.getId(),
                "WH-" + code,
                "Kho cửa hàng " + savedStore.getName()
        );
        StoreWarehouse savedWarehouse = warehouseRepository.save(warehouse);

        log.info("Provisioned Franchise Store {} with Store Warehouse {}", savedStore.getStoreCode(), savedWarehouse.getWarehouseCode());
        return StoreDto.Response.fromEntity(savedStore, savedWarehouse.getId());
    }

    @Transactional(readOnly = true)
    public List<StoreDto.Response> getAllStores() {
        return storeRepository.findAll().stream()
                .map(store -> {
                    Long warehouseId = warehouseRepository.findByStoreId(store.getId())
                            .map(StoreWarehouse::getId)
                            .orElse(null);
                    return StoreDto.Response.fromEntity(store, warehouseId);
                })
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public StoreDto.Response getStoreById(Long id) {
        FranchiseStore store = storeRepository.findById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.STORE_NOT_FOUND));
        Long warehouseId = warehouseRepository.findByStoreId(store.getId())
                .map(StoreWarehouse::getId)
                .orElse(null);
        return StoreDto.Response.fromEntity(store, warehouseId);
    }

    @Transactional
    public StoreDto.Response updateStore(Long id, StoreDto.UpdateRequest request) {
        FranchiseStore store = storeRepository.findById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.STORE_NOT_FOUND));

        store.updateInfo(
                request.getName(),
                request.getAddress(),
                request.getPhoneNumber(),
                request.getEmail(),
                request.getLatitude(),
                request.getLongitude()
        );
        if (request.getStatus() != null) {
            store.updateStatus(request.getStatus());
        }

        FranchiseStore savedStore = storeRepository.save(store);
        Long warehouseId = warehouseRepository.findByStoreId(savedStore.getId())
                .map(StoreWarehouse::getId)
                .orElse(null);

        log.info("Updated Franchise Store {} (id={})", savedStore.getStoreCode(), savedStore.getId());
        return StoreDto.Response.fromEntity(savedStore, warehouseId);
    }
}
