# Ranh giới Giao dịch & Cơ chế Đồng thời (Transaction Boundaries & Concurrency)

> **Document ID:** CH-TX-MVP-2026.10  
> **Nguồn gốc:** Đối chiếu trực tiếp từ Section 7 của `ChickenHub Documentation/CHICKENHUB SYSTEM SPECIFICATION.docx`

---

## 1. Ranh giới Giao dịch Cốt lõi (Core Transaction Integrity Points)

Trong hệ thống ChickenHub, một số nghiệp vụ liên Aggregate bắt buộc phải thực thi trong cùng một **Database Transaction (ACID)** để đảm bảo tính toàn vẹn tài chính và kho bãi:

### 1.1 Giao dịch Hoàn tất Nhận hàng (Complete Receiving Transaction)
Đây là điểm chốt chặn toàn vẹn quan trọng nhất của toàn bộ hệ thống:

```mermaid
sequenceDiagram
    autonumber
    actor StoreStaff as Store Staff
    participant RecService as ReceivingService
    participant StoreInvService as StoreInventoryService
    participant BillService as BillingService
    participant OrderService as StoreOrderService
    participant DB as PostgreSQL (Single Tx)

    StoreStaff->>RecService: POST /receivings/{id}/complete
    Note over RecService,DB: BEGIN TRANSACTION (Strong Consistency)
    RecService->>DB: Update Receiving status = COMPLETED
    loop Mỗi ReceivingItem đạt chuẩn
        RecService->>StoreInvService: recordReceipt(acceptedQuantity)
        StoreInvService->>DB: Tăng StoreInventoryBatch.on_hand_quantity
        StoreInvService->>DB: Thêm STORE_RECEIPT vào store_inventory_movements
        RecService->>BillService: recordBillableFact(acceptedQuantity, unitPriceSnapshot)
        BillService->>DB: Thêm mới billable_transactions
    end
    RecService->>OrderService: evaluateFulfillment(orderId)
    OrderService->>DB: Cập nhật StoreOrder.status (FULFILLING / COMPLETED)
    Note over RecService,DB: COMMIT TRANSACTION
    RecService-->>StoreStaff: 200 OK (Receiving Completed)
```

> **Quy tắc bất biến:** Nếu việc tạo `BillableTransaction` hoặc ghi tăng `StoreInventoryBatch` thất bại, toàn bộ giao dịch nhận hàng **BẮT BUỘC PHẢI ROLLBACK**. Tuyệt đối không để xảy ra tình trạng: Hàng đã vào kho cửa hàng nhưng nghĩa vụ tài chính chưa được ghi nhận.

---

### 1.2 Giao dịch Bắt đầu Sản xuất (Production Start & Consumption Transaction)

```text
BEGIN TRANSACTION
  1. Validate trạng thái ProductionPlan == READY_TO_PRODUCE
  2. Load tất cả MaterialReservation liên quan
  3. Lock các MaterialBatch tương ứng (SELECT ... FOR UPDATE)
  4. Giảm MaterialBatch.on_hand_quantity
  5. Giảm MaterialBatch.reserved_quantity
  6. Ghi log MaterialInventoryMovement (movement_type = PRODUCTION_ISSUE)
  7. Cập nhật MaterialReservation.status = CONSUMED
  8. Cập nhật ProductionPlan.status = IN_PRODUCTION
COMMIT TRANSACTION
```

---

### 1.3 Giao dịch Xuất kho Vận chuyển (Shipment Dispatch Transaction)

```text
BEGIN TRANSACTION
  1. Validate trạng thái Shipment == READY_TO_DISPATCH
  2. Lock toàn bộ FinishedGoodsBatch liên quan (SELECT ... FOR UPDATE)
  3. Giảm FinishedGoodsBatch.on_hand_quantity
  4. Giải phóng FinishedGoodsReservation (status = CONSUMED)
  5. Ghi log FinishedGoodsInventoryMovement (movement_type = SHIPMENT_OUTBOUND)
  6. Cập nhật Shipment.status = IN_TRANSIT, ghi nhận dispatched_at
COMMIT TRANSACTION
```

---

## 2. Chiến lược Kiểm soát Tranh chấp (Concurrency & Lock Strategy)

### 2.1 Optimistic Locking (@Version)
Áp dụng trường `@Version version BIGINT` cho tất cả các Aggregate có rủi ro cập nhật đồng thời:
- `StoreOrder`
- `ProductionPlan`
- `MaterialBatch`
- `FinishedGoodsBatch`
- `StoreInventoryBatch`
- `Shipment`
- `Receiving`
- `Invoice`
- `Payment`

Nếu xảy ra tranh chấp cập nhật, hệ thống ném `OptimisticLockException` và map thành mã lỗi `OPTIMISTIC_LOCK_CONFLICT (HTTP 409)`.

### 2.2 Pessimistic Row Lock (SELECT FOR UPDATE)
Áp dụng khi phân bổ nguồn cung khan hiếm (Stock Allocation):
- Khi thực hiện **Material Reservation**:
  ```sql
  SELECT * FROM material_batches 
  WHERE material_id = :materialId AND expiry_date >= :requiredDate 
  ORDER BY expiry_date ASC 
  FOR UPDATE;
  ```
- Khi thực hiện **Finished Goods Reservation / Dispatch**:
  ```sql
  SELECT * FROM finished_goods_batches 
  WHERE product_id = :productId AND expiry_date - :deliveryDate >= :mrslDays 
  ORDER BY expiry_date ASC 
  FOR UPDATE;
  ```

### 2.3 Bảo vệ Tồn kho không âm (Negative Stock Protection)
Không bao giờ chỉ kiểm tra số lượng khả dụng ở tầng Java. Câu lệnh cập nhật SQL luôn chứa điều kiện ràng buộc:
```sql
UPDATE material_batches 
SET reserved_quantity = reserved_quantity + :requestedQty 
WHERE id = :batchId 
  AND (on_hand_quantity - reserved_quantity) >= :requestedQty;
```
Nếu số dòng bị ảnh hưởng = 0 (`rowsAffected == 0`), Service ngay lập tức ném lỗi `MATERIAL_INSUFFICIENT_AVAILABLE`.

---

## 3. Kiểm soát Tính Bất biến & Chống trùng lặp (Idempotency Controls)

Áp dụng cho các API thay đổi tài chính và webhook:
1. **Header `Idempotency-Key: <UUID>`:**
   - Client gửi kèm UUID duy nhất cho các lệnh: `Confirm Payment`, `Issue Invoice`, `Dispatch Shipment`.
   - Backend lưu key vào bảng idempotency kèm hash của request và response đã xử lý. Nếu nhận lại cùng key, hệ thống trả về kết quả cũ mà không thực thi lại.
2. **Khóa chống trùng giao dịch tài chính:**
   - Bảng `payments`: `transaction_reference` và `provider_transaction_id` có ràng buộc `UNIQUE`.
   - Bảng `invoices`: Ràng buộc tối đa 1 Invoice active trên mỗi `receiving_id`.
   - Bảng `billable_transactions`: Dữ liệu sinh ra là **Immutable Facts** (Append-only). Trường hợp thừa hàng (`ACCEPT_EXTRA`) sẽ sinh một transaction mới độc lập, không sửa transaction cũ.
