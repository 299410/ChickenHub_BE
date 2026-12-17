package com.chickenhub.recipe.service;

import com.chickenhub.catalog.repository.MaterialRepository;
import com.chickenhub.catalog.repository.ProductRepository;
import com.chickenhub.recipe.domain.Recipe;
import com.chickenhub.recipe.domain.RecipeStatus;
import com.chickenhub.recipe.dto.RecipeDto;
import com.chickenhub.recipe.repository.RecipeRepository;
import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RecipeService {

    private final RecipeRepository recipeRepository;
    private final ProductRepository productRepository;
    private final MaterialRepository materialRepository;

    @Transactional
    public RecipeDto.Response createRecipe(RecipeDto.CreateRequest request) {
        Long productId = request.getProductId();
        if (!productRepository.existsById(productId)) {
            throw new BaseException(ErrorCode.PRODUCT_NOT_FOUND);
        }

        // Determine next version number
        int nextVersion = recipeRepository.findTopByProductIdOrderByVersionNumberDesc(productId)
                .map(r -> r.getVersionNumber() + 1)
                .orElse(1);

        Recipe recipe = new Recipe(
                productId,
                nextVersion,
                request.getStandardYield(),
                request.getInstructions()
        );

        // Validate and add materials
        for (RecipeDto.DetailRequest detail : request.getDetails()) {
            if (!materialRepository.existsById(detail.getMaterialId())) {
                throw new BaseException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy nguyên liệu: " + detail.getMaterialId());
            }
            recipe.addDetail(detail.getMaterialId(), detail.getRequiredQuantity());
        }

        Recipe saved = recipeRepository.save(recipe);
        log.info("Created Recipe draft for Product {} (Version {})", productId, nextVersion);
        return RecipeDto.Response.fromEntity(saved);
    }

    @Transactional
    public RecipeDto.Response activateRecipe(Long recipeId) {
        Recipe recipeToActivate = recipeRepository.findById(recipeId)
                .orElseThrow(() -> new BaseException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy công thức: " + recipeId));

        if (recipeToActivate.isActive()) {
            return RecipeDto.Response.fromEntity(recipeToActivate);
        }

        Long productId = recipeToActivate.getProductId();

        // 1. Retire existing active recipe if present
        Optional<Recipe> existingActive = recipeRepository.findByProductIdAndStatus(productId, RecipeStatus.ACTIVE);
        existingActive.ifPresent(oldRecipe -> {
            oldRecipe.retire();
            recipeRepository.save(oldRecipe);
            log.info("Retired previous Recipe (v{}) for Product {}", oldRecipe.getVersionNumber(), productId);
        });

        // 2. Activate target recipe
        recipeToActivate.activate();
        Recipe saved = recipeRepository.save(recipeToActivate);

        log.info("Successfully activated Recipe (v{}) for Product {}", saved.getVersionNumber(), productId);
        return RecipeDto.Response.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public RecipeDto.Response getActiveRecipe(Long productId) {
        Recipe recipe = recipeRepository.findByProductIdAndStatus(productId, RecipeStatus.ACTIVE)
                .orElseThrow(() -> new BaseException(ErrorCode.RESOURCE_NOT_FOUND, "Sản phẩm chưa có công thức nào ở trạng thái ACTIVE"));
        return RecipeDto.Response.fromEntity(recipe);
    }

    @Transactional(readOnly = true)
    public Optional<RecipeDto.Response> findActiveRecipe(Long productId) {
        return recipeRepository.findByProductIdAndStatus(productId, RecipeStatus.ACTIVE)
                .map(RecipeDto.Response::fromEntity);
    }

    @Transactional(readOnly = true)
    public List<RecipeDto.Response> getRecipeHistory(Long productId) {
        return recipeRepository.findByProductIdOrderByVersionNumberDesc(productId).stream()
                .map(RecipeDto.Response::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public RecipeDto.Response getRecipeById(Long id) {
        Recipe recipe = recipeRepository.findById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy công thức: " + id));
        return RecipeDto.Response.fromEntity(recipe);
    }
}
