package com.chickenhub.config;

import com.chickenhub.catalog.domain.Material;
import com.chickenhub.catalog.domain.Product;
import com.chickenhub.catalog.domain.ProductCategory;
import com.chickenhub.catalog.domain.UnitOfMeasure;
import com.chickenhub.catalog.repository.MaterialRepository;
import com.chickenhub.catalog.repository.ProductCategoryRepository;
import com.chickenhub.catalog.repository.ProductRepository;
import com.chickenhub.catalog.repository.UnitOfMeasureRepository;
import com.chickenhub.identity.domain.Role;
import com.chickenhub.identity.domain.RoleCode;
import com.chickenhub.identity.domain.User;
import com.chickenhub.identity.repository.RoleRepository;
import com.chickenhub.identity.repository.UserRepository;
import com.chickenhub.inventory.material.domain.MaterialBatch;
import com.chickenhub.inventory.material.domain.MaterialInventoryMovement;
import com.chickenhub.inventory.material.domain.MaterialMovementType;
import com.chickenhub.inventory.material.repository.MaterialBatchRepository;
import com.chickenhub.inventory.material.repository.MaterialInventoryMovementRepository;
import com.chickenhub.organization.domain.CentralKitchen;
import com.chickenhub.organization.domain.FranchiseStore;
import com.chickenhub.organization.domain.KitchenWarehouse;
import com.chickenhub.organization.domain.StoreWarehouse;
import com.chickenhub.organization.repository.CentralKitchenRepository;
import com.chickenhub.organization.repository.FranchiseStoreRepository;
import com.chickenhub.organization.repository.KitchenWarehouseRepository;
import com.chickenhub.organization.repository.StoreWarehouseRepository;
import com.chickenhub.recipe.domain.Recipe;
import com.chickenhub.recipe.repository.RecipeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Seeds bootstrap master data on application startup (Roles, Users, Kitchen, Store, Catalog, Recipe).
 * Implemented with idempotent per-entity checks to ensure new accounts (e.g. manager) are always seeded.
 */
