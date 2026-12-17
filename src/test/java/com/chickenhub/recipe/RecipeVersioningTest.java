package com.chickenhub.recipe;

import com.chickenhub.recipe.domain.Recipe;
import com.chickenhub.recipe.domain.RecipeStatus;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class RecipeVersioningTest {

    @Test
    @DisplayName("Kích hoạt công thức thành công và chuyển trạng thái sang ACTIVE")
    void testActivateRecipeSuccess() {
        Recipe recipe = new Recipe(100L, 1, new BigDecimal("10.000"), "Quy trình chuẩn");
        recipe.addDetail(1L, new BigDecimal("8.000"));

        assertEquals(RecipeStatus.DRAFT, recipe.getStatus());

        recipe.activate();
        assertEquals(RecipeStatus.ACTIVE, recipe.getStatus());
        assertNotNull(recipe.getActivatedAt());
    }

    @Test
    @DisplayName("Công thức đã RETIRED mang tính bất biến kiểm toán, không cho phép thêm hoặc sửa nguyên liệu")
    void testRetiredRecipeIsImmutable() {
        Recipe recipe = new Recipe(100L, 1, new BigDecimal("10.000"), "Quy trình chuẩn");
        recipe.addDetail(1L, new BigDecimal("8.000"));
        recipe.activate();

        // Chuyển sang RETIRED
        recipe.retire();
        assertEquals(RecipeStatus.RETIRED, recipe.getStatus());
        assertNotNull(recipe.getRetiredAt());

        // Cố gắng thêm nguyên liệu hoặc kích hoạt lại đều bị chặn
        assertThrows(DomainRuleViolationException.class, () -> recipe.addDetail(2L, new BigDecimal("1.000")));
        assertThrows(DomainRuleViolationException.class, recipe::activate);
    }
}
