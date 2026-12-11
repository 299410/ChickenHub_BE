package com.chickenhub.catalog.service;

import com.chickenhub.catalog.domain.Material;
import com.chickenhub.catalog.dto.MaterialDto;
import com.chickenhub.catalog.repository.MaterialRepository;
import com.chickenhub.catalog.repository.UnitOfMeasureRepository;
import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.ErrorCode;
import com.chickenhub.shared.pagination.PageResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class MaterialService {

    private final MaterialRepository materialRepository;
    private final UnitOfMeasureRepository uomRepository;

    @Transactional
    public MaterialDto.Response createMaterial(MaterialDto.CreateRequest request) {
        String code = request.getMaterialCode().trim().toUpperCase();
        if (materialRepository.existsByMaterialCode(code)) {
            throw new BaseException(ErrorCode.RESOURCE_ALREADY_EXISTS, "Mã nguyên liệu đã tồn tại: " + code);
        }

        if (!uomRepository.existsById(request.getUomId())) {
            throw new BaseException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy đơn vị tính: " + request.getUomId());
        }

        Material material = new Material(code, request.getUomId(), request.getName());
        Material saved = materialRepository.save(material);
        log.info("Created new Material {}", saved.getMaterialCode());
        return MaterialDto.Response.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<MaterialDto.Response> getMaterials(Pageable pageable) {
        Page<Material> page = materialRepository.findAll(pageable);
        return PageResponse.of(page.map(MaterialDto.Response::fromEntity));
    }

    @Transactional(readOnly = true)
    public MaterialDto.Response getMaterialById(Long id) {
        Material material = materialRepository.findById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy nguyên liệu: " + id));
        return MaterialDto.Response.fromEntity(material);
    }

    @Transactional
    public MaterialDto.Response updateMaterial(Long id, MaterialDto.UpdateRequest request) {
        Material material = materialRepository.findById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy nguyên liệu: " + id));
        if (request.getUomId() != null && !uomRepository.existsById(request.getUomId())) {
            throw new BaseException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy đơn vị tính: " + request.getUomId());
        }
        material.updateInfo(request.getName(), request.getUomId());
        if (request.getStatus() != null) {
            material.updateStatus(request.getStatus());
        }
        return MaterialDto.Response.fromEntity(materialRepository.save(material));
    }
}