@Slf4j
@Component
@Profile("!test")
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final CentralKitchenRepository kitchenRepository;
    private final KitchenWarehouseRepository kitchenWarehouseRepository;
    private final FranchiseStoreRepository storeRepository;
    private final StoreWarehouseRepository storeWarehouseRepository;
    private final UnitOfMeasureRepository uomRepository;
    private final ProductCategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final MaterialRepository materialRepository;
    private final RecipeRepository recipeRepository;
    private final MaterialBatchRepository materialBatchRepository;
    private final MaterialInventoryMovementRepository materialMovementRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        log.info("Checking Master Data Seeder for ChickenHub B2B System...");

        // 1. Seed Roles
        Role adminRole = getOrCreateRole(RoleCode.ADMIN, "Quản trị viên hệ thống", "Toàn quyền quản trị hệ thống");
        Role managerRole = getOrCreateRole(RoleCode.MANAGER, "Quản lý chuỗi cung ứng", "Quản lý xưởng bếp và tài chính");
        Role coordRole = getOrCreateRole(RoleCode.COORDINATOR, "Điều phối viên trung tâm", "Duyệt đơn hàng và điều phối kế hoạch");
        Role kitchenRole = getOrCreateRole(RoleCode.KITCHEN_STAFF, "Nhân viên bếp trung tâm", "Thực thi sản xuất và xuất kho");
        Role storeRole = getOrCreateRole(RoleCode.STORE_STAFF, "Nhân viên cửa hàng nhượng quyền", "Đặt hàng và kiểm đếm nhận hàng");

        // 2. Seed Organization (Kitchen & Store)
        CentralKitchen kitchen = kitchenRepository.findByKitchenCode("CK-01").orElseGet(() -> {
            CentralKitchen ck = kitchenRepository.save(new CentralKitchen(
                    "CK-01",
                    "Bếp Trung Tâm Sài Gòn",
                    "Khu Công Nghiệp Tân Bình, P. Tây Thạnh, Q. Tân Phú, TP. HCM",
                    10.8166,
                    106.6333,
                    "0909123456"
            ));
            kitchenWarehouseRepository.save(new KitchenWarehouse(ck.getId(), "WH-CK-01", "Kho Bếp Trung Tâm Sài Gòn"));
            return ck;
        });

        FranchiseStore store = storeRepository.findByStoreCode("FS-01").orElseGet(() -> {
            FranchiseStore fs = storeRepository.save(new FranchiseStore(
                    "FS-01",
                    "ChickenHub Cửa Hàng Thủ Đức",
                    "Số 1 Võ Văn Ngân, P. Linh Chiểu, TP. Thủ Đức, TP. HCM",
                    "0988777666",
                    "thuduc.store@chickenhub.vn",
                    10.8500,
                    106.7719
            ));
            storeWarehouseRepository.save(new StoreWarehouse(fs.getId(), "WH-FS-01", "Kho Cửa Hàng Thủ Đức"));
            return fs;
        });

        // 3. Seed Users
        String defaultPasswordHash = passwordEncoder.encode("Password123!");

        // Admin
        if (!userRepository.existsByEmail("admin@chickenhub.vn")) {
            User admin = new User("admin@chickenhub.vn", defaultPasswordHash, "Nguyễn Văn Admin", "0901000001", null);
            admin.addRole(adminRole);
            userRepository.save(admin);
            log.info("Seeded user admin@chickenhub.vn");
        }

        // Dedicated Manager
        if (!userRepository.existsByEmail("manager@chickenhub.vn")) {
            User manager = new User("manager@chickenhub.vn", defaultPasswordHash, "Trần Văn Quản Lý", "0901000005", null);
            manager.addRole(managerRole);
            userRepository.save(manager);
            log.info("Seeded user manager@chickenhub.vn");
        }

        // Coordinator
        if (!userRepository.existsByEmail("coordinator@chickenhub.vn")) {
            User coordinator = new User("coordinator@chickenhub.vn", defaultPasswordHash, "Trần Thị Điều Phối", "0901000002", null);
            coordinator.addRole(coordRole);
            userRepository.save(coordinator);
            log.info("Seeded user coordinator@chickenhub.vn");
        }

        // Kitchen Staff
        if (!userRepository.existsByEmail("kitchen@chickenhub.vn")) {
            User kitchenStaff = new User("kitchen@chickenhub.vn", defaultPasswordHash, "Lê Bếp Trưởng", "0901000003", null);
            kitchenStaff.addRole(kitchenRole);
            userRepository.save(kitchenStaff);
            log.info("Seeded user kitchen@chickenhub.vn");
        }

        // Store Staff
        if (!userRepository.existsByEmail("store@chickenhub.vn")) {
            User storeStaff = new User("store@chickenhub.vn", defaultPasswordHash, "Phạm Cửa Hàng", "0901000004", store.getId());
            storeStaff.addRole(storeRole);
            userRepository.save(storeStaff);
            log.info("Seeded user store@chickenhub.vn");
        }

        // 4. Seed Catalog
        UnitOfMeasure uomKg = uomRepository.findByCode("KG").orElseGet(() -> uomRepository.save(new UnitOfMeasure("KG", "Kilogram")));
        UnitOfMeasure uomL = uomRepository.findByCode("L").orElseGet(() -> uomRepository.save(new UnitOfMeasure("L", "Lít")));
        uomRepository.findByCode("PACK").orElseGet(() -> uomRepository.save(new UnitOfMeasure("PACK", "Gói / Thùng")));

        ProductCategory catChicken = categoryRepository.findByName("Gà tẩm ướp bán thành phẩm")
                .orElseGet(() -> categoryRepository.save(new ProductCategory("Gà tẩm ướp bán thành phẩm", "Các món thịt gà đã tẩm ướp đóng gói")));
        categoryRepository.findByName("Sốt & Gia vị")
                .orElseGet(() -> categoryRepository.save(new ProductCategory("Sốt & Gia vị", "Các loại sốt gia truyền")));

        Material matChickenMeat = materialRepository.findByMaterialCode("MAT-CHICKEN-FILLET")
                .orElseGet(() -> materialRepository.save(new Material("MAT-CHICKEN-FILLET", uomKg.getId(), "Thịt ức gà tươi phi lê")));
        Material matCrispyFlour = materialRepository.findByMaterialCode("MAT-CRISPY-FLOUR")
                .orElseGet(() -> materialRepository.save(new Material("MAT-CRISPY-FLOUR", uomKg.getId(), "Bột chiên giòn đặc biệt")));
        Material matCookingOil = materialRepository.findByMaterialCode("MAT-COOKING-OIL")
                .orElseGet(() -> materialRepository.save(new Material("MAT-COOKING-OIL", uomL.getId(), "Dầu thực vật chiên xưởng")));

        Product prdCrispyChicken = productRepository.findByProductCode("PRD-CRISPY-CHICKEN-1KG")
                .orElseGet(() -> productRepository.save(new Product(
                        "PRD-CRISPY-CHICKEN-1KG",
                        catChicken.getId(),
                        uomKg.getId(),
                        "Gà Rán Giòn Cay Tẩm Ướp (Túi 1KG)",
                        "Thịt gà tươi phi lê tẩm ướp sẵn, cấp đông sâu",
                        new BigDecimal("85000.00"),
                        30,
                        14
                )));

        // 5. Seed Active Recipe for Product
        if (recipeRepository.count() == 0) {
            Recipe recipe = new Recipe(prdCrispyChicken.getId(), 1, new BigDecimal("10.000"), "Quy trình tẩm ướp chuẩn 10kg gà phi lê tại xưởng bếp");
            recipe.addDetail(matChickenMeat.getId(), new BigDecimal("10.000"));
            recipe.addDetail(matCrispyFlour.getId(), new BigDecimal("1.500"));
            recipe.addDetail(matCookingOil.getId(), new BigDecimal("0.500"));
            recipe.activate();
            recipeRepository.save(recipe);
        }

        // 6. Seed Sample Material Batches in Kitchen Warehouse for Phase 4 Production Testing
        kitchenWarehouseRepository.findByCentralKitchenId(kitchen.getId()).ifPresent(kitchenWh -> {
            LocalDate today = LocalDate.now();
            seedMaterialBatchIfMissing(kitchenWh.getId(), matChickenMeat.getId(), "MAT-CK-001", today, today.plusDays(14), new BigDecimal("500.000"));
            seedMaterialBatchIfMissing(kitchenWh.getId(), matCrispyFlour.getId(), "MAT-FL-001", today, today.plusDays(90), new BigDecimal("200.000"));
            seedMaterialBatchIfMissing(kitchenWh.getId(), matCookingOil.getId(), "MAT-OL-001", today, today.plusDays(180), new BigDecimal("150.000"));
        });

        log.info("Master Data Seeder check completed! Accounts: admin@chickenhub.vn, manager@chickenhub.vn, coordinator@chickenhub.vn, kitchen@chickenhub.vn, store@chickenhub.vn (Default password: Password123!)");
    }

    private Role getOrCreateRole(RoleCode code, String name, String desc) {
        return roleRepository.findByCode(code).orElseGet(() -> roleRepository.save(new Role(code, name, desc)));
    }

    private void seedMaterialBatchIfMissing(Long warehouseId, Long materialId, String batchNumber,
                                            LocalDate receivedDate, LocalDate expiryDate, BigDecimal qty) {
        if (!materialBatchRepository.existsByKitchenWarehouseIdAndMaterialIdAndBatchNumber(warehouseId, materialId, batchNumber)) {
            MaterialBatch saved = materialBatchRepository.save(
                    new MaterialBatch(warehouseId, materialId, batchNumber, receivedDate, expiryDate, qty)
            );
            materialMovementRepository.save(new MaterialInventoryMovement(
                    saved.getId(), MaterialMovementType.RECEIPT, saved.getReceivedQuantity(),
                    null, 1L, "Bootstrap seed material batch " + batchNumber
            ));
            log.info("Seeded MaterialBatch {} (qty={})", batchNumber, qty);
        }
    }
}
