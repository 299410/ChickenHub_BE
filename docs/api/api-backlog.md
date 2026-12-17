# Danh mục API Backlog & Endpoint Specifications

> **Document ID:** CH-EPIC-MVP-2026.10  
> **Phiên bản:** 2.0 (BA Standard Restructure Alignment)  
> **Nguồn gốc:** Đối chiếu trực tiếp từ Section 6 của `ChickenHub Documentation/CHICKENHUB SYSTEM SPECIFICATION.docx`

Tài liệu này chuẩn hóa toàn bộ các Epic, User Story và REST Endpoints của hệ thống ChickenHub Backend theo mô hình **Business-Module-First**.

---

## Bảng Tổng hợp Epics

| Epic Code | Tên Epic | Module Phụ trách | Phạm vi nghiệp vụ |
|---|---|---|---|
| **EPIC-IAM** | Identity & Access Management | `identity` | Đăng nhập, JWT, User profile, RBAC, phân quyền theo Store |
| **EPIC-ORG** | Organization Management | `organization` | Quản lý Central Kitchen, Franchise Store, Warehouses |
| **EPIC-CAT** | Catalog & Recipe Management | `catalog`, `recipe` | Sản phẩm, Nguyên liệu, Đơn vị tính, Công thức (BOM đa phiên bản) |
| **EPIC-ORD** | Store Ordering & Demand | `ordering` | Đặt hàng, Luồng duyệt, Chốt snapshot giá, Gom nhu cầu Demand |
| **EPIC-PRD** | Production Planning | `production` | Lập kế hoạch sản xuất, Phân bổ đơn hàng, Snapshot định mức vật tư |
| **EPIC-INV** | Inventory & FEFO Engine | `inventory` | Kho nguyên liệu Bếp, Kho thành phẩm, Thuật toán FEFO & MRSL, Kho cửa hàng |
| **EPIC-SHP** | Shipment & Logistics | `shipment` | Đóng gói chuyến hàng, Xuất kho dispatch, Tích hợp vận chuyển Ahamove |
| **EPIC-REC** | Receiving & Discrepancies | `receiving` | Nhận hàng tại cửa hàng, Kiểm đếm accepted/rejected, Xử lý sai lệch hàng |
| **EPIC-BIL** | Billing & Invoicing | `billing` | Sinh BillableTransaction từ hàng thực nhận, Phát hành Invoice, Bảng kê tháng |
| **EPIC-PAY** | Payment Settlement | `payment` | Thanh toán chuyển khoản ngân hàng, Cổng thanh toán VNPay |
| **EPIC-POL** | Business Policies | `policy` | Cấu hình giờ chốt đơn, Tồn kho an toàn, Trần công suất, Kỳ hạn thanh toán |

---

## Chi tiết Danh mục Endpoints theo Module

### 1. Module `identity`: Xác thực & Người dùng

| Method | Endpoint | Quyền (Role Access) | Mô tả nghiệp vụ |
|---|---|---|---|
| `POST` | `/api/v1/auth/login` | Public | Đăng nhập bằng Email + Password, trả về Access Token + Refresh Token |
| `POST` | `/api/v1/auth/refresh` | Public | Cấp mới Access Token bằng Refresh Token |
| `POST` | `/api/v1/auth/logout` | Authenticated | Đăng xuất, vô hiệu hóa phiên làm việc |
| `GET` | `/api/v1/auth/me` | Authenticated | Lấy thông tin tài khoản đang đăng nhập kèm Role và Store scope |
| `GET` | `/api/v1/users` | Admin | Danh sách người dùng, hỗ trợ filter theo role/status/store |
| `POST` | `/api/v1/users` | Admin | Tạo mới người dùng (bắt buộc gắn `store_id` nếu là STORE_STAFF) |
| `GET` | `/api/v1/users/{id}` | Admin | Xem chi tiết thông tin người dùng |
| `PATCH` | `/api/v1/users/{id}` | Admin | Cập nhật thông tin người dùng |
| `POST` | `/api/v1/users/{id}/activate` | Admin | Kích hoạt lại tài khoản |
| `POST` | `/api/v1/users/{id}/deactivate` | Admin | Vô hiệu hóa tài khoản |
| `GET` | `/api/v1/roles` | Admin | Lấy danh sách các vai trò hệ thống |

