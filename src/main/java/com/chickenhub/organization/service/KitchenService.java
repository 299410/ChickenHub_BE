package com.chickenhub.organization.service;

import com.chickenhub.organization.domain.CentralKitchen;
import com.chickenhub.organization.domain.KitchenWarehouse;
import com.chickenhub.organization.dto.KitchenDto;
import com.chickenhub.organization.repository.CentralKitchenRepository;
import com.chickenhub.organization.repository.KitchenWarehouseRepository;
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
public class KitchenService {

    private final CentralKitchenRepository kitchenRepository;
    private final KitchenWarehouseRepository warehouseRepository;

    @Transactional
    public KitchenDto.Response createKitchen(KitchenDto.CreateRequest request) {
        String code = request.getKitchenCode().trim().toUpperCase();
        if (kitchenRepository.existsByKitchenCode(code)) {
            throw new BaseException(ErrorCode.RESOURCE_ALREADY_EXISTS, "Mã bếp trung tâm đã tồn tại: " + code);
        }

        CentralKitchen kitchen = new CentralKitchen(
                code,
                request.getName(),
                request.getAddress(),
                request.getLatitude(),
                request.getLongitude(),
                request.getPhoneNumber()
        );
        CentralKitchen savedKitchen = kitchenRepository.save(kitchen);

        // Auto-provision standard Kitchen Warehouse
        KitchenWarehouse warehouse = new KitchenWarehouse(
                savedKitchen.getId(),
                "WH-" + code,
                "Kho tổng " + savedKitchen.getName()
        );
        KitchenWarehouse savedWarehouse = warehouseRepository.save(warehouse);

        log.info("Provisioned Central Kitchen {} with Warehouse {}", savedKitchen.getKitchenCode(), savedWarehouse.getWarehouseCode());
        return KitchenDto.Response.fromEntity(savedKitchen, savedWarehouse.getId());
    }

    @Transactional(readOnly = true)
    public List<KitchenDto.Response> getAllKitchens() {
        return kitchenRepository.findAll().stream()
                .map(kitchen -> {
                    Long warehouseId = warehouseRepository.findByCentralKitchenId(kitchen.getId())
                            .map(KitchenWarehouse::getId)
                            .orElse(null);
                    return KitchenDto.Response.fromEntity(kitchen, warehouseId);
                })
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public KitchenDto.Response getKitchenById(Long id) {
        CentralKitchen kitchen = kitchenRepository.findById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy bếp với ID: " + id));
        Long warehouseId = warehouseRepository.findByCentralKitchenId(kitchen.getId())
                .map(KitchenWarehouse::getId)
                .orElse(null);
        return KitchenDto.Response.fromEntity(kitchen, warehouseId);
    }

    @Transactional
    public KitchenDto.Response updateKitchen(Long id, KitchenDto.UpdateRequest request) {
        CentralKitchen kitchen = kitchenRepository.findById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy bếp với ID: " + id));

        kitchen.updateInfo(
                request.getName(),
                request.getAddress(),
                request.getLatitude(),
                request.getLongitude(),
                request.getPhoneNumber()
        );
        if (request.getStatus() != null) {
            kitchen.updateStatus(request.getStatus());
        }

        CentralKitchen savedKitchen = kitchenRepository.save(kitchen);
        Long warehouseId = warehouseRepository.findByCentralKitchenId(savedKitchen.getId())
                .map(KitchenWarehouse::getId)
                .orElse(null);

        log.info("Updated Central Kitchen {} (id={})", savedKitchen.getKitchenCode(), savedKitchen.getId());
        return KitchenDto.Response.fromEntity(savedKitchen, warehouseId);
    }

    @Transactional(readOnly = true)
    public boolean existsWarehouseById(Long warehouseId) {
        return warehouseId != null && warehouseRepository.existsById(warehouseId);
    }
}
