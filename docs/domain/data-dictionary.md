# Từ điển Dữ liệu & Thiết kế Thực thể (Data Dictionary & Schema Specification)

> **Document ID:** CH-DATA-MVP-2026.10  
> **Nguồn gốc:** Đối chiếu trực tiếp từ Section 6 của `ChickenHub Documentation/CHICKENHUB — DOMAIN & DATA DESIGN SPECIFICATION.docx`

---

## 1. Quy ước Thiết kế Cơ sở Dữ liệu (PostgreSQL Conventions)

| Hạng mục | Quy ước chuẩn | Ví dụ |
|---|---|---|
| **Primary Key** | `BIGINT GENERATED ALWAYS AS IDENTITY` | `id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY` |
| **Foreign Key** | Tên bảng số ít + `_id` | `store_id`, `product_id`, `shipment_id` |
| **Tên bảng** | Chữ thường, số nhiều, snake_case | `store_orders`, `material_batches`, `invoices` |
| **Số lượng (Quantity)** | `NUMERIC(18,3)` | Trọng lượng (kg), thể tích (lít), đơn vị hộp |
| **Tiền tệ (Money)** | `NUMERIC(18,2)` | Đơn giá, thành tiền (VND) |
| **Ngày nghiệp vụ** | `DATE` | `requested_delivery_date`, `expiry_date` |
| **Thời gian hệ thống** | `TIMESTAMPTZ` (UTC / GMT+7) | `created_at`, `submitted_at`, `approved_at` |
| **Trạng thái / Enum** | `VARCHAR(30)` | Tránh dùng PostgreSQL Native Enum để dễ migrate |
| **Khóa lạc quan** | `version BIGINT NOT NULL DEFAULT 1` | Kiểm soát đồng thời (Optimistic Locking) |

---

## 2. Chi tiết Cấu trúc Bảng theo Module

### 2.1 Identity & Access (`identity`)
- **`users`**: `id`, `email (UNIQUE)`, `password_hash`, `full_name`, `store_id (FK nullable)`, `status`, `version`, `created_at`, `updated_at`
- **`roles`**: `id`, `code (UNIQUE: ADMIN, MANAGER, COORDINATOR, KITCHEN_STAFF, STORE_STAFF)`, `name`, `description`
- **`user_roles`**: `user_id (FK)`, `role_id (FK)` — `PRIMARY KEY (user_id, role_id)`

### 2.2 Organization (`organization`)
- **`central_kitchens`**: `id`, `kitchen_code (UNIQUE)`, `name`, `address`, `latitude`, `longitude`, `status`, `created_at`
- **`kitchen_warehouses`**: `id`, `central_kitchen_id (FK UNIQUE)`, `name`, `status`, `created_at`
- **`franchise_stores`**: `id`, `store_code (UNIQUE)`, `name`, `address`, `latitude`, `longitude`, `status`, `created_at`
- **`store_warehouses`**: `id`, `franchise_store_id (FK UNIQUE)`, `name`, `status`, `created_at`

### 2.3 Catalog & Recipe (`catalog`, `recipe`)
- **`units_of_measure`**: `id`, `code (UNIQUE: KG, G, L, ML, PACK, BOTTLE)`, `name`
- **`product_categories`**: `id`, `name`, `description`, `is_active`
- **`products`**:
  - `id`, `product_code (UNIQUE)`, `category_id (FK)`, `uom_id (FK)`, `name`, `description`
  - `current_price NUMERIC(18,2) CHECK (current_price >= 0)`
  - `shelf_life_days INT CHECK (shelf_life_days > 0)`
  - `minimum_remaining_shelf_life_days INT CHECK (minimum_remaining_shelf_life_days >= 0)` (MRSL)
  - `status VARCHAR(30)`, `orderable BOOLEAN DEFAULT TRUE`, `version`, `created_at`, `updated_at`
