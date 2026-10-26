# Mô hình Miền & Ranh giới Đóng gói (Domain Model & Aggregate Boundaries)

> **Document ID:** CH-MODEL-MVP-2026.10  
> **Nguồn gốc:** Đối chiếu trực tiếp từ Section 4 & Section 5 của `ChickenHub Documentation/CHICKENHUB — DOMAIN & DATA DESIGN SPECIFICATION.docx`

---

## 1. 8 Aggregate Cốt lõi & Ranh giới Đóng gói (Aggregate Boundaries)

Hệ thống ChickenHub được thiết kế xoay quanh 8 Aggregate chính. Mọi thao tác thay đổi trạng thái của các thực thể con **BẮT BUỘC PHẢI THỰC HIỆN THÔNG QUA AGGREGATE ROOT**.

```mermaid
classDiagram
    direction TB
    
    class StoreOrder {
        +Long id
        +String orderNumber
        +Long storeId
        +LocalDate requestedDeliveryDate
        +OrderStatus status
        +submit()
        +startReview()
        +approve(items)
        +cancel()
    }
    class StoreOrderItem {
        +Long id
        +Long productId
        +BigDecimal requestedQuantity
        +BigDecimal approvedQuantity
        +BigDecimal unitPriceSnapshot
    }
    StoreOrder "1" *-- "many" StoreOrderItem
    
    class ProductionPlan {
        +Long id
        +String planNumber
        +Long productId
        +Long recipeId
        +BigDecimal plannedQuantity
        +BigDecimal actualQuantity
        +ProductionPlanStatus status
        +markReady()
        +startProduction()
        +completeProduction()
    }
    class MaterialRequirement {
        +Long materialId
        +BigDecimal requiredQuantity
    }
    class ProductionPlanAllocation {
        +Long storeOrderItemId
        +BigDecimal allocatedQuantity
    }
    ProductionPlan "1" *-- "many" MaterialRequirement
    ProductionPlan "1" *-- "many" ProductionPlanAllocation
    
    class MaterialBatch {
        +Long id
        +String batchNumber
        +LocalDate expiryDate
        +BigDecimal onHandQuantity
        +BigDecimal reservedQuantity
        +reserve(quantity)
        +release(quantity)
        +consume(quantity)
    }
    
    class FinishedGoodsBatch {
        +Long id
        +String batchNumber
        +LocalDate productionDate
        +LocalDate expiryDate
        +BigDecimal onHandQuantity
        +BigDecimal reservedQuantity
        +reserve(quantity)
        +dispatch(quantity)
    }
    
    class Shipment {
        +Long id
        +String shipmentNumber
        +Long destinationStoreId
        +ShipmentStatus status
        +dispatch()
        +deliver()
    }
    class ShipmentItem {
        +Long storeOrderItemId
        +Long finishedGoodsBatchId
        +BigDecimal shippedQuantity
    }
    Shipment "1" *-- "many" ShipmentItem
    
    class Receiving {
        +Long id
        +Long shipmentId
        +ReceivingStatus status
        +inspectItem(itemId, accepted, rejected)
        +completeReceiving()
    }
    class ReceivingItem {
        +Long shipmentItemId
        +BigDecimal receivedQuantity
        +BigDecimal acceptedQuantity
        +BigDecimal rejectedQuantity
    }
    class Discrepancy {
        +DiscrepancyType type
        +BigDecimal quantity
        +ResponsibleParty responsibleParty
        +ResolutionType resolutionType
    }
    class FulfillmentSettlement {
        +Long storeOrderItemId
        +BigDecimal settledShortfallQuantity
        +SettlementType settlementType
    }
    Receiving "1" *-- "many" ReceivingItem
    ReceivingItem "1" *-- "0..many" Discrepancy
    Receiving "1" *-- "0..many" FulfillmentSettlement
    
    class StoreInventoryBatch {
        +Long id
        +Long storeWarehouseId
        +Long sourceFinishedGoodsBatchId
        +BigDecimal onHandQuantity
        +recordReceipt(quantity)
    }
    
    class Invoice {
        +Long id
        +String invoiceNumber
        +Long receivingId
        +BigDecimal totalAmount
        +InvoiceStatus status
        +issue()
        +recordPayment(amount)
    }
    class BillableTransaction {
        +Long receivingItemId
        +BigDecimal acceptedQuantity
        +BigDecimal unitPriceSnapshot
        +BigDecimal amount
    }
    Invoice "1" *-- "many" BillableTransaction
```

---

## 2. Chi tiết 8 Aggregate

### 2.1 Aggregate 1: StoreOrder Aggregate
- **Aggregate Root:** `StoreOrder`
- **Child Entities:** `StoreOrderItem`, `OrderStatusHistory`
- **Quy tắc bất biến (Invariants):**
  - Mọi thao tác thay đổi danh sách item, số lượng duyệt hoặc chuyển trạng thái phải đi qua phương thức của `StoreOrder`.
  - Giá niêm yết hiện hành (`current_price`) được chốt cứng vào `unit_price_snapshot` ngay khi gọi `order.approve()`.
  - Khi đơn chuyển sang `UNDER_REVIEW`, Store Staff bị khóa toàn bộ quyền sửa/xóa item.
  - `0 <= approved_quantity <= requested_quantity`.

### 2.2 Aggregate 2: ProductionPlan Aggregate
- **Aggregate Root:** `ProductionPlan`
- **Child Entities:** `ProductionPlanAllocation`, `MaterialRequirement`
- **Quy tắc bất biến:**
  - Một `ProductionPlan` sản xuất đúng 1 Sản phẩm và dùng snapshot 1 Recipe Version ACTIVE.
  - Định mức nguyên liệu (`MaterialRequirement`) được tính và snapshot ngay khi tạo Plan: không tự động tính lại nếu Recipe bị sửa sau này.
  - Chỉ được chuyển sang `READY_TO_PRODUCE` khi đã kiểm tra đủ 100% nguyên liệu khả dụng và không vượt trần công suất ngày.

