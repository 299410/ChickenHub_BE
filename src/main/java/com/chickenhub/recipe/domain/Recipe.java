package com.chickenhub.recipe.domain;

import com.chickenhub.shared.auditing.BaseAuditableEntity;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.util.MoneyUtils;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Recipe Aggregate Root.
 * Implements strict recipe versioning invariants and retirement immutability.
 */
@Entity
@Table(name = "recipes", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"product_id", "version_number"})
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Recipe extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "version_number", nullable = false)
    private int versionNumber;

    @Column(name = "standard_yield", nullable = false, precision = 18, scale = 3)
    private BigDecimal standardYield;

    @Column(name = "instructions", columnDefinition = "TEXT")
    private String instructions;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private RecipeStatus status = RecipeStatus.DRAFT;

    @Column(name = "activated_at")
    private Instant activatedAt;

    @Column(name = "retired_at")
    private Instant retiredAt;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "recipe_id")
    private List<RecipeDetail> details = new ArrayList<>();

    public Recipe(Long productId, int versionNumber, BigDecimal standardYield, String instructions) {
        if (standardYield == null || standardYield.compareTo(BigDecimal.ZERO) <= 0) {
            throw new DomainRuleViolationException("Sản lượng tiêu chuẩn của công thức (standard_yield) phải lớn hơn 0");
        }
        this.productId = productId;
        this.versionNumber = versionNumber;
        this.standardYield = MoneyUtils.roundQuantity(standardYield);
        this.instructions = instructions;
        this.status = RecipeStatus.DRAFT;
    }

    public void addDetail(Long materialId, BigDecimal requiredQuantity) {
        assertNotRetired();
        boolean exists = details.stream().anyMatch(d -> d.getMaterialId().equals(materialId));
        if (exists) {
            throw new DomainRuleViolationException("Nguyên liệu này đã có trong công thức, vui lòng cập nhật số lượng thay vì thêm mới");
        }
        details.add(new RecipeDetail(this.id, materialId, requiredQuantity));
    }

    public void activate() {
        assertNotRetired();
        if (details.isEmpty()) {
            throw new DomainRuleViolationException("Không thể kích hoạt công thức không có nguyên liệu định mức nào");
        }
        this.status = RecipeStatus.ACTIVE;
        this.activatedAt = Instant.now();
    }

    public void retire() {
        this.status = RecipeStatus.RETIRED;
        this.retiredAt = Instant.now();
    }

    public boolean isActive() {
        return this.status == RecipeStatus.ACTIVE;
    }

    private void assertNotRetired() {
        if (this.status == RecipeStatus.RETIRED) {
            throw new DomainRuleViolationException("Công thức đã RETIRED mang tính bất biến kiểm toán, tuyệt đối không được sửa đổi");
        }
    }
}
