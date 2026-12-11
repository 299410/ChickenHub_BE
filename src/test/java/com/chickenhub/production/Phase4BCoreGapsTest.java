package com.chickenhub.production;

import com.chickenhub.catalog.domain.Product;
import com.chickenhub.catalog.domain.ProductCategory;
import com.chickenhub.inventory.material.domain.MaterialBatch;
import com.chickenhub.production.domain.AllocationPriorityOverride;
import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Phase 4B Core Gaps:
 * - OBR-01 / FR-DEM-004: AllocationPriorityOverride audit validation
 * - FR-MAT-009: MaterialBatch.dispose() allows disposing expired unreserved stock while preventing negative stock
 * - FR-CAT-001..002: Product & Category update invariants
 */
class Phase4BCoreGapsTest {

    @Test
    @DisplayName("OBR-01 / FR-DEM-004: AllocationPriorityOverride bắt buộc rank > 0 và reason không trống")
    void allocationPriorityOverride_validatesRankAndReason() {
        assertThrows(DomainRuleViolationException.class,
                () -> new AllocationPriorityOverride(10L, 0, 1L, "coord@chickenhub.vn", "Urgent"));
        assertThrows(DomainRuleViolationException.class,
                () -> new AllocationPriorityOverride(10L, 1, 1L, "coord@chickenhub.vn", "   "));

        AllocationPriorityOverride ov = new AllocationPriorityOverride(
                10L, 1, 1L, "coord@chickenhub.vn", "Ưu tiên cửa hàng khai trương");
        assertEquals(1, ov.getPriorityRank());
        assertEquals("Ưu tiên cửa hàng khai trương", ov.getOverrideReason());
        assertNotNull(ov.getOverrideAt());

        ov.updateOverride(2, 2L, "manager@chickenhub.vn", "Điều chỉnh lại thứ tự");
        assertEquals(2, ov.getPriorityRank());
        assertEquals("manager@chickenhub.vn", ov.getOverrideByEmail());
    }

    @Test
    @DisplayName("FR-MAT-009: MaterialBatch.dispose cho phép hủy hàng hết hạn/hỏng trong phần available và chặn âm kho")
    void materialBatch_dispose_enforcesAvailableBoundary() {
        MaterialBatch batch = new MaterialBatch(
                1L, 5L, "EXP-01",
                LocalDate.now().minusDays(10),
                LocalDate.now().minusDays(1), // Đã hết hạn
                new BigDecimal("30.000")
        );

        batch.dispose(new BigDecimal("20.000"));
        assertEquals(0, new BigDecimal("10.000").compareTo(batch.getOnHandQuantity()));

        assertThrows(BaseException.class, () -> batch.dispose(new BigDecimal("15.000")));
    }

    @Test
    @DisplayName("FR-CAT-001/002: Cập nhật thông tin Product & ProductCategory giữ đúng invariant")
    void catalogUpdates_preserveInvariants() {
        ProductCategory cat = new ProductCategory("Gà ướp", "Nhóm gà");
        cat.update("Gà ướp đặc biệt", "Mô tả mới", false);
        assertEquals("Gà ướp đặc biệt", cat.getName());
        assertFalse(cat.isActive());

        Product product = new Product(
                "CHK-01", 1L, 1L, "Gà cay", "Desc",
                new BigDecimal("100000.00"), 7, 2
        );
        product.updateDetails("Gà cay đặc biệt", "Desc mới", 2L, 3L);
        product.updateShelfLifePolicy(10, 4);
        assertEquals("Gà cay đặc biệt", product.getName());
        assertEquals(10, product.getShelfLifeDays());
        assertEquals(4, product.getMinimumRemainingShelfLifeDays());
    }
}