### 2.3 Aggregate 3: Material Inventory Aggregate
- **Aggregate Root:** `MaterialBatch`
- **Child Entities:** `MaterialReservation`, `MaterialInventoryMovement` (Append-only Ledger)
- **Quy tắc bất biến:**
  - `0 <= reserved_quantity <= on_hand_quantity`.
  - Mọi thay đổi `on_hand_quantity` bắt buộc phải kèm theo một bản ghi `MaterialInventoryMovement`.
  - Giảm On-hand vật lý chỉ diễn ra khi Start Production.

### 2.4 Aggregate 4: Finished Goods Inventory Aggregate
- **Aggregate Root:** `FinishedGoodsBatch`
- **Child Entities:** `FinishedGoodsReservation`, `FinishedGoodsInventoryMovement` (Append-only Ledger)
- **Quy tắc bất biến:**
  - Lô thành phẩm chỉ hợp lệ cấp phát cho Shipment khi đạt chuẩn MRSL: `expiry_date - planned_delivery_date >= product.minimum_remaining_shelf_life_days`.
  - Tự động phân bổ theo nguyên tắc FEFO (`expiry_date ASC`).
  - Ghi đè FEFO yêu cầu quyền Coordinator/Manager và lý do bắt buộc. Tuyệt đối không cho phép ghi đè đối với lô hết hạn.

### 2.5 Aggregate 5: Shipment Aggregate
- **Aggregate Root:** `Shipment`
- **Child Entities:** `ShipmentItem`
- **Quy tắc bất biến:**
  - Tất cả các item trong cùng một chuyến hàng phải có chung một Cửa hàng đích (`destination_store_id`).
  - Mỗi `ShipmentItem` liên kết đúng một `StoreOrderItem` và xuất từ một `FinishedGoodsBatch`.
  - Lệnh xuất kho `dispatch()` là atomic: trừ On-hand Bếp và chuyển Shipment sang `IN_TRANSIT`.

### 2.6 Aggregate 6: Receiving & Discrepancy Aggregate
- **Aggregate Root:** `Receiving`
- **Child Entities:** `ReceivingItem`, `Discrepancy`, `FulfillmentSettlement`
- **Quy tắc bất biến:**
  - Chỉ Store Staff thuộc Cửa hàng đích mới có quyền tạo và hoàn tất Receiving.
  - `accepted_quantity + rejected_quantity = received_quantity`.
  - Căn cứ `Accepted Quantity` là cơ sở duy nhất kích hoạt việc cộng Tồn kho Cửa hàng và phát sinh `BillableTransaction`.

### 2.7 Aggregate 7: Store Inventory Aggregate
- **Aggregate Root:** `StoreInventoryBatch`
- **Child Entities:** `StoreInventoryMovement` (Append-only Ledger)
- **Quy tắc bất biến:**
  - Tồn kho cửa hàng CHỈ tăng từ `Accepted Quantity` hoặc `ACCEPT_EXTRA` đã được duyệt.
  - Bắt buộc duy trì liên kết truy vết ngược tới `source_finished_goods_batch_id` gốc để phục vụ truy xuất nguồn gốc (Traceability).

### 2.8 Aggregate 8: Billing & Invoice Aggregate
- **Aggregate Root:** `Invoice`
- **Child Entities:** `BillableTransaction`, `BillingAdjustment`, `Payment`
- **Quy tắc bất biến:**
  - 1 Completed Receiving phát hành tối đa 1 Invoice.
  - Hóa đơn `ISSUED` đóng băng toàn bộ số liệu; điều chỉnh tài chính do sai lệch hàng hóa phải thông qua `BillingAdjustment` (CREDIT / DEBIT).
  - Bảng kê tháng `BillingStatement` chỉ được `CLOSED` khi mọi Invoice trong kỳ đã ở trạng thái `PAID` hoặc `CANCELLED`.

---

## 3. Các Bất biến Nghiệp vụ Toàn cục (Global Domain Invariants)

| Mã Invariant | Tên quy tắc | Nội dung chi tiết |
|---|---|---|
| **INV-DEM-01** | Confirmed Demand Scope | Confirmed Demand phục vụ sản xuất CHỈ được tính từ `approved_quantity` của các đơn ở trạng thái `APPROVED` hoặc `FULFILLING`. |
| **INV-DEM-02** | Excluded Demand | Đơn ở các trạng thái `DRAFT`, `SUBMITTED`, `REVISION_REQUESTED`, `REJECTED`, `CANCELLED` tuyệt đối không được tính vào Confirmed Demand. |
| **INV-RES-01** | Available Quantity | `Available Quantity = on_hand_quantity - reserved_quantity`. |
| **INV-RES-02** | Non-negative Stock | Luôn đảm bảo: `0 <= reserved_quantity <= on_hand_quantity`. |
| **INV-FUL-01** | Inspection Balance | `accepted_quantity + rejected_quantity = received_quantity`. |
| **INV-FUL-02** | Order Item Obligation | `Fulfilled Obligation = SUM(Accepted Quantity) + SUM(Settled Shortfall Quantity)`. |
| **INV-FUL-03** | Order Completion Condition | Đơn hàng chỉ được chuyển sang `COMPLETED` khi tất cả các Order Item đều đạt: `SUM(Accepted) + SUM(Settled Shortfall) >= approved_quantity` và không còn `Discrepancy` ở trạng thái mở chưa giải quyết. |
