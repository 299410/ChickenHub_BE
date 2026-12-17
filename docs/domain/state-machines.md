# Mô hình Chuyển đổi Trạng thái (State Machines & Lifecycles)

> **Document ID:** CH-STATE-MVP-2026.10  
> **Nguồn gốc:** Đối chiếu trực tiếp từ `ChickenHub Documentation/CHICKENHUB SYSTEM SPECIFICATION.docx` và `CHICKENHUB — DOMAIN & DATA DESIGN SPECIFICATION.docx`

---

## 1. Vòng đời Đơn đặt hàng (Store Order Lifecycle)

```mermaid
stateDiagram-v2
    [*] --> DRAFT : Tạo đơn mới
    DRAFT --> SUBMITTED : submit()
    DRAFT --> CANCELLED : cancel()
    
    SUBMITTED --> UNDER_REVIEW : startReview() [Lock edit point]
    SUBMITTED --> CANCELLED : cancel()
    
    UNDER_REVIEW --> APPROVED : approve() [Chốt Snapshot giá]
    UNDER_REVIEW --> REVISION_REQUESTED : requestRevision()
    UNDER_REVIEW --> REJECTED : reject()
    
    REVISION_REQUESTED --> SUBMITTED : resubmit()
    
    APPROVED --> FULFILLING : Bắt đầu xuất Shipment đầu tiên
    FULFILLING --> COMPLETED : SUM(Accepted) + SUM(SettledShortfall) >= Approved
    
    COMPLETED --> [*]
    CANCELLED --> [*]
    REJECTED --> [*]
```

### Ràng buộc bất biến trạng thái Đơn hàng:
- **Điểm khóa (Locking Point):** Khi Coordinator nhấn `startReview()`, đơn chuyển sang `UNDER_REVIEW`. Store Staff bị khóa toàn bộ quyền sửa/xóa item.
- **Snapshot giá:** Chỉ được thực hiện khi chuyển sang `APPROVED`. Lấy giá niêm yết hiện hành của Product chốt vào `unit_price_snapshot`.
- **Hủy đơn:** Chỉ cho phép khi đơn ở `DRAFT` hoặc `SUBMITTED`. Khi đã `UNDER_REVIEW` hoặc `APPROVED`, muốn dừng đơn phải thông qua quy trình thương lượng giữa Coordinator và Store.

---

## 2. Vòng đời Kế hoạch Sản xuất (Production Plan Lifecycle)

```mermaid
stateDiagram-v2
    [*] --> PLANNED : Tạo kế hoạch (Snapshot Recipe)
    PLANNED --> READY_TO_PRODUCE : markReady() [Kiểm tra đủ vật tư & Capacity]
    PLANNED --> CANCELLED : cancel()
    
    READY_TO_PRODUCE --> IN_PRODUCTION : startProduction() [Trừ On-hand vật tư vật lý]
    READY_TO_PRODUCE --> CANCELLED : cancel() [Giải phóng Material Reservation]
    
    IN_PRODUCTION --> COMPLETED : completeProduction() [Tạo FG Batch, đối soát hao hụt]
    
    COMPLETED --> [*]
    CANCELLED --> [*]
```

### Ràng buộc bất biến Kế hoạch Sản xuất:
- Một Production Plan chỉ sản xuất đúng 1 Sản phẩm và dùng snapshot 1 Recipe Version.
- Điều kiện sang `READY_TO_PRODUCE`: Phải phong tỏa đủ 100% định mức nguyên liệu khả dụng (`MaterialReservation`) và không vượt trần công suất ngày của Bếp.
- Trừ kho vật lý diễn ra tại thời điểm sang `IN_PRODUCTION`.

---

## 3. Vòng đời Đặt chỗ Tồn kho (Material & FG Reservation)

```mermaid
stateDiagram-v2
    [*] --> ACTIVE : Tạo Reservation (Giảm Available, On-hand giữ nguyên)
    ACTIVE --> CONSUMED : Start Production / Dispatch Shipment (Trừ On-hand thực tế)
    ACTIVE --> RELEASED : Hủy Plan / Hủy Shipment (Khôi phục Available)
    CONSUMED --> [*]
    RELEASED --> [*]
```

---

## 4. Vòng đời Chuyến giao hàng (Shipment Lifecycle)