---

### 2. Module `organization`: Tổ chức & Kho bãi

| Method | Endpoint | Quyền (Role Access) | Mô tả nghiệp vụ |
|---|---|---|---|
| `GET` | `/api/v1/central-kitchens` | Admin, Manager, Coordinator | Lấy thông tin Bếp trung tâm |
| `POST` | `/api/v1/central-kitchens` | Admin | Tạo thông tin Bếp trung tâm kèm tọa độ địa lý |
| `PATCH` | `/api/v1/central-kitchens/{id}` | Admin | Cập nhật thông tin Bếp trung tâm |
| `GET` | `/api/v1/stores` | Admin, Manager, Coordinator | Danh sách Cửa hàng nhượng quyền |
| `POST` | `/api/v1/stores` | Admin | Tạo mới Cửa hàng nhượng quyền kèm Kho cửa hàng |
| `GET` | `/api/v1/stores/{id}` | Admin, Manager, Coordinator, Store Staff | Xem chi tiết thông tin Cửa hàng |
| `PATCH` | `/api/v1/stores/{id}` | Admin | Cập nhật thông tin Cửa hàng |
| `GET` | `/api/v1/kitchen-warehouses/{id}` | Manager, Kitchen Staff | Xem thông tin Kho bếp trung tâm |
| `GET` | `/api/v1/store-warehouses/{id}` | Manager, Store Staff | Xem thông tin Kho cửa hàng |

---

### 3. Module `catalog` & `recipe`: Danh mục & Công thức

| Method | Endpoint | Quyền (Role Access) | Mô tả nghiệp vụ |
|---|---|---|---|
| `GET` | `/api/v1/product-categories` | Public | Danh mục nhóm sản phẩm |
| `POST` | `/api/v1/product-categories` | Admin | Tạo mới nhóm sản phẩm |
| `GET` | `/api/v1/uoms` | Public | Danh sách Đơn vị tính (KG, L, PACK...) |
| `POST` | `/api/v1/uoms` | Admin | Tạo mới Đơn vị tính |
| `GET` | `/api/v1/products` | Public / Store Staff | Danh sách sản phẩm mở bán (kèm giá hiện hành, MRSL, hạn sử dụng) |
| `POST` | `/api/v1/products` | Admin, Manager | Tạo mới sản phẩm kèm `shelf_life_days` và `minimum_remaining_shelf_life_days` |
| `GET` | `/api/v1/products/{id}` | Public | Xem chi tiết sản phẩm |
| `PATCH` | `/api/v1/products/{id}` | Admin, Manager | Cập nhật giá, mô tả, thông số hạn sử dụng |
| `GET` | `/api/v1/materials` | Admin, Manager, Kitchen Staff | Danh sách nguyên liệu thô của Bếp |
| `POST` | `/api/v1/materials` | Admin, Manager | Tạo mới nguyên liệu |
| `GET` | `/api/v1/products/{productId}/recipes` | Manager, Kitchen Staff | Danh sách các phiên bản Recipe của một sản phẩm |
| `POST` | `/api/v1/products/{productId}/recipes` | Manager | Tạo công thức Recipe mới kèm định mức nguyên liệu (BOM) |
| `POST` | `/api/v1/recipes/{id}/activate` | Manager | Kích hoạt Recipe làm phiên bản ACTIVE duy nhất |
| `POST` | `/api/v1/recipes/{id}/retire` | Manager | Ngừng sử dụng phiên bản Recipe |

---

### 4. Module `ordering`: Đặt hàng & Xét duyệt Nhu cầu

