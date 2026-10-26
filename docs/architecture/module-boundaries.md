# Architecture: Business Module Boundaries

Tài liệu này xác định ranh giới (Boundaries) và trách nhiệm (Responsibilities) của các Business Module trong hệ thống ChickenHub Backend theo mô hình **Modular Monolith (Business-Module-First)**.

---

## 1. Nguyên tắc cốt lõi

> **Chia theo nghiệp vụ trước, chia theo technical layer sau.**

Mỗi module sở hữu dữ liệu (Entities / Tables) và logic nghiệp vụ của riêng nó. Không module nào được phép trực tiếp sửa đổi dữ liệu thuộc quyền sở hữu của module khác.

---

## 2. Danh mục Modules & Trách nhiệm

```text
com.chickenhub/
│
├── PLATFORM / COMMON
│   ├── config/             Global technical configuration (JPA, Jackson, OpenAPI, Web, CORS)
│   ├── security/           JWT, Authentication, Authorization, RBAC, UserContext
│   └── shared/             Cross-cutting concerns: BusinessException, GlobalExceptionHandler, ApiResponse
│
├── BUSINESS MODULES
│   ├── identity/           Quản lý tài khoản User, Role, Phân quyền RBAC
│   ├── organization/       Quản lý Bếp trung tâm (CentralKitchen), Cửa hàng nhượng quyền (FranchiseStore), Kho độc lập
│   ├── catalog/            Danh mục Sản phẩm (Product), Nguyên liệu (Material), Danh mục (Category), Đơn vị tính (UOM)
│   ├── recipe/             Công thức sản xuất (Recipe, RecipeDetail - BOM đa phiên bản)
│   ├── ordering/           Đơn đặt hàng (StoreOrder, StoreOrderItem), Xét duyệt, Chốt snapshot giá
│   ├── production/         Kế hoạch sản xuất (ProductionPlan, Allocation, MaterialRequirement)
│   ├── inventory/          Quản lý Kho đa tầng
│   │   ├── material/       Kho Nguyên liệu Bếp: Lô (Batch), Đặt chỗ (Reservation), Biến động (Movement Ledger)
│   │   ├── finishedgoods/  Kho Thành phẩm Bếp: Lô (Batch), Đặt chỗ, FEFO & MRSL Engine, Biến động
│   │   └── store/          Kho Cửa hàng: Lô (StoreInventoryBatch), Biến động (StoreReceipt, AcceptExtra)
│   ├── shipment/           Vận chuyển: Shipment, ShipmentItem, Xuất kho (Dispatch), Tracking giao nhận
│   ├── receiving/          Nhận hàng: Kiểm thử (ReceivingItem), Bất thường (Discrepancy), Đóng thiếu hụt (FulfillmentSettlement)
│   ├── billing/            Tài chính: Giao dịch phát sinh (BillableTransaction), Hóa đơn (Invoice), Điều chỉnh (Adjustment), Bảng kê (Statement)
│   ├── payment/            Thanh toán: Giao dịch thanh toán (Payment), Phương thức (PaymentMethod), Trạng thái
│   └── policy/             Chính sách vận hành: Cut-off time, Safety Stock, Capacity trần, Payment Term
│
└── INTEGRATION
    ├── ahamove/            Ahamove Client, Webhook Controller, Delivery Adapter
    ├── goong/              Goong Maps Geocoding & Distance Calculation
    ├── vnpay/              VNPay Payment Gateway Integration
    └── notification/       Email Worker, SMTP Service, Mailgun/Thymeleaf templates
```

---

## 3. Ranh giới giao tiếp giữa các Module (Cross-Module Communication)

### 3.1 Quy tắc cấm kỵ (Hard Invariants)
1. **KHÔNG** import Repository của module khác để gọi `save()`, `delete()`, hoặc query trực tiếp bảng ngoại lai.
2. **KHÔNG** dùng Entity của module khác làm tham số truyền vào API công khai giữa các module (dùng DTO hoặc Primitive Type).
3. **KHÔNG** đặt logic xử lý nghiệp vụ vào Controller.

### 3.2 Các kênh giao tiếp hợp lệ
- **Public Query Service**: Module A gọi interface `QueryService` do Module B cung cấp (chỉ đọc, trả về DTO).
  - Ví dụ: `ProductionPlanService` gọi `OrderQueryService.getApprovedItem(id)` để lấy thông tin đơn hàng đã duyệt.
- **Application Orchestrator**: Service tầng ứng dụng điều phối các service của từng module độc lập.
  - Ví dụ: `CompleteReceivingService` điều phối:
    1. `StoreInventoryService.recordReceipt(items)` -> Tăng kho cửa hàng theo Accepted Quantity.
    2. `BillingService.createBillableTransaction(items)` -> Ghi nhận nghĩa vụ tài chính.
    3. `StoreOrderService.evaluateFulfillment(orderId)` -> Cập nhật tiến độ hoàn tất đơn hàng.
- **Domain Events**: Bắn sự kiện nội bộ để các module khác phản ứng không đồng bộ (Decoupled Async Listeners).

---

## 4. Cấu trúc chuẩn bên trong mỗi Business Module

```text
<module>/
├── controller/         HTTP REST Endpoints (chỉ mapping request/response, check auth)
├── service/            Application Orchestration & Transaction Boundary (@Transactional)
├── domain/             Aggregate Root, Entities, Invariants, Enums, Domain Events
├── repository/         Spring Data JPA Interfaces
├── dto/
│   ├── request/        Request DTOs (Record preferred)
│   └── response/       Response DTOs (Record preferred)
├── mapper/             Entity <-> DTO Mapping (MapStruct / manual mapper)
└── exception/          Business Exceptions kế thừa từ shared BusinessException
```
