package com.chickenhub.production.domain;

import com.chickenhub.shared.auditing.BaseAuditableEntity;
import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.exception.ErrorCode;
import com.chickenhub.shared.util.MoneyUtils;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Production Plan Aggregate Root.
 * Enforces BR-PRD-01 (1 Plan = 1 Product + 1 Active Recipe Snapshot),
 * BR-PRD-02 (Immutable MaterialRequirement Snapshot),
 * BR-PRD-03 (Material Ready + Capacity Guardrail), and 5-state lifecycle.
 */
@Entity
@Table(name = "production_plans")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProductionPlan extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "plan_number", nullable = false, unique = true, length = 50)
    private String planNumber;

    @Column(name = "kitchen_warehouse_id", nullable = false)
    private Long kitchenWarehouseId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "recipe_id", nullable = false)
    private Long recipeId;

    @Column(name = "recipe_version_snapshot", nullable = false)
    private int recipeVersionSnapshot;

    @Column(name = "planned_quantity", nullable = false, precision = 18, scale = 3)
    private BigDecimal plannedQuantity;

    @Column(name = "actual_quantity", precision = 18, scale = 3)
    private BigDecimal actualQuantity;

    @Column(name = "planned_date", nullable = false)
    private LocalDate plannedDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ProductionPlanStatus status = ProductionPlanStatus.PLANNED;

    @Column(name = "materials_reserved", nullable = false)
    private boolean materialsReserved = false;

    @Column(name = "reserved_at")
    private Instant reservedAt;

    @Column(name = "capacity_overridden", nullable = false)
    private boolean capacityOverridden = false;

    @Column(name = "capacity_override_reason", length = 500)
    private String capacityOverrideReason;

    @Column(name = "created_by_user_id", nullable = false)
    private Long createdByUserId;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Column(name = "cancellation_reason", length = 1000)
    private String cancellationReason;

    @Column(name = "note", length = 1000)
    private String note;

    @OneToMany(mappedBy = "productionPlan", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProductionPlanAllocation> allocations = new ArrayList<>();

    @OneToMany(mappedBy = "productionPlan", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<MaterialRequirement> materialRequirements = new ArrayList<>();

    public ProductionPlan(String planNumber, Long kitchenWarehouseId, Long productId,
                          Long recipeId, int recipeVersionSnapshot, BigDecimal plannedQuantity,
                          LocalDate plannedDate, Long createdByUserId, String note) {
        if (planNumber == null || planNumber.trim().isEmpty()) {
            throw new DomainRuleViolationException("Mã kế hoạch sản xuất (planNumber) không được để trống");
        }
        if (kitchenWarehouseId == null || productId == null || recipeId == null || createdByUserId == null) {
            throw new DomainRuleViolationException("Thiếu thông tin bắt buộc khi tạo ProductionPlan");
        }
        if (MoneyUtils.isZeroOrNegative(plannedQuantity)) {
            throw new DomainRuleViolationException("Số lượng kế hoạch (planned_quantity) phải lớn hơn 0");
        }
        if (plannedDate == null) {
            throw new DomainRuleViolationException("Ngày sản xuất dự kiến (planned_date) không được để trống");
        }

        this.planNumber = planNumber.trim().toUpperCase();
        this.kitchenWarehouseId = kitchenWarehouseId;
        this.productId = productId;
        this.recipeId = recipeId;
        this.recipeVersionSnapshot = recipeVersionSnapshot;
        this.plannedQuantity = MoneyUtils.roundQuantity(plannedQuantity);
        this.plannedDate = plannedDate;
        this.createdByUserId = createdByUserId;
        this.note = note;
        this.status = ProductionPlanStatus.PLANNED;
        this.materialsReserved = false;
    }

    public List<ProductionPlanAllocation> getAllocations() {
        return Collections.unmodifiableList(allocations);
    }

    public List<MaterialRequirement> getMaterialRequirements() {
        return Collections.unmodifiableList(materialRequirements);
    }

    /**
     * Snapshots a material requirement using BR-PRD-02 formula:
     * required_quantity = (recipe_required_qty * planned_quantity) / standard_yield.
     */
    public void snapshotMaterialRequirement(Long materialId, BigDecimal recipeDetailQty, BigDecimal standardYield) {
        assertState(ProductionPlanStatus.PLANNED, "Chỉ được snapshot định mức vật tư khi kế hoạch ở trạng thái PLANNED");
        if (MoneyUtils.isZeroOrNegative(recipeDetailQty) || MoneyUtils.isZeroOrNegative(standardYield)) {
            throw new DomainRuleViolationException("Định mức công thức và sản lượng tiêu chuẩn phải lớn hơn 0");
        }
        boolean duplicate = materialRequirements.stream().anyMatch(r -> Objects.equals(r.getMaterialId(), materialId));
        if (duplicate) {
            throw new DomainRuleViolationException("Nguyên liệu ID=" + materialId + " đã tồn tại trong snapshot của kế hoạch");
        }

        BigDecimal computedQty = recipeDetailQty
                .multiply(this.plannedQuantity)
                .divide(standardYield, MoneyUtils.QUANTITY_SCALE, RoundingMode.HALF_UP);

        if (MoneyUtils.isZeroOrNegative(computedQty)) {
            throw new DomainRuleViolationException("Định mức quy đổi cho nguyên liệu ID=" + materialId + " phải lớn hơn 0");
        }
        this.materialRequirements.add(new MaterialRequirement(this, materialId, computedQty));
    }

    public void addAllocation(Long storeOrderItemId, BigDecimal allocatedQuantity) {
        assertState(ProductionPlanStatus.PLANNED, "Chỉ được thêm phân bổ đơn hàng khi kế hoạch ở trạng thái PLANNED");
        boolean duplicate = allocations.stream().anyMatch(a -> Objects.equals(a.getStoreOrderItemId(), storeOrderItemId));
        if (duplicate) {
            throw new DomainRuleViolationException("Dòng đơn hàng ID=" + storeOrderItemId + " đã được phân bổ trong kế hoạch này");
        }
        this.allocations.add(new ProductionPlanAllocation(this, storeOrderItemId, allocatedQuantity));
    }

    public void applyCapacityOverride(String reason) {
        if (reason == null || reason.trim().isEmpty()) {
            throw new DomainRuleViolationException("Ghi đè trần công suất ngày bắt buộc phải cung cấp lý do");
        }
        this.capacityOverridden = true;
        this.capacityOverrideReason = reason.trim();
    }

    public void markMaterialsReserved() {
        assertState(ProductionPlanStatus.PLANNED, "Chỉ được phong tỏa nguyên liệu khi kế hoạch ở trạng thái PLANNED");
        if (this.materialRequirements.isEmpty()) {
            throw new DomainRuleViolationException("Kế hoạch không có định mức nguyên liệu để phong tỏa");
        }
        this.materialsReserved = true;
        this.reservedAt = Instant.now();
    }

    /**
     * PLANNED -> READY_TO_PRODUCE (BR-PRD-03).
     */
    public void markReady(boolean hasCompleteActiveReservations) {
        assertState(ProductionPlanStatus.PLANNED, "Chỉ kế hoạch ở trạng thái PLANNED mới được chuyển sang READY_TO_PRODUCE");
        if (!this.materialsReserved || !hasCompleteActiveReservations) {
            throw new BaseException(ErrorCode.PRODUCTION_MATERIAL_NOT_READY);
        }
        this.status = ProductionPlanStatus.READY_TO_PRODUCE;
    }

    /**
     * READY_TO_PRODUCE -> IN_PRODUCTION (OBR-07, BR-MAT-03).
     */
    public void startProduction() {
        assertState(ProductionPlanStatus.READY_TO_PRODUCE,
                "Kế hoạch phải ở trạng thái READY_TO_PRODUCE mới được bắt đầu sản xuất");
        this.status = ProductionPlanStatus.IN_PRODUCTION;
        this.startedAt = Instant.now();
    }

    /**
     * IN_PRODUCTION -> COMPLETED (BR-MAT-04, BR-FGI-01).
     */
    public void completeProduction(BigDecimal actualQuantity, Map<Long, BigDecimal> actualMaterialConsumptions) {
        assertState(ProductionPlanStatus.IN_PRODUCTION,
                "Chỉ kế hoạch đang ở trạng thái IN_PRODUCTION mới được hoàn tất");
        if (MoneyUtils.isZeroOrNegative(actualQuantity)) {
            throw new DomainRuleViolationException("Sản lượng thực tế (actual_quantity) phải lớn hơn 0");
        }
        this.actualQuantity = MoneyUtils.roundQuantity(actualQuantity);

        if (actualMaterialConsumptions != null && !actualMaterialConsumptions.isEmpty()) {
            for (MaterialRequirement req : this.materialRequirements) {
                BigDecimal consumed = actualMaterialConsumptions.get(req.getMaterialId());
                if (consumed != null) {
                    req.recordActualConsumption(consumed);
                } else {
                    req.recordActualConsumption(req.getRequiredQuantity());
                }
            }
        } else {
            for (MaterialRequirement req : this.materialRequirements) {
                req.recordActualConsumption(req.getRequiredQuantity());
            }
        }

        this.status = ProductionPlanStatus.COMPLETED;
        this.completedAt = Instant.now();
    }

    /**
     * PLANNED | READY_TO_PRODUCE -> CANCELLED.
     */
    public void cancel(String reason) {
        if (this.status != ProductionPlanStatus.PLANNED && this.status != ProductionPlanStatus.READY_TO_PRODUCE) {
            throw new BaseException(ErrorCode.PRODUCTION_PLAN_INVALID_STATE,
                    "Chỉ có thể hủy kế hoạch khi ở trạng thái PLANNED hoặc READY_TO_PRODUCE (hiện tại: " + this.status + ")");
        }
        if (reason == null || reason.trim().isEmpty()) {
            throw new DomainRuleViolationException("Bắt buộc phải nhập lý do khi hủy kế hoạch sản xuất");
        }
        this.status = ProductionPlanStatus.CANCELLED;
        this.materialsReserved = false;
        this.cancellationReason = reason.trim();
        this.cancelledAt = Instant.now();
    }

    private void assertState(ProductionPlanStatus expected, String message) {
        if (this.status != expected) {
            throw new BaseException(ErrorCode.PRODUCTION_PLAN_INVALID_STATE,
                    message + " (hiện tại: " + this.status + ")");
        }
    }
}