| Method | Endpoint | Quyền (Role Access) | Mô tả nghiệp vụ |
|---|---|---|---|
| `GET` | `/api/v1/orders` | Coordinator, Manager, Store Staff | Danh sách đơn hàng (tự động lọc theo `store_id` nếu là Store Staff) |
| `POST` | `/api/v1/orders` | Store Staff | Khởi tạo đơn đặt hàng mới ở trạng thái DRAFT |
| `GET` | `/api/v1/orders/{id}` | Coordinator, Manager, Store Staff | Chi tiết đơn hàng và các dòng sản phẩm đặt |
| `PATCH` | `/api/v1/orders/{id}` | Store Staff | Cập nhật ngày giao hàng mong muốn khi đơn ở DRAFT |
| `POST` | `/api/v1/orders/{id}/items` | Store Staff | Thêm dòng sản phẩm vào đơn DRAFT |
| `PATCH` | `/api/v1/orders/{id}/items/{itemId}` | Store Staff | Chỉnh sửa số lượng sản phẩm đặt (khi đơn ở DRAFT) |
| `DELETE` | `/api/v1/orders/{id}/items/{itemId}` | Store Staff | Xóa dòng sản phẩm khỏi đơn DRAFT |
| `POST` | `/api/v1/orders/{id}/submit` | Store Staff | Nộp đơn hàng (`DRAFT → SUBMITTED`), kiểm tra giờ cut-off |
| `POST` | `/api/v1/orders/{id}/start-review` | Coordinator | Bắt đầu xét duyệt (`SUBMITTED → UNDER_REVIEW`), khóa quyền sửa của Store |
| `POST` | `/api/v1/orders/{id}/approve` | Coordinator | Duyệt đơn (`UNDER_REVIEW → APPROVED`), chốt `unit_price_snapshot` |
| `POST` | `/api/v1/orders/{id}/request-revision` | Coordinator | Yêu cầu cửa hàng điều chỉnh (`UNDER_REVIEW → REVISION_REQUESTED`) |
| `POST` | `/api/v1/orders/{id}/reject` | Coordinator | Từ chối đơn hàng kèm lý do bắt buộc |
| `POST` | `/api/v1/orders/{id}/cancel` | Store Staff | Hủy đơn hàng (chỉ áp dụng khi đơn ở DRAFT hoặc SUBMITTED) |
| `GET` | `/api/v1/demand/approved` | Coordinator, Manager | Read Model: Tổng hợp nhu cầu đã duyệt (Confirmed Demand) theo ngày giao |

---

### 5. Module `production`: Lập kế hoạch & Thực thi Sản xuất

| Method | Endpoint | Quyền (Role Access) | Mô tả nghiệp vụ |
|---|---|---|---|
| `GET` | `/api/v1/production-plans` | Coordinator, Manager, Kitchen Staff | Danh sách kế hoạch sản xuất theo ngày |
| `POST` | `/api/v1/production-plans` | Coordinator | Tạo Plan cho 1 sản phẩm: phân bổ đơn hàng, snapshot định mức vật tư |
| `GET` | `/api/v1/production-plans/{id}` | Coordinator, Kitchen Staff | Chi tiết Plan: số lượng kế hoạch, định mức vật tư, danh sách phân bổ |
| `POST` | `/api/v1/production-plans/{id}/reserve-materials` | Coordinator | Phong tỏa nguyên liệu theo định mức snapshot (FEFO check) |
| `POST` | `/api/v1/production-plans/{id}/mark-ready` | Coordinator | Chuyển trạng thái sang `READY_TO_PRODUCE` sau khi kiểm tra đủ vật tư |
| `POST` | `/api/v1/production-plans/{id}/start` | Kitchen Staff | Bắt đầu sản xuất (`IN_PRODUCTION`), trừ tồn kho vật tư thực tế |
| `POST` | `/api/v1/production-plans/{id}/complete` | Kitchen Staff | Hoàn tất sản xuất, nhập số lượng thực tế, tạo Lô thành phẩm (FG Batch) |
| `POST` | `/api/v1/production-plans/{id}/cancel` | Coordinator, Manager | Hủy kế hoạch sản xuất, giải phóng vật tư đã phong tỏa |