- **`materials`**: `id`, `material_code (UNIQUE)`, `uom_id (FK)`, `name`, `status`, `version`, `created_at`
- **`recipes`**: `id`, `product_id (FK)`, `version_number INT`, `standard_yield NUMERIC(18,3)`, `instructions TEXT`, `status (ACTIVE, RETIRED)`, `activated_at`, `retired_at` — `UNIQUE (product_id, version_number)`
- **`recipe_details`**: `id`, `recipe_id (FK)`, `material_id (FK)`, `required_quantity NUMERIC(18,3)` — `UNIQUE (recipe_id, material_id)`

### 2.4 Ordering (`ordering`)
- **`store_orders`**:
  - `id`, `order_number VARCHAR(50) UNIQUE`, `store_id (FK)`
  - `requested_delivery_date DATE`, `status VARCHAR(30)`
  - `created_by (FK)`, `submitted_at`, `review_started_at`, `approved_at`, `completed_at`, `cancelled_at`
  - `version BIGINT DEFAULT 1`, `created_at`, `updated_at`
- **`store_order_items`**:
  - `id`, `order_id (FK)`, `product_id (FK)`, `uom_id (FK)`
  - `requested_quantity NUMERIC(18,3) CHECK (requested_quantity > 0)`
  - `approved_quantity NUMERIC(18,3) CHECK (approved_quantity >= 0 AND approved_quantity <= requested_quantity)`
  - `unit_price_snapshot NUMERIC(18,2)` (Chốt cứng khi duyệt đơn)
  - `UNIQUE (order_id, product_id)`
- **`store_order_status_history`**: `id`, `order_id (FK)`, `from_status`, `to_status`, `changed_by (FK)`, `reason`, `changed_at`

### 2.5 Production (`production`)
- **`production_plans`**:
  - `id`, `plan_number VARCHAR(50) UNIQUE`, `kitchen_warehouse_id (FK)`, `product_id (FK)`, `recipe_id (FK)`
  - `planned_quantity NUMERIC(18,3) CHECK (planned_quantity > 0)`, `actual_quantity NUMERIC(18,3)`
  - `planned_date DATE`, `status VARCHAR(30)`, `created_by (FK)`
  - `started_at`, `completed_at`, `cancelled_at`, `version`, `created_at`, `updated_at`
- **`production_plan_allocations`**: `id`, `production_plan_id (FK)`, `store_order_item_id (FK)`, `allocated_quantity NUMERIC(18,3)` — `UNIQUE (production_plan_id, store_order_item_id)`
- **`material_requirements`**: `id`, `production_plan_id (FK)`, `material_id (FK)`, `required_quantity NUMERIC(18,3)` — `UNIQUE (production_plan_id, material_id)`

### 2.6 Inventory (`inventory`)
- **`material_batches`**:
  - `id`, `kitchen_warehouse_id (FK)`, `material_id (FK)`, `batch_number VARCHAR(50)`
  - `received_date DATE`, `expiry_date DATE CHECK (expiry_date >= received_date)`
  - `received_quantity NUMERIC(18,3)`, `on_hand_quantity NUMERIC(18,3) CHECK (on_hand_quantity >= 0)`
  - `reserved_quantity NUMERIC(18,3) CHECK (reserved_quantity >= 0 AND reserved_quantity <= on_hand_quantity)`
  - `version`, `created_at`, `updated_at` — `UNIQUE (kitchen_warehouse_id, material_id, batch_number)`
- **`material_reservations`**: `id`, `production_plan_id (FK)`, `material_batch_id (FK)`, `reserved_quantity NUMERIC(18,3)`, `status (ACTIVE, CONSUMED, RELEASED)`, `created_at`
- **`material_inventory_movements`**: `id`, `material_batch_id (FK)`, `movement_type (RECEIPT, PRODUCTION_ISSUE, RETURN, ADJUSTMENT_IN, ADJUSTMENT_OUT, DISPOSAL)`, `quantity NUMERIC(18,3)`, `production_plan_id (FK nullable)`, `performed_by (FK)`, `occurred_at`, `note`
- **`finished_goods_batches`**:
  - `id`, `kitchen_warehouse_id (FK)`, `production_plan_id (FK)`, `product_id (FK)`, `batch_number VARCHAR(50)`
  - `production_date DATE`, `expiry_date DATE CHECK (expiry_date >= production_date)`
  - `produced_quantity NUMERIC(18,3)`, `on_hand_quantity NUMERIC(18,3) CHECK (on_hand_quantity >= 0)`
  - `reserved_quantity NUMERIC(18,3) CHECK (reserved_quantity >= 0 AND reserved_quantity <= on_hand_quantity)`
  - `version`, `created_at`, `updated_at`
