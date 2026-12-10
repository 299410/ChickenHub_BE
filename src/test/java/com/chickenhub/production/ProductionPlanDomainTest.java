package com.chickenhub.production;

import com.chickenhub.production.domain.MaterialRequirement;
import com.chickenhub.production.domain.ProductionPlan;
import com.chickenhub.production.domain.ProductionPlanStatus;
import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.exception.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

class ProductionPlanDomainTest {

    private ProductionPlan newSamplePlan(BigDecimal plannedQty) {
        ProductionPlan plan = new ProductionPlan(
                "PP-20261210-TEST01", 1L, 10L, 100L, 1,
                plannedQty, LocalDate.of(2026, 12, 11), 2L, "Batch sáng"
        );
        // Recipe yield = 10.000 -> material 1 = 10.000, material 2 = 1.500
        plan.snapshotMaterialRequirement(1L, new BigDecimal("10.000"), new BigDecimal("10.000"));
        plan.snapshotMaterialRequirement(2L, new BigDecimal("1.500"), new BigDecimal("10.000"));
        return plan;
    }

    @Test
    @DisplayName("BR-PRD-02: Snapshot MaterialRequirement scales accurately with plannedQuantity / standardYield")
    void snapshotMaterialRequirementScalesCorrectly() {
        ProductionPlan plan = newSamplePlan(new BigDecimal("25.000"));

        assertThat(plan.getMaterialRequirements()).hasSize(2);
        MaterialRequirement mat1 = plan.getMaterialRequirements().get(0);
        MaterialRequirement mat2 = plan.getMaterialRequirements().get(1);

        assertThat(mat1.getRequiredQuantity()).isEqualByComparingTo("25.000");
        assertThat(mat2.getRequiredQuantity()).isEqualByComparingTo("3.750");
    }

    @Test
    @DisplayName("Full 5-state happy lifecycle: PLANNED -> READY_TO_PRODUCE -> IN_PRODUCTION -> COMPLETED")
    void fullHappyLifecycleTransitions() {
        ProductionPlan plan = newSamplePlan(new BigDecimal("20.000"));
        assertThat(plan.getStatus()).isEqualTo(ProductionPlanStatus.PLANNED);

        plan.markMaterialsReserved();
        assertThat(plan.isMaterialsReserved()).isTrue();

        plan.markReady(true);
        assertThat(plan.getStatus()).isEqualTo(ProductionPlanStatus.READY_TO_PRODUCE);

        plan.startProduction();
        assertThat(plan.getStatus()).isEqualTo(ProductionPlanStatus.IN_PRODUCTION);
        assertThat(plan.getStartedAt()).isNotNull();

        plan.completeProduction(new BigDecimal("19.500"), Map.of(1L, new BigDecimal("20.200")));
        assertThat(plan.getStatus()).isEqualTo(ProductionPlanStatus.COMPLETED);
        assertThat(plan.getActualQuantity()).isEqualByComparingTo("19.500");
        assertThat(plan.getCompletedAt()).isNotNull();

        // Variance check: 20.200 - 20.000 = +0.200
        MaterialRequirement mat1 = plan.getMaterialRequirements().get(0);
        assertThat(mat1.getVarianceQuantity()).isEqualByComparingTo("0.200");
        // Unspecified material defaults to requiredQuantity (variance = 0)
        MaterialRequirement mat2 = plan.getMaterialRequirements().get(1);
        assertThat(mat2.getVarianceQuantity()).isEqualByComparingTo("0.000");
    }

    @Test
    @DisplayName("BR-PRD-03: Cannot mark READY_TO_PRODUCE if materials are not 100% reserved")
    void cannotMarkReadyWithoutCompleteReservations() {
        ProductionPlan plan = newSamplePlan(new BigDecimal("10.000"));

        assertThatThrownBy(() -> plan.markReady(false))
                .isInstanceOf(BaseException.class)
                .extracting(e -> ((BaseException) e).getErrorCode())
                .isEqualTo(ErrorCode.PRODUCTION_MATERIAL_NOT_READY);
    }

    @Test
    @DisplayName("State guard: Cannot start production directly from PLANNED")
    void cannotStartFromPlanned() {
        ProductionPlan plan = newSamplePlan(new BigDecimal("10.000"));

        assertThatThrownBy(plan::startProduction)
                .isInstanceOf(BaseException.class)
                .extracting(e -> ((BaseException) e).getErrorCode())
                .isEqualTo(ErrorCode.PRODUCTION_PLAN_INVALID_STATE);
    }

    @Test
    @DisplayName("Cancel allowed in PLANNED or READY_TO_PRODUCE, forbidden in IN_PRODUCTION")
    void cancelStateRules() {
        ProductionPlan plan = newSamplePlan(new BigDecimal("10.000"));
        plan.markMaterialsReserved();
        plan.markReady(true);
        plan.cancel("Khách hủy đơn đột xuất");
        assertThat(plan.getStatus()).isEqualTo(ProductionPlanStatus.CANCELLED);
        assertThat(plan.isMaterialsReserved()).isFalse();

        ProductionPlan runningPlan = newSamplePlan(new BigDecimal("10.000"));
        runningPlan.markMaterialsReserved();
        runningPlan.markReady(true);
        runningPlan.startProduction();

        assertThatThrownBy(() -> runningPlan.cancel("Muốn hủy giữa chừng"))
                .isInstanceOf(BaseException.class)
                .extracting(e -> ((BaseException) e).getErrorCode())
                .isEqualTo(ErrorCode.PRODUCTION_PLAN_INVALID_STATE);
    }

    @Test
    @DisplayName("Duplicate allocation for the same StoreOrderItem is rejected")
    void duplicateAllocationRejected() {
        ProductionPlan plan = newSamplePlan(new BigDecimal("10.000"));
        plan.addAllocation(501L, new BigDecimal("5.000"));

        assertThatThrownBy(() -> plan.addAllocation(501L, new BigDecimal("2.000")))
                .isInstanceOf(DomainRuleViolationException.class);
    }
}
