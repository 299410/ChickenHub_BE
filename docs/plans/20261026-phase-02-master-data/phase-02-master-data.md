# Phase 02: Master Data & Identity Modules
**Branch:** `feature/phase-02-master-data` (tách từ `feature/phase-01-foundation-setup` hoặc `develop`)  
**Status:** 🟡 Ready to Implement  
**Dependencies:** Phase 01 (Foundation Platform)  

---

## 1. Objective (Mục tiêu của Phase 2)
Xây dựng 4 Business Modules nền tảng cung cấp danh mục dùng chung và quản lý định danh người dùng theo chuẩn Rich Domain Model:
1. **Module `identity`:** Quản lý Người dùng, Vai trò (RBAC), Đăng nhập lấy JWT, Đổi mật khẩu, Phân công nhân viên vào Cửa hàng.
2. **Module `organization`:** Quản lý Bếp trung tâm (`CentralKitchen` & `KitchenWarehouse`) và Hệ thống Cửa hàng nhượng quyền (`FranchiseStore` & `StoreWarehouse`).
3. **Module `catalog`:** Quản lý Đơn vị đo lường (`UnitOfMeasure`), Nhóm sản phẩm (`ProductCategory`), Sản phẩm thành phẩm bán sỉ (`Product` kèm MRSL, Shelf life, Price), và Nguyên liệu thô (`Material`).
4. **Module `recipe`:** Quản lý Công thức sản xuất phiên bản hóa (`Recipe` & `RecipeDetail`), thực thi bất biến chỉ 1 công thức ACTIVE tại một thời điểm cho mỗi sản phẩm.
5. **Data Seeder:** Tự động nạp dữ liệu mẫu ban đầu (5 Roles, Tài khoản Admin/Manager/Coordinator/Store/Kitchen, Đơn vị tính, Danh mục, Bếp trung tâm, Cửa hàng demo) khi khởi chạy server.

---

## 2. Chi Tiết Từng Module

### 2.1. Module `identity`
- **Tables:** `users`, `roles`, `user_roles`
- **Domain Invariants:**
  - `email` là duy nhất toàn hệ thống.
  - 5 Roles cố định: `ADMIN`, `MANAGER`, `COORDINATOR`, `KITCHEN_STAFF`, `STORE_STAFF`.
  - Tài khoản có Role `STORE_STAFF` bắt buộc phải được gắn `store_id`.
  - Không dùng setter công khai: Các hàm nghiệp vụ đóng gói: `user.changePassword(...)`, `user.assignStore(storeId)`, `user.deactivate()`.
- **API Endpoints:**
  - `POST /api/v1/auth/login`: Xác thực email/password, trả về `accessToken` (15m), `refreshToken` (7d), user profile & roles.
  - `POST /api/v1/auth/refresh`: Cấp lại accessToken từ refreshToken hợp lệ.
  - `GET /api/v1/auth/me`: Lấy thông tin user hiện tại.
  - `POST /api/v1/users`: Admin/Manager tạo nhân viên mới.
  - `GET /api/v1/users`: Danh sách nhân viên (phân trang, lọc theo role, store).
  - `PUT /api/v1/users/{id}/status`: Khóa / kích hoạt tài khoản.

---

### 2.2. Module `organization`
- **Tables:** `central_kitchens`, `kitchen_warehouses`, `franchise_stores`, `store_warehouses`
- **Domain Invariants:**
  - `kitchen_code` và `store_code` là duy nhất (VD: `CK-01`, `FS-THUDUC`).
  - Mỗi Bếp trung tâm tự động khởi tạo 1 Kho bếp mặc định (`KitchenWarehouse`).
  - Mỗi Cửa hàng nhượng quyền tự động khởi tạo 1 Kho cửa hàng mặc định (`StoreWarehouse`).
  - Tọa độ địa lý (`latitude`, `longitude`) phục vụ tính khoảng cách và gọi Ahamove sau này.
- **API Endpoints:**
  - `POST /api/v1/kitchens`: Tạo mới bếp trung tâm.
  - `GET /api/v1/kitchens`: Danh sách bếp trung tâm và kho đi kèm.
  - `POST /api/v1/stores`: Tạo mới cửa hàng franchise.
  - `GET /api/v1/stores`: Danh sách cửa hàng (kèm tọa độ, trạng thái hoạt động).
  - `GET /api/v1/stores/{id}`: Chi tiết cửa hàng và kho hàng.

---

### 2.3. Module `catalog`
- **Tables:** `units_of_measure`, `product_categories`, `products`, `materials`
- **Domain Invariants:**
  - `product_code` và `material_code` là duy nhất (VD: `PRD-FRIED-CHICKEN`, `MAT-CHICKEN-MEAT`).
  - `Product`:
    - `shelf_life_days > 0` (Tổng hạn sử dụng, ví dụ gà tẩm ướp đông lạnh là 30 ngày).
    - `minimum_remaining_shelf_life_days >= 0` (**MRSL**: Cửa hàng chỉ nhận hàng nếu còn tối thiểu X ngày hạn dùng).
    - `current_price >= 0` (Giá niêm yết hiện hành cho cửa hàng mua buôn).
  - `Material`: Nguyên liệu thô chỉ dùng trong bếp trung tâm, không có giá bán sỉ cho cửa hàng.
- **API Endpoints:**
  - `GET /api/v1/uoms`: Danh sách đơn vị tính (`KG`, `G`, `L`, `PACK`, `PORTION`).
  - `GET /api/v1/categories`, `POST /api/v1/categories`: Nhóm hàng.
  - `GET /api/v1/products`: Danh sách thành phẩm (kèm giá, MRSL, lọc theo category).
  - `POST /api/v1/products`: Tạo thành phẩm mới.
  - `PUT /api/v1/products/{id}/price`: Cập nhật giá niêm yết (không ảnh hưởng đơn cũ).
  - `GET /api/v1/materials`, `POST /api/v1/materials`: Danh mục nguyên liệu thô.

