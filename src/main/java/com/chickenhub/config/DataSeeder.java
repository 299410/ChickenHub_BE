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

/**
 * Seeds bootstrap master data on application startup (Roles, Users, Kitchen, Store, Catalog, Recipe).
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
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        if (roleRepository.count() > 0) {
            log.info("Database already seeded. Skipping initial seeding.");
            return;
        }

        log.info("Starting Master Data Seeder for ChickenHub B2B System...");

        // 1. Seed Roles
        Role adminRole = roleRepository.save(new Role(RoleCode.ADMIN, "Quản trị viên hệ thống", "Toàn quyền quản trị hệ thống"));
        Role managerRole = roleRepository.save(new Role(RoleCode.MANAGER, "Quản lý chuỗi cung ứng", "Quản lý xưởng bếp và tài chính"));
        Role coordRole = roleRepository.save(new Role(RoleCode.COORDINATOR, "Điều phối viên trung tâm", "Duyệt đơn hàng và điều phối kế hoạch"));
        Role kitchenRole = roleRepository.save(new Role(RoleCode.KITCHEN_STAFF, "Nhân viên bếp trung tâm", "Thực thi sản xuất và xuất kho"));
        Role storeRole = roleRepository.save(new Role(RoleCode.STORE_STAFF, "Nhân viên cửa hàng nhượng quyền", "Đặt hàng và kiểm đếm nhận hàng"));

        // 2. Seed Organization (Kitchen & Store)
        CentralKitchen kitchen = kitchenRepository.save(new CentralKitchen(
                "CK-01",
                "Bếp Trung Tâm Sài Gòn",
                "Khu Công Nghiệp Tân Bình, P. Tây Thạnh, Q. Tân Phú, TP. HCM",
                10.8166,
                106.6333,
                "0909123456"
        ));
        kitchenWarehouseRepository.save(new KitchenWarehouse(kitchen.getId(), "WH-CK-01", "Kho Bếp Trung Tâm Sài Gòn"));

        FranchiseStore store = storeRepository.save(new FranchiseStore(
                "FS-01",
                "ChickenHub Cửa Hàng Thủ Đức",
                "Số 1 Võ Văn Ngân, P. Linh Chiểu, TP. Thủ Đức, TP. HCM",
                "0988777666",
                "thuduc.store@chickenhub.vn",
                10.8500,
                106.7719
        ));
        storeWarehouseRepository.save(new StoreWarehouse(store.getId(), "WH-FS-01", "Kho Cửa Hàng Thủ Đức"));

        // 3. Seed Users
        String defaultPasswordHash = passwordEncoder.encode("Password123!");

        User admin = new User("admin@chickenhub.vn", defaultPasswordHash, "Nguyễn Văn Admin", "0901000001", null);
        admin.addRole(adminRole);
        userRepository.save(admin);

        User manager = new User("manager@chickenhub.vn", defaultPasswordHash, "Trần Văn Quản Lý", "0901000005", null);
        manager.addRole(managerRole);
        userRepository.save(manager);

        User coordinator = new User("coordinator@chickenhub.vn", defaultPasswordHash, "Trần Thị Điều Phối", "0901000002", null);
        coordinator.addRole(coordRole);
        userRepository.save(coordinator);

        User kitchenStaff = new User("kitchen@chickenhub.vn", defaultPasswordHash, "Lê Bếp Trưởng", "0901000003", null);
        kitchenStaff.addRole(kitchenRole);
        userRepository.save(kitchenStaff);

        User storeStaff = new User("store@chickenhub.vn", defaultPasswordHash, "Phạm Cửa Hàng", "0901000004", store.getId());
        storeStaff.addRole(storeRole);
        userRepository.save(storeStaff);

        // 4. Seed Catalog
        UnitOfMeasure uomKg = uomRepository.save(new UnitOfMeasure("KG", "Kilogram"));
        UnitOfMeasure uomL = uomRepository.save(new UnitOfMeasure("L", "Lít"));
        uomRepository.save(new UnitOfMeasure("PACK", "Gói / Thùng"));

        ProductCategory catChicken = categoryRepository.save(new ProductCategory("Gà tẩm ướp bán thành phẩm", "Các món thịt gà đã tẩm ướp đóng gói"));
        categoryRepository.save(new ProductCategory("Sốt & Gia vị", "Các loại sốt gia truyền"));

        Material matChickenMeat = materialRepository.save(new Material("MAT-CHICKEN-FILLET", uomKg.getId(), "Thịt ức gà tươi phi lê"));
        Material matCrispyFlour = materialRepository.save(new Material("MAT-CRISPY-FLOUR", uomKg.getId(), "Bột chiên giòn đặc biệt"));
        Material matCookingOil = materialRepository.save(new Material("MAT-COOKING-OIL", uomL.getId(), "Dầu thực vật chiên xưởng"));

        Product prdCrispyChicken = productRepository.save(new Product(
                "PRD-CRISPY-CHICKEN-1KG",
                catChicken.getId(),
                uomKg.getId(),
                "Gà Rán Giòn Cay Tẩm Ướp (Túi 1KG)",
                "Thịt gà tươi phi lê tẩm ướp sẵn, cấp đông sâu",
                new BigDecimal("85000.00"),
                30,
                14
        ));

        // 5. Seed Active Recipe for Product
        Recipe recipe = new Recipe(prdCrispyChicken.getId(), 1, new BigDecimal("10.000"), "Quy trình tẩm ướp chuẩn 10kg gà phi lê tại xưởng bếp");
        recipe.addDetail(matChickenMeat.getId(), new BigDecimal("10.000"));
        recipe.addDetail(matCrispyFlour.getId(), new BigDecimal("1.500"));
        recipe.addDetail(matCookingOil.getId(), new BigDecimal("0.500"));
        recipe.activate();
        recipeRepository.save(recipe);

        log.info("Master Data Seeder completed successfully! Accounts: admin@chickenhub.vn, manager@chickenhub.vn, coordinator@chickenhub.vn, kitchen@chickenhub.vn, store@chickenhub.vn (Password: Password123!)");
    }
}
