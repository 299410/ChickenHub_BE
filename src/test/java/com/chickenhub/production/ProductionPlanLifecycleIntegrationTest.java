package com.chickenhub.production;

import com.chickenhub.catalog.domain.Material;
import com.chickenhub.catalog.domain.Product;
import com.chickenhub.catalog.domain.ProductCategory;
import com.chickenhub.catalog.domain.UnitOfMeasure;
import com.chickenhub.catalog.repository.MaterialRepository;
import com.chickenhub.catalog.repository.ProductCategoryRepository;
import com.chickenhub.catalog.repository.ProductRepository;
import com.chickenhub.catalog.repository.UnitOfMeasureRepository;
import com.chickenhub.inventory.finishedgoods.domain.FinishedGoodsBatch;
import com.chickenhub.inventory.finishedgoods.repository.FinishedGoodsBatchRepository;
import com.chickenhub.inventory.finishedgoods.repository.FinishedGoodsInventoryMovementRepository;
import com.chickenhub.inventory.material.domain.MaterialBatch;
import com.chickenhub.inventory.material.dto.MaterialReceiptRequest;
import com.chickenhub.inventory.material.repository.MaterialBatchRepository;
import com.chickenhub.inventory.material.repository.MaterialInventoryMovementRepository;
import com.chickenhub.inventory.material.repository.MaterialReservationRepository;
import com.chickenhub.inventory.material.service.MaterialInventoryService;
import com.chickenhub.inventory.shared.ReservationStatus;
import com.chickenhub.organization.domain.CentralKitchen;
import com.chickenhub.organization.domain.KitchenWarehouse;
import com.chickenhub.organization.repository.CentralKitchenRepository;
import com.chickenhub.organization.repository.KitchenWarehouseRepository;
import com.chickenhub.production.domain.ProductionPlanStatus;
import com.chickenhub.production.dto.request.CancelProductionPlanRequest;
import com.chickenhub.production.dto.request.CompleteProductionRequest;
import com.chickenhub.production.dto.request.CreateProductionPlanRequest;
import com.chickenhub.production.dto.response.ProductionPlanResponse;
import com.chickenhub.production.service.ProductionPlanService;
import com.chickenhub.recipe.domain.Recipe;
import com.chickenhub.recipe.repository.RecipeRepository;
import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ProductionPlanLifecycleIntegrationTest {

    @Autowired private ProductionPlanService productionPlanService;
    @Autowired private MaterialInventoryService materialInventoryService;
    @Autowired private CentralKitchenRepository kitchenRepository;
    @Autowired private KitchenWarehouseRepository kitchenWarehouseRepository;
    @Autowired private UnitOfMeasureRepository uomRepository;
    @Autowired private ProductCategoryRepository categoryRepository;
    @Autowired private MaterialRepository materialRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private RecipeRepository recipeRepository;
    @Autowired private MaterialBatchRepository materialBatchRepository;
    @Autowired private MaterialReservationRepository materialReservationRepository;
    @Autowired private MaterialInventoryMovementRepository materialMovementRepository;
    @Autowired private FinishedGoodsBatchRepository fgBatchRepository;
    @Autowired private FinishedGoodsInventoryMovementRepository fgMovementRepository;

    private Long warehouseId;
    private Long productId;
    private Long chickenMaterialId;
    private Long flourMaterialId;

    @BeforeEach
    void setUp() {
        CentralKitchen kitchen = kitchenRepository.save(
                new CentralKitchen("CK-TEST", "Test Kitchen", "HCM", 10.8, 106.6, "0900000000"));
        KitchenWarehouse wh = kitchenWarehouseRepository.save(
                new KitchenWarehouse(kitchen.getId(), "WH-CK-TEST", "Test Kitchen WH"));
        this.warehouseId = wh.getId();

        UnitOfMeasure kg = uomRepository.save(new UnitOfMeasure("KG-T", "Kilogram"));
        ProductCategory cat = categoryRepository.save(new ProductCategory("Chicken Test", "Desc"));

        Material chicken = materialRepository.save(new Material("MAT-CK-T", kg.getId(), "Chicken Fillet"));
        Material flour = materialRepository.save(new Material("MAT-FL-T", kg.getId(), "Crispy Flour"));
        this.chickenMaterialId = chicken.getId();
        this.flourMaterialId = flour.getId();

        Product product = productRepository.save(new Product(
                "PRD-CK-T", cat.getId(), kg.getId(), "Crispy Chicken 1KG", "Desc",
                new BigDecimal("85000.00"), 30, 14));
        this.productId = product.getId();

        Recipe recipe = new Recipe(product.getId(), 1, new BigDecimal("10.000"), "Standard 10kg");
        recipe.addDetail(chicken.getId(), new BigDecimal("10.000"));
        recipe.addDetail(flour.getId(), new BigDecimal("2.000"));
        recipe.activate();
        recipeRepository.save(recipe);

        // Seed 2 FEFO batches for chicken: earlier expiry (15kg) + later expiry (50kg)
        LocalDate today = LocalDate.now();
        receiveBatch(chicken.getId(), "CK-EARLY", today, today.plusDays(5), new BigDecimal("15.000"));
        receiveBatch(chicken.getId(), "CK-LATE", today, today.plusDays(20), new BigDecimal("50.000"));
        receiveBatch(flour.getId(), "FL-01", today, today.plusDays(60), new BigDecimal("30.000"));
    }

    private void receiveBatch(Long materialId, String batchNo, LocalDate received, LocalDate expiry, BigDecimal qty) {
        MaterialReceiptRequest req = new MaterialReceiptRequest();
        req.setKitchenWarehouseId(warehouseId);
        req.setMaterialId(materialId);
        req.setBatchNumber(batchNo);
        req.setReceivedDate(received);
        req.setExpiryDate(expiry);
        req.setReceivedQuantity(qty);
        materialInventoryService.receiveMaterialBatch(req, 1L);
    }

    @Test
    @DisplayName("End-to-End Phase 4: Create -> Reserve (FEFO split) -> Mark Ready -> Start (Physical Deduction) -> Complete (FG Batch)")
    void fullProductionExecutionEndToEnd() {
        LocalDate plannedDate = LocalDate.now().plusDays(1);

        // 1. Create Plan for 20kg -> needs 20kg chicken (15kg CK-EARLY + 5kg CK-LATE) and 4kg flour
        CreateProductionPlanRequest createReq = new CreateProductionPlanRequest();
        createReq.setKitchenWarehouseId(warehouseId);
        createReq.setProductId(productId);
        createReq.setPlannedQuantity(new BigDecimal("20.000"));
        createReq.setPlannedDate(plannedDate);

        ProductionPlanResponse created = productionPlanService.createPlan(createReq, 10L, false);
        assertThat(created.getStatus()).isEqualTo(ProductionPlanStatus.PLANNED);
        assertThat(created.getMaterialRequirements()).hasSize(2);

        // 2. Reserve Materials (FEFO)
        ProductionPlanResponse reserved = productionPlanService.reserveMaterials(created.getId());
        assertThat(reserved.isMaterialsReserved()).isTrue();

        List<MaterialBatch> chickenBatches = materialBatchRepository.searchBatches(warehouseId, chickenMaterialId);
        // CK-EARLY (15kg) fully reserved, onHand still 15kg (OBR-07)
        assertThat(chickenBatches.get(0).getBatchNumber()).isEqualTo("CK-EARLY");
        assertThat(chickenBatches.get(0).getOnHandQuantity()).isEqualByComparingTo("15.000");
        assertThat(chickenBatches.get(0).getReservedQuantity()).isEqualByComparingTo("15.000");
        // CK-LATE (50kg) reserved 5kg
        assertThat(chickenBatches.get(1).getBatchNumber()).isEqualTo("CK-LATE");
        assertThat(chickenBatches.get(1).getReservedQuantity()).isEqualByComparingTo("5.000");

        // 3. Mark Ready
        ProductionPlanResponse ready = productionPlanService.markReady(created.getId());
        assertThat(ready.getStatus()).isEqualTo(ProductionPlanStatus.READY_TO_PRODUCE);

        // 4. Start Production -> physical deduction
        ProductionPlanResponse started = productionPlanService.startProduction(created.getId(), 20L);
        assertThat(started.getStatus()).isEqualTo(ProductionPlanStatus.IN_PRODUCTION);

        List<MaterialBatch> afterStartChicken = materialBatchRepository.searchBatches(warehouseId, chickenMaterialId);
        assertThat(afterStartChicken.get(0).getOnHandQuantity()).isEqualByComparingTo("0.000");
        assertThat(afterStartChicken.get(0).getReservedQuantity()).isEqualByComparingTo("0.000");
        assertThat(afterStartChicken.get(1).getOnHandQuantity()).isEqualByComparingTo("45.000");
        assertThat(afterStartChicken.get(1).getReservedQuantity()).isEqualByComparingTo("0.000");

        assertThat(materialReservationRepository.findByProductionPlanIdAndStatus(created.getId(), ReservationStatus.CONSUMED))
                .hasSize(3);
        assertThat(materialMovementRepository.findByProductionPlanIdOrderByOccurredAtDesc(created.getId()))
                .hasSize(3);

        // 5. Complete Production -> creates FinishedGoodsBatch with shelfLifeDays = 30
        CompleteProductionRequest completeReq = new CompleteProductionRequest();
        completeReq.setActualQuantity(new BigDecimal("19.800"));
        completeReq.setProductionDate(plannedDate);

        ProductionPlanResponse completed = productionPlanService.completeProduction(created.getId(), completeReq, 20L);
        assertThat(completed.getStatus()).isEqualTo(ProductionPlanStatus.COMPLETED);
        assertThat(completed.getActualQuantity()).isEqualByComparingTo("19.800");
        assertThat(completed.getCreatedFinishedGoodsBatch()).isNotNull();
        assertThat(completed.getCreatedFinishedGoodsBatch().expiryDate()).isEqualTo(plannedDate.plusDays(30));

        List<FinishedGoodsBatch> fgBatches = fgBatchRepository.searchBatches(warehouseId, productId);
        assertThat(fgBatches).hasSize(1);
        assertThat(fgBatches.get(0).getOnHandQuantity()).isEqualByComparingTo("19.800");
        assertThat(fgMovementRepository.findByFinishedGoodsBatchIdOrderByOccurredAtDesc(fgBatches.get(0).getId()))
                .hasSize(1);
    }

    @Test
    @DisplayName("Cancel READY_TO_PRODUCE plan releases all active MaterialReservations back to available pool")
    void cancelPlanReleasesReservations() {
        CreateProductionPlanRequest createReq = new CreateProductionPlanRequest();
        createReq.setKitchenWarehouseId(warehouseId);
        createReq.setProductId(productId);
        createReq.setPlannedQuantity(new BigDecimal("10.000"));
        createReq.setPlannedDate(LocalDate.now().plusDays(1));

        ProductionPlanResponse created = productionPlanService.createPlan(createReq, 10L, false);
        productionPlanService.reserveMaterials(created.getId());
        productionPlanService.markReady(created.getId());

        CancelProductionPlanRequest cancelReq = new CancelProductionPlanRequest();
        cancelReq.setReason("Tạm hoãn lịch sản xuất");
        ProductionPlanResponse cancelled = productionPlanService.cancelPlan(created.getId(), cancelReq);

        assertThat(cancelled.getStatus()).isEqualTo(ProductionPlanStatus.CANCELLED);
        assertThat(materialReservationRepository.findByProductionPlanIdAndStatus(created.getId(), ReservationStatus.RELEASED))
                .hasSize(2);

        List<MaterialBatch> chickenBatches = materialBatchRepository.searchBatches(warehouseId, chickenMaterialId);
        assertThat(chickenBatches.get(0).getReservedQuantity()).isEqualByComparingTo("0.000");
        assertThat(chickenBatches.get(0).getAvailableQuantity()).isEqualByComparingTo("15.000");
    }

    @Test
    @DisplayName("OBR-04: Capacity guardrail blocks Coordinator exceeding 500kg/day, allows Manager with overrideReason")
    void capacityGuardrailAndManagerOverride() {
        CreateProductionPlanRequest hugeReq = new CreateProductionPlanRequest();
        hugeReq.setKitchenWarehouseId(warehouseId);
        hugeReq.setProductId(productId);
        hugeReq.setPlannedQuantity(new BigDecimal("600.000"));
        hugeReq.setPlannedDate(LocalDate.now().plusDays(2));

        assertThatThrownBy(() -> productionPlanService.createPlan(hugeReq, 10L, false))
                .isInstanceOf(BaseException.class)
                .extracting(e -> ((BaseException) e).getErrorCode())
                .isEqualTo(ErrorCode.PRODUCTION_CAPACITY_EXCEEDED);

        hugeReq.setCapacityOverrideReason("Tăng ca dịp lễ cuối tuần");
        ProductionPlanResponse overridden = productionPlanService.createPlan(hugeReq, 1L, true);
        assertThat(overridden.isCapacityOverridden()).isTrue();
        assertThat(overridden.getCapacityOverrideReason()).isEqualTo("Tăng ca dịp lễ cuối tuần");
    }
}