- **`finished_goods_reservations`**: `id`, `store_order_item_id (FK)`, `finished_goods_batch_id (FK)`, `reserved_quantity NUMERIC(18,3)`, `status (ACTIVE, CONSUMED, RELEASED)`, `created_at`
- **`finished_goods_inventory_movements`**: `id`, `finished_goods_batch_id (FK)`, `movement_type (PRODUCTION_OUTPUT, SHIPMENT_OUTBOUND, RETURN, ADJUSTMENT_IN, ADJUSTMENT_OUT, DISPOSAL)`, `quantity NUMERIC(18,3)`, `shipment_id (FK nullable)`, `performed_by (FK)`, `occurred_at`, `note`
- **`store_inventory_batches`**: `id`, `store_warehouse_id (FK)`, `source_finished_goods_batch_id (FK)`, `on_hand_quantity NUMERIC(18,3) CHECK (on_hand_quantity >= 0)`, `version`, `created_at`, `updated_at` — `UNIQUE (store_warehouse_id, source_finished_goods_batch_id)`
- **`store_inventory_movements`**: `id`, `store_inventory_batch_id (FK)`, `movement_type (STORE_RECEIPT, ACCEPT_EXTRA, ADJUSTMENT_IN, ADJUSTMENT_OUT, DISPOSAL)`, `quantity NUMERIC(18,3)`, `receiving_item_id (FK nullable)`, `discrepancy_id (FK nullable)`, `performed_by (FK)`, `occurred_at`, `note`

### 2.7 Shipment & Receiving (`shipment`, `receiving`)
- **`shipments`**:
  - `id`, `shipment_number VARCHAR(50) UNIQUE`, `source_kitchen_warehouse_id (FK)`, `destination_store_warehouse_id (FK)`
  - `planned_delivery_date DATE`, `status VARCHAR(30)`, `delivery_provider (AHAMOVE, INTERNAL)`
  - `provider_delivery_id VARCHAR(100)`, `provider_status VARCHAR(50)`
  - `created_by (FK)`, `dispatched_at`, `delivered_at`, `version`, `created_at`
- **`shipment_items`**: `id`, `shipment_id (FK)`, `store_order_item_id (FK)`, `finished_goods_batch_id (FK)`, `shipped_quantity NUMERIC(18,3)`
- **`receivings`**: `id`, `shipment_id (FK UNIQUE)`, `status (PENDING, INSPECTING, COMPLETED)`, `received_by (FK)`, `started_at`, `completed_at`, `version`, `created_at`
- **`receiving_items`**:
  - `id`, `receiving_id (FK)`, `shipment_item_id (FK UNIQUE)`
  - `received_quantity NUMERIC(18,3)`, `accepted_quantity NUMERIC(18,3)`, `rejected_quantity NUMERIC(18,3)`
  - `CHECK (accepted_quantity + rejected_quantity = received_quantity)`
- **`discrepancies`**:
  - `id`, `receiving_item_id (FK)`, `type (MISSING, DAMAGED, EXCESS, WRONG_PRODUCT)`, `status (OPEN, UNDER_REVIEW, RESOLVED)`
  - `quantity NUMERIC(18,3) CHECK (quantity > 0)`, `reason TEXT`
  - `responsible_party (KITCHEN, DELIVERY_PROVIDER, STORE, OTHER)`
  - `resolution_type (REPLACEMENT, RETURN, CREDIT, BILLING_ADJUSTMENT, ACCEPT_EXTRA, CLOSE_SHORTFALL)`
  - `resolution_note TEXT`, `resolved_by (FK)`, `resolved_at`, `created_at`
