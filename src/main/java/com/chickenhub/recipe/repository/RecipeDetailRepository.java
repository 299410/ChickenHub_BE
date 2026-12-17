package com.chickenhub.recipe.repository;

import com.chickenhub.recipe.domain.RecipeDetail;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RecipeDetailRepository extends JpaRepository<RecipeDetail, Long> {

    @Query("SELECT d FROM RecipeDetail d WHERE d.recipe.id = :recipeId")
    List<RecipeDetail> findByRecipeId(@Param("recipeId") Long recipeId);

    List<RecipeDetail> findByRecipe_Id(Long recipeId);
}