---

### 6. Module `inventory`: Quản lý Kho Đa tầng & FEFO

| Method | Endpoint | Quyền (Role Access) | Mô tả nghiệp vụ |
|---|---|---|---|
| `GET` | `/api/v1/material-batches` | Kitchen Staff, Manager | Danh sách các lô nguyên liệu Bếp, hạn sử dụng và số lượng khả dụng |
| `POST` | `/api/v1/material-receipts` | Kitchen Staff | Nhập kho lô nguyên liệu mới từ nhà cung cấp ngoài |
| `GET` | `/api/v1/finished-goods/batches` | Coordinator, Kitchen Staff | Danh sách lô thành phẩm Bếp, ngày sản xuất, hạn sử dụng, số lượng khả dụng |
| `POST` | `/api/v1/inventory/allocations/override-fefo` | Coordinator, Manager | Ghi đè thứ tự xuất kho FEFO (bắt buộc nhập `override_reason`) |
| `GET` | `/api/v1/stores/{storeId}/inventory` | Store Staff, Manager | Tồn kho thực tế tại Cửa hàng nhượng quyền |
| `POST` | `/api/v1/store-inventory/batches/{id}/adjustments` | Manager | Điều chỉnh tồn kho cửa hàng (kiểm kê, hao hụt, hư hỏng) kèm lý do |

---

### 7. Module `shipment`: Giao vận & Điều phối

| Method | Endpoint | Quyền (Role Access) | Mô tả nghiệp vụ |
|---|---|---|---|
| `GET` | `/api/v1/shipments` | Coordinator, Kitchen Staff, Store Staff | Danh sách các chuyến giao hàng |
| `POST` | `/api/v1/shipments` | Coordinator | Tạo chuyến hàng cho Store đích, gán OrderItems và chọn FG Batches hợp lệ |
| `GET` | `/api/v1/shipments/{id}` | Coordinator, Store Staff | Chi tiết chuyến hàng, danh sách item, mã vận đơn |
| `POST` | `/api/v1/shipments/{id}/start-packing` | Kitchen Staff | Bắt đầu đóng gói hàng hóa (`PACKING`) |
| `POST` | `/api/v1/shipments/{id}/ready-to-dispatch` | Kitchen Staff | Xác nhận đóng gói xong, sẵn sàng bàn giao shipper |
| `POST` | `/api/v1/shipments/{id}/dispatch` | Coordinator | Xuất kho: trừ tồn kho thành phẩm Bếp, chuyển `IN_TRANSIT` |
| `POST` | `/api/v1/shipments/{id}/cancel` | Coordinator | Hủy chuyến hàng, giải phóng hàng đã giữ |
| `POST` | `/api/v1/webhooks/ahamove` | External / Ahamove | Webhook nhận cập nhật trạng thái giao hàng từ Ahamove |

---

### 8. Module `receiving`: Nhận hàng, Kiểm thử & Bất thường

