package com.chickenhub.recipe.domain;

import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.util.MoneyUtils;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Table(name = "recipe_details", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"recipe_id", "material_id"})
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RecipeDetail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recipe_id", nullable = false)
    private Recipe recipe;

    @Column(name = "material_id", nullable = false)
    private Long materialId;

    @Column(name = "required_quantity", nullable = false, precision = 18, scale = 3)
    private BigDecimal requiredQuantity;

    public RecipeDetail(Recipe recipe, Long materialId, BigDecimal requiredQuantity) {
        if (MoneyUtils.isZeroOrNegative(requiredQuantity)) {
            throw new DomainRuleViolationException("Định mức nguyên liệu phải lớn hơn 0");
        }
        this.recipe = recipe;
        this.materialId = materialId;
        this.requiredQuantity = MoneyUtils.roundQuantity(requiredQuantity);
    }

    public void updateQuantity(BigDecimal newQuantity) {
        if (MoneyUtils.isZeroOrNegative(newQuantity)) {
            throw new DomainRuleViolationException("Định mức nguyên liệu phải lớn hơn 0");
        }
        this.requiredQuantity = MoneyUtils.roundQuantity(newQuantity);
    }

    public Long getRecipeId() {
        return recipe != null ? recipe.getId() : null;
    }
}