- **`fulfillment_settlements`**: `id`, `store_order_item_id (FK)`, `discrepancy_id (FK nullable)`, `settled_shortfall_quantity NUMERIC(18,3)`, `settlement_type (CLOSE_SHORTFALL, CREDIT_AND_CLOSE, NO_REPLACEMENT)`, `reason TEXT`, `approved_by (FK)`, `approved_at`, `created_at`

### 2.8 Billing & Payment (`billing`, `payment`)
- **`billable_transactions`**: `id`, `store_id (FK)`, `store_order_item_id (FK)`, `receiving_item_id (FK)`, `accepted_quantity NUMERIC(18,3)`, `unit_price_snapshot NUMERIC(18,2)`, `amount NUMERIC(18,2) GENERATED / CALCULATED`, `invoice_id (FK nullable)`, `created_at`
- **`invoices`**:
  - `id`, `invoice_number VARCHAR(50) UNIQUE`, `store_id (FK)`, `receiving_id (FK UNIQUE)`, `billing_statement_id (FK nullable)`
  - `invoice_date DATE`, `due_date DATE`, `subtotal NUMERIC(18,2)`, `adjustment_total NUMERIC(18,2)`, `total_amount NUMERIC(18,2)`
  - `status (DRAFT, ISSUED, PARTIALLY_PAID, PAID, OVERDUE, CANCELLED)`, `issued_at`, `version`, `created_at`
- **`billing_adjustments`**: `id`, `invoice_id (FK)`, `discrepancy_id (FK nullable)`, `type (CREDIT, DEBIT, CORRECTION)`, `amount NUMERIC(18,2)`, `reason TEXT`, `created_by (FK)`, `created_at`
- **`billing_statements`**: `id`, `statement_number VARCHAR(50) UNIQUE`, `store_id (FK)`, `period_start DATE`, `period_end DATE`, `status (OPEN, ISSUED, CLOSED)`, `issued_at`, `closed_at`, `created_at` — `UNIQUE (store_id, period_start, period_end)`
- **`payments`**: `id`, `invoice_id (FK)`, `amount NUMERIC(18,2) CHECK (amount > 0)`, `payment_method (BANK_TRANSFER, VNPAY)`, `status (PENDING_CONFIRMATION, CONFIRMED, REJECTED)`, `transaction_reference VARCHAR(100) UNIQUE`, `provider_transaction_id VARCHAR(100)`, `paid_at`, `confirmed_at`, `confirmed_by (FK)`, `version`, `created_at`

---

## 3. Quy tắc Lưu trữ Giá trị (Persisted Snapshots vs Derived Values)

| Giá trị | Phương thức lưu trữ | Lý do |
|---|---|---|
| `unit_price_snapshot` | **Bắt buộc Snapshot** | Giá sản phẩm có thể thay đổi trong tương lai; hóa đơn và đơn hàng cũ phải giữ nguyên giá gốc lúc duyệt. |
| `material_requirement.required_quantity` | **Bắt buộc Snapshot** | Công thức Recipe có thể sửa đổi; Kế hoạch sản xuất cũ không được tính lại định mức. |
| `invoice.total_amount` | **Bắt buộc Snapshot** | Số tiền hóa đơn đóng băng lúc `ISSUED` để làm chứng từ pháp lý và kế toán. |
| `Available Stock` | **Tính toán động (Derived)** | `Available = OnHand - Reserved`. Không lưu cứng để tránh bất đồng bộ. |
| `Invoice Paid Amount` | **Tính toán động (Derived)** | `Paid Amount = SUM(Payment.amount WHERE status = 'CONFIRMED')`. |
| `Invoice Outstanding` | **Tính toán động (Derived)** | `Outstanding = Invoice.total_amount - Paid Amount`. |
| `Fulfilled Quantity` | **Tính toán động (Derived)** | `Fulfilled = SUM(ReceivingItem.accepted_quantity) + SUM(SettledShortfall)`. |
