package com.chickenhub.catalog;

import com.chickenhub.catalog.domain.Product;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class ProductDomainTest {

    @Test
    @DisplayName("Tạo sản phẩm với MRSL và hạn dùng hợp lệ")
    void testCreateProductSuccess() {
        Product product = new Product(
                "PRD-TEST",
                1L,
                1L,
                "Gà Chiên Xù",
                "Mô tả",
                new BigDecimal("60000.00"),
                30,
                10
        );

        assertEquals("PRD-TEST", product.getProductCode());
        assertEquals(30, product.getShelfLifeDays());
        assertEquals(10, product.getMinimumRemainingShelfLifeDays());
        assertTrue(product.isOrderable());
    }

    @Test
    @DisplayName("MRSL lớn hơn tổng hạn dùng hoặc hạn dùng <= 0 phải ném DomainRuleViolationException")
    void testInvalidShelfLifeInvariants() {
        // Shelf life <= 0
        assertThrows(DomainRuleViolationException.class, () -> new Product(
                "PRD-INV-1", 1L, 1L, "Tên", "Mô tả", new BigDecimal("50000"), 0, 0
        ));

        // MRSL > Shelf life
        assertThrows(DomainRuleViolationException.class, () -> new Product(
                "PRD-INV-2", 1L, 1L, "Tên", "Mô tả", new BigDecimal("50000"), 30, 35
        ));
    }
}