---

### 2.4. Module `recipe`
- **Tables:** `recipes`, `recipe_details`
- **Domain Invariants:**
  - Mỗi Sản phẩm chỉ có **tối đa 1 Recipe Version ở trạng thái ACTIVE** tại bất kỳ thời điểm nào.
  - Khi kích hoạt (`activate()`) một Version mới: Version ACTIVE cũ tự động chuyển sang `RETIRED`.
  - Recipe đã `RETIRED` là **Bất biến (Immutable)**: Tuyệt đối không được chỉnh sửa số lượng định mức của recipe cũ (để bảo vệ lịch sử sản xuất).
  - Định mức nguyên liệu (`required_quantity > 0`).
- **API Endpoints:**
  - `POST /api/v1/recipes`: Tạo bản thảo công thức mới (Version kế tiếp).
  - `POST /api/v1/recipes/{id}/activate`: Kích hoạt công thức (chuyển phiên bản cũ sang RETIRED).
  - `GET /api/v1/recipes/product/{productId}`: Lấy danh sách các phiên bản công thức của sản phẩm.
  - `GET /api/v1/recipes/product/{productId}/active`: Lấy công thức đang hiệu lực.

---

## 3. Cấu Trúc File Sẽ Tạo Trong Phase 2

```text
BE/src/main/java/com/chickenhub/
│
├── identity/
│   ├── controller/
│   │   ├── AuthController.java
│   │   └── UserController.java
│   ├── domain/
│   │   ├── User.java
│   │   ├── Role.java
│   │   └── RoleCode.java
│   ├── repository/
│   │   ├── UserRepository.java
│   │   └── RoleRepository.java
│   ├── service/
│   │   ├── AuthService.java
│   │   ├── UserService.java
│   │   └── CustomUserDetailsService.java
│   └── dto/
│       ├── LoginRequest.java
│       ├── AuthResponse.java
│       ├── UserCreateRequest.java
│       └── UserResponse.java
│
├── organization/
│   ├── controller/
│   │   ├── KitchenController.java
│   │   └── StoreController.java
│   ├── domain/
│   │   ├── CentralKitchen.java
│   │   ├── KitchenWarehouse.java
│   │   ├── FranchiseStore.java
│   │   └── StoreWarehouse.java
│   ├── repository/
│   │   ├── CentralKitchenRepository.java
│   │   ├── KitchenWarehouseRepository.java
│   │   ├── FranchiseStoreRepository.java
│   │   └── StoreWarehouseRepository.java
│   ├── service/
│   │   ├── KitchenService.java
│   │   └── StoreService.java
│   └── dto/
│       ├── KitchenDto.java
│       └── StoreDto.java
│
├── catalog/
│   ├── controller/
│   │   ├── ProductController.java
│   │   ├── MaterialController.java
│   │   ├── CategoryController.java
│   │   └── UnitOfMeasureController.java
│   ├── domain/
│   │   ├── UnitOfMeasure.java
│   │   ├── ProductCategory.java
│   │   ├── Product.java
│   │   └── Material.java
│   ├── repository/
│   │   ├── UnitOfMeasureRepository.java
│   │   ├── ProductCategoryRepository.java
│   │   ├── ProductRepository.java
│   │   └── MaterialRepository.java
│   ├── service/
│   │   ├── ProductService.java
│   │   └── MaterialService.java
│   └── dto/
│       ├── ProductDto.java
│       └── MaterialDto.java
│
├── recipe/
│   ├── controller/
│   │   └── RecipeController.java
│   ├── domain/
│   │   ├── Recipe.java
│   │   ├── RecipeDetail.java
│   │   └── RecipeStatus.java
│   ├── repository/
│   │   ├── RecipeRepository.java
│   │   └── RecipeDetailRepository.java
│   ├── service/
│   │   └── RecipeService.java
│   └── dto/
│       ├── RecipeCreateRequest.java
│       └── RecipeResponse.java
│
└── config/
    └── DataSeeder.java  # Tự động seed tài khoản admin, demo kitchen, demo store, catalog
```

---

## 4. Git Workflow Thực Hiện Cho Phase 2
1. **Tạo nhánh:**  
   `git checkout -b feature/phase-02-master-data`
2. **Triển khai từng Module:**
   - Step 2.1: Module `identity` & Auth endpoints.
   - Step 2.2: Module `organization` (Kitchen, Store).
   - Step 2.3: Module `catalog` (UoM, Category, Product, Material).
   - Step 2.4: Module `recipe` (Recipe Versioning Aggregate).
   - Step 2.5: `DataSeeder` nạp dữ liệu ban đầu.
3. **Kiểm thử tự động:**
   - `mvn clean compile` $\rightarrow$ Build Success.
   - Viết Integration / Unit Tests kiểm tra:
     - Đăng nhập lấy token thành công.
     - Tạo công thức version 1 $\rightarrow$ Kích hoạt version 2 $\rightarrow$ Verify version 1 tự sang RETIRED và không cho sửa.
4. **Commit & Push:**
   - Commit: `feat(identity): implement user authentication and RBAC`
   - Commit: `feat(organization): implement central kitchen and franchise store`
   - Commit: `feat(catalog): implement products with MRSL and materials`
   - Commit: `feat(recipe): implement recipe versioning aggregate`
   - Push: `git push -u origin feature/phase-02-master-data`
   - Tạo Pull Request vào `develop`.
