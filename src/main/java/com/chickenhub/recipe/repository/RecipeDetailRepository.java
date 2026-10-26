package com.chickenhub.recipe.repository;

import com.chickenhub.recipe.domain.RecipeDetail;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RecipeDetailRepository extends JpaRepository<RecipeDetail, Long> {
    List<RecipeDetail> findByRecipeId(Long recipeId);
}