```mermaid
stateDiagram-v2
    [*] --> PLANNED : Tạo shipment (Gán OrderItems + FG Batches)
    PLANNED --> PACKING : startPacking()
    PLANNED --> CANCELLED : cancel()
    
    PACKING --> READY_TO_DISPATCH : readyToDispatch() [Đóng gói xong, chờ xe]
    PACKING --> CANCELLED : cancel()
    
    READY_TO_DISPATCH --> IN_TRANSIT : dispatch() [Trừ On-hand FG, bàn giao shipper]
    
    IN_TRANSIT --> DELIVERED : Shipper báo giao thành công (Ahamove DELIVERED)
    
    DELIVERED --> [*]
    CANCELLED --> [*]
```

---

## 5. Vòng đời Nhận hàng Cửa hàng (Store Receiving Lifecycle)

```mermaid
stateDiagram-v2
    [*] --> PENDING : Shipment tới nơi
    PENDING --> INSPECTING : startInspection() (Bắt đầu mở thùng kiểm hàng)
    INSPECTING --> COMPLETED : completeReceiving() (Chốt Accepted Quantity)
    COMPLETED --> [*]
```

### Ràng buộc bất biến Nhận hàng:
- Chỉ nhân viên thuộc Cửa hàng nhận hàng (`user.store_id == destination_store_id`) mới có quyền tạo và hoàn tất Receiving.
- Bất biến kiểm đếm: `accepted_quantity + rejected_quantity = received_quantity`.
- Thao tác `completeReceiving()` là giao dịch nguyên tử (Atomic ACID transaction) kích hoạt:
  1. Ghi tăng tồn kho Cửa hàng (`StoreInventoryBatch`).
  2. Ghi nhận `STORE_RECEIPT` vào ledger biến động kho.
  3. Phát sinh bản ghi tài chính `BillableTransaction`.
  4. Đánh giá tiến độ hoàn tất của Đơn hàng (`StoreOrder`).

---

## 6. Vòng đời Bất thường Hàng hóa (Discrepancy Lifecycle)

```mermaid
stateDiagram-v2
    [*] --> OPEN : Ghi nhận sai lệch (Thiếu, Hỏng, Thừa, Sai loại)
    OPEN --> UNDER_REVIEW : startReview() (Xác minh trách nhiệm)
    UNDER_REVIEW --> RESOLVED : resolve() (Áp dụng hướng xử lý)
    RESOLVED --> [*]
```

- **Responsible Parties:** `KITCHEN`, `DELIVERY_PROVIDER`, `STORE`, `OTHER`.
- **Resolution Types:** `REPLACEMENT`, `RETURN`, `CREDIT`, `BILLING_ADJUSTMENT`, `ACCEPT_EXTRA`, `CLOSE_SHORTFALL`.

---

## 7. Vòng đời Hóa đơn & Thanh toán (Invoice & Payment Lifecycle)

```mermaid
stateDiagram-v2
    [*] --> DRAFT : Tạo hóa đơn từ Completed Receiving
    DRAFT --> ISSUED : issue() [Đóng băng số liệu, tính Due Date]
    DRAFT --> CANCELLED : cancel()
    
    ISSUED --> PARTIALLY_PAID : Thanh toán một phần (0 < Confirmed < Total)
    ISSUED --> PAID : Thanh toán đủ (Confirmed >= Total)
    ISSUED --> OVERDUE : Quá hạn Due Date chưa thanh toán xong
    ISSUED --> CANCELLED : Hủy hóa đơn (Manager approval)
    
    PARTIALLY_PAID --> PAID : Thanh toán phần còn lại
    PARTIALLY_PAID --> OVERDUE : Quá hạn Due Date
    OVERDUE --> PARTIALLY_PAID : Trả thêm một phần
    OVERDUE --> PAID : Hoàn tất thanh toán
    
    PAID --> [*]
    CANCELLED --> [*]
```

### Vòng đời Giao dịch Thanh toán (`Payment`):
- `PENDING_CONFIRMATION`: Khách hàng chuyển khoản hoặc tạo lệnh thanh toán VNPay.
- `CONFIRMED`: Manager xác nhận tiền đã vào tài khoản ngân hàng (hoặc Webhook VNPay xác thực chữ ký hợp lệ). Cập nhật số tiền đã trả trên Invoice.
- `REJECTED`: Giao dịch không hợp lệ hoặc sai lệch chứng từ chuyển khoản.

---

## 8. Vòng đời Bảng kê Tài chính Tháng (Billing Statement Lifecycle)

```mermaid
stateDiagram-v2
    [*] --> OPEN : Đầu tháng tự động mở kỳ bảng kê
    OPEN --> ISSUED : Cuối tháng chốt số liệu các Invoice trong kỳ
    ISSUED --> CLOSED : Tất cả Invoice trong kỳ đều đã PAID hoặc CANCELLED
    CLOSED --> [*]
```