| Method | Endpoint | Quyền (Role Access) | Mô tả nghiệp vụ |
|---|---|---|---|
| `POST` | `/api/v1/shipments/{shipmentId}/receiving/start` | Store Staff | Bắt đầu mở phiên kiểm hàng khi xe tới (`INSPECTING`) |
| `GET` | `/api/v1/receivings/{id}` | Store Staff, Coordinator | Chi tiết phiên nhận hàng và số lượng từng dòng |
| `PUT` | `/api/v1/receivings/{id}/items/{itemId}` | Store Staff | Cập nhật số lượng nhận: `received`, `accepted`, `rejected` |
| `POST` | `/api/v1/receiving-items/{id}/discrepancies` | Store Staff | Lập phiếu ghi nhận bất thường (Thiếu, Hỏng, Thừa, Sai loại) |
| `POST` | `/api/v1/receivings/{id}/complete` | Store Staff | Hoàn tất kiểm nhận: cộng kho cửa hàng, sinh BillableTransaction |
| `GET` | `/api/v1/discrepancies` | Coordinator, Manager | Danh sách các phiếu bất thường cần xử lý |
| `POST` | `/api/v1/discrepancies/{id}/resolve` | Coordinator, Manager | Chốt phương án xử lý (Replacement, Credit, Accept Extra, Close Shortfall) |
| `POST` | `/api/v1/order-items/{id}/settlements` | Coordinator, Manager | Đóng thiếu hụt không giao bù (`FulfillmentSettlement`) để hoàn tất nghĩa vụ đơn |

---

### 9. Module `billing` & `payment`: Hóa đơn & Thanh toán

| Method | Endpoint | Quyền (Role Access) | Mô tả nghiệp vụ |
|---|---|---|---|
| `GET` | `/api/v1/billable-transactions` | Manager, Store Staff | Danh sách các giao dịch tài chính phát sinh từ hàng thực nhận |
| `GET` | `/api/v1/invoices` | Manager, Store Staff | Danh sách hóa đơn bán hàng |
| `GET` | `/api/v1/invoices/{id}` | Manager, Store Staff | Chi tiết hóa đơn, các khoản điều chỉnh và lịch sử thanh toán |
| `POST` | `/api/v1/invoices/{id}/issue` | Manager | Phát hành hóa đơn chính thức (`ISSUED`), đóng băng số liệu, tính Due Date |
| `POST` | `/api/v1/invoices/{id}/adjustments` | Manager | Thêm khoản điều chỉnh tài chính (Credit/Debit) từ phiếu Discrepancy |
| `GET` | `/api/v1/billing-statements` | Manager, Store Staff | Danh sách bảng kê tài chính tháng |
| `POST` | `/api/v1/invoices/{id}/payments` | Store Staff, Manager | Tạo bản ghi thanh toán (Chuyển khoản ngân hàng hoặc tạo link VNPay) |
| `POST` | `/api/v1/payments/{id}/confirm` | Manager | Xác nhận đã nhận tiền vào tài khoản ngân hàng (`CONFIRMED`) |
| `POST` | `/api/v1/payments/{id}/reject` | Manager | Từ chối xác nhận thanh toán kèm lý do |
| `POST` | `/api/v1/integrations/payments/vnpay/ipn` | External / VNPay | Webhook IPN nhận kết quả thanh toán trực tuyến từ VNPay Gateway |

---

### 10. Module `policy`: Cấu hình Chính sách Vận hành

| Method | Endpoint | Quyền (Role Access) | Mô tả nghiệp vụ |
|---|---|---|---|
| `GET` | `/api/v1/policies/order-cutoff` | Coordinator, Manager | Xem cấu hình giờ chốt đơn hàng ngày |
| `PUT` | `/api/v1/policies/order-cutoff` | Manager | Cập nhật giờ chốt đơn hàng ngày |
| `GET` | `/api/v1/products/{id}/inventory-policy` | Manager | Xem chính sách Tồn kho an toàn và MRSL của sản phẩm |
| `PUT` | `/api/v1/products/{id}/inventory-policy` | Manager | Cập nhật target Safety Stock và số ngày MRSL |
| `GET` | `/api/v1/production-capacity` | Manager | Xem hạn mức công suất sản xuất tối đa của Bếp theo ngày |
| `PUT` | `/api/v1/production-capacity` | Manager | Cập nhật trần công suất sản xuất |
| `GET` | `/api/v1/payment-terms` | Manager | Xem chính sách thời hạn thanh toán (Payment Term Days) |
| `PUT` | `/api/v1/payment-terms` | Manager | Cập nhật thời hạn thanh toán hóa đơn |
