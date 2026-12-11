package com.chickenhub.catalog.service;

import com.chickenhub.catalog.domain.Product;
import com.chickenhub.catalog.dto.ProductDto;
import com.chickenhub.catalog.repository.ProductCategoryRepository;
import com.chickenhub.catalog.repository.ProductRepository;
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
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductCategoryRepository categoryRepository;
    private final UnitOfMeasureRepository uomRepository;

    @Transactional
    public ProductDto.Response createProduct(ProductDto.CreateRequest request) {
        String code = request.getProductCode().trim().toUpperCase();
        if (productRepository.existsByProductCode(code)) {
            throw new BaseException(ErrorCode.RESOURCE_ALREADY_EXISTS, "Mã sản phẩm đã tồn tại: " + code);
        }

        if (!categoryRepository.existsById(request.getCategoryId())) {
            throw new BaseException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy danh mục: " + request.getCategoryId());
        }

        if (!uomRepository.existsById(request.getUomId())) {
            throw new BaseException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy đơn vị tính: " + request.getUomId());
        }

        Product product = new Product(
                code,
                request.getCategoryId(),
                request.getUomId(),
                request.getName(),
                request.getDescription(),
                request.getCurrentPrice(),
                request.getShelfLifeDays(),
                request.getMinimumRemainingShelfLifeDays()
        );
        if (request.getSafetyStockTarget() != null || request.getDailyCapacityLimit() != null) {
            product.updatePlanningPolicy(request.getSafetyStockTarget(), request.getDailyCapacityLimit());
        }

        Product saved = productRepository.save(product);
        log.info("Created new Product {} [MRSL: {}d / ShelfLife: {}d]", saved.getProductCode(), saved.getMinimumRemainingShelfLifeDays(), saved.getShelfLifeDays());
        return ProductDto.Response.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductDto.Response> getProducts(Pageable pageable) {
        Page<Product> page = productRepository.findAll(pageable);
        return PageResponse.of(page.map(ProductDto.Response::fromEntity));
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductDto.Response> getOrderableProducts(Pageable pageable) {
        Page<Product> page = productRepository.findByOrderableTrue(pageable);
        return PageResponse.of(page.map(ProductDto.Response::fromEntity));
    }

    @Transactional(readOnly = true)
    public ProductDto.Response getProductById(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.PRODUCT_NOT_FOUND));
        return ProductDto.Response.fromEntity(product);
    }

    @Transactional
    public ProductDto.Response updatePrice(Long id, ProductDto.UpdatePriceRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.PRODUCT_NOT_FOUND));
        product.updatePrice(request.getNewPrice());
        log.info("Updated price for Product {}: {}", product.getProductCode(), product.getCurrentPrice());
        return ProductDto.Response.fromEntity(product);
    }

    @Transactional
    public ProductDto.Response updatePlanningPolicy(Long id, ProductDto.UpdatePlanningPolicyRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.PRODUCT_NOT_FOUND));
        product.updatePlanningPolicy(request.getSafetyStockTarget(), request.getDailyCapacityLimit());
        log.info("Updated planning policy for Product {}: safetyStock={}, dailyCapacity={}",
                product.getProductCode(), product.getSafetyStockTarget(), product.getDailyCapacityLimit());
        return ProductDto.Response.fromEntity(product);
    }

    @Transactional
    public ProductDto.Response updateProduct(Long id, ProductDto.UpdateRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.PRODUCT_NOT_FOUND));
        if (request.getCategoryId() != null && !categoryRepository.existsById(request.getCategoryId())) {
            throw new BaseException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy danh mục: " + request.getCategoryId());
        }
        if (request.getUomId() != null && !uomRepository.existsById(request.getUomId())) {
            throw new BaseException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy đơn vị tính: " + request.getUomId());
        }
        product.updateDetails(request.getName(), request.getDescription(), request.getCategoryId(), request.getUomId());
        if (request.getShelfLifeDays() != null || request.getMinimumRemainingShelfLifeDays() != null) {
            int newShelfLife = request.getShelfLifeDays() != null ? request.getShelfLifeDays() : product.getShelfLifeDays();
            int newMrsl = request.getMinimumRemainingShelfLifeDays() != null
                    ? request.getMinimumRemainingShelfLifeDays()
                    : product.getMinimumRemainingShelfLifeDays();
            product.updateShelfLifePolicy(newShelfLife, newMrsl);
        }
        if (request.getOrderable() != null) {
            product.setOrderable(request.getOrderable());
        }
        return ProductDto.Response.fromEntity(productRepository.save(product));
    }

    @Transactional
    public ProductDto.Response activateProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.PRODUCT_NOT_FOUND));
        product.activate();
        return ProductDto.Response.fromEntity(productRepository.save(product));
    }

    @Transactional
    public ProductDto.Response deactivateProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.PRODUCT_NOT_FOUND));
        product.deactivate();
        return ProductDto.Response.fromEntity(productRepository.save(product));
    }
}
