package com.chickenhub.recipe.repository;

import com.chickenhub.recipe.domain.Recipe;
import com.chickenhub.recipe.domain.RecipeStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RecipeRepository extends JpaRepository<Recipe, Long> {
    Optional<Recipe> findByProductIdAndStatus(Long productId, RecipeStatus status);
    Optional<Recipe> findTopByProductIdOrderByVersionNumberDesc(Long productId);
    List<Recipe> findByProductIdOrderByVersionNumberDesc(Long productId);
}
