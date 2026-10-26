# Quy ước Thiết kế API (API Design Conventions)

> **Document ID:** CH-API-MVP-2026.10  
> **Nguồn gốc:** Đối chiếu trực tiếp từ Section 5 của `ChickenHub Documentation/CHICKENHUB SYSTEM SPECIFICATION.docx`

---

## 1. Cấu hình Chung (General Conventions)

- **Base URL:** `/api/v1`
- **Định dạng dữ liệu:** `application/json; charset=UTF-8`
- **Xác thực:** Header `Authorization: Bearer <JWT_TOKEN>`
- **Chuẩn Ngày tháng:**
  - Ngày nghiệp vụ (Date): `YYYY-MM-DD` (ví dụ: `2026-11-01`)
  - Thời gian (Timestamp): ISO-8601 UTC / GMT+7 (ví dụ: `2026-10-26T15:30:00+07:00`)
- **Khóa chống trùng (Idempotency):** Header `Idempotency-Key: <UUID>` cho các lệnh thay đổi trạng thái tài chính hoặc xuất kho.

---

## 2. Mô hình URL: Resource CRUD vs Explicit Commands

Hệ thống kết hợp 2 chuẩn thiết kế:

### 2.1 Chuẩn CRUD cho Danh mục (Resource Management)
Áp dụng cho các bảng danh mục quản trị ít thay đổi trạng thái:
- `GET    /api/v1/products`
- `POST   /api/v1/products`
- `GET    /api/v1/products/{id}`
- `PATCH  /api/v1/products/{id}`
- `DELETE /api/v1/products/{id}`

### 2.2 Chuẩn Explicit Command Endpoints (State Transitions)
Tuyệt đối **KHÔNG** dùng lệnh `PATCH` chung chung truyền `{ status: "APPROVED" }` để đổi trạng thái thực thể nghiệp vụ. Mọi chuyển đổi trạng thái phải thông qua các **Explicit Action Endpoints**:
- Đơn hàng:
  - `POST /api/v1/orders/{id}/submit`
  - `POST /api/v1/orders/{id}/start-review`
  - `POST /api/v1/orders/{id}/approve`
  - `POST /api/v1/orders/{id}/request-revision`
  - `POST /api/v1/orders/{id}/reject`
  - `POST /api/v1/orders/{id}/cancel`
- Sản xuất:
  - `POST /api/v1/production-plans/{id}/mark-ready`
  - `POST /api/v1/production-plans/{id}/start`
  - `POST /api/v1/production-plans/{id}/complete`
  - `POST /api/v1/production-plans/{id}/cancel`
- Giao nhận & Kiểm thử:
  - `POST /api/v1/shipments/{id}/dispatch`
  - `POST /api/v1/shipments/{id}/receiving/start`
  - `PUT  /api/v1/receivings/{id}/items/{itemId}`
  - `POST /api/v1/receivings/{id}/complete`
- Tài chính:
  - `POST /api/v1/invoices/{id}/issue`
  - `POST /api/v1/payments/{id}/confirm`
  - `POST /api/v1/payments/{id}/reject`

---

## 3. Cấu trúc Response Chuẩn (Standard Response Envelope)

### 3.1 Phản hồi Thành công Đơn lẻ (Single Resource)
```json
{
  "data": {
    "id": 1001,
    "orderNumber": "SO-20261026-001",
    "status": "APPROVED",
    "totalAmount": 1500000.00
  },
  "meta": {
    "timestamp": "2026-10-26T15:30:00+07:00"
  }
}
```

### 3.2 Phản hồi Danh sách Phân trang (Paged Collection)
```json
{
  "data": [
    {
      "id": 1001,
      "orderNumber": "SO-20261026-001"
    }
  ],
  "page": {
    "number": 0,
    "size": 20,
    "totalElements": 100,
    "totalPages": 5
  },
  "meta": {
    "timestamp": "2026-10-26T15:30:00+07:00"
  }
}
```

### 3.3 Phản hồi Lỗi Chuẩn (Standard Error Format)
```json
{
  "code": "ORDER_INVALID_STATE",
  "message": "Đơn hàng phải ở trạng thái SUBMITTED để có thể chuyển sang xét duyệt.",
  "details": [],
  "traceId": "c1f89e2b-4d7a-4a88-8b9a-1c7b8e90a123",
  "timestamp": "2026-10-26T15:30:00+07:00"
}
```

---

## 4. Ánh xạ Mã trạng thái HTTP (HTTP Status Mapping)

| HTTP Status | Ý nghĩa | Khi nào áp dụng? |
|---|---|---|
| `200 OK` | Thành công | GET, PUT, PATCH hoặc các command trả về kết quả |
| `201 CREATED` | Tạo mới thành công | POST tạo mới resource (User, Order, ProductionPlan...) |
| `204 NO CONTENT` | Thành công không nội dung | DELETE resource |
| `400 BAD REQUEST` | Lỗi cú pháp / dữ liệu | Dữ liệu gửi lên không đúng định dạng (Bean Validation fail) |
| `401 UNAUTHORIZED` | Chưa xác thực | Thiếu token hoặc token JWT hết hạn |
| `403 FORBIDDEN` | Không có quyền | Sai Role hoặc vi phạm Object Scope (`user.store_id != store_id`) |
| `404 NOT FOUND` | Không tìm thấy | Entity ID không tồn tại |
| `409 CONFLICT` | Xung đột nghiệp vụ | Trạng thái không hợp lệ (`ORDER_INVALID_STATE`), tồn kho không đủ, hoặc đụng độ `OptimisticLockException` |
| `422 UNPROCESSABLE`| Vi phạm quy tắc nghiệp vụ | Vi phạm Invariant logic (ví dụ `approved_qty > requested_qty`) |
| `500 INTERNAL ERROR`| Lỗi máy chủ | Lỗi không mong muốn trong mã nguồn |
