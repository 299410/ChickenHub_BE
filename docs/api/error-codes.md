# Danh mục Mã Lỗi Nghiệp vụ (Domain Error Catalog)

> **Document ID:** CH-ERR-MVP-2026.10  
> **Nguồn gốc:** Đối chiếu trực tiếp từ Section 5.3 của `ChickenHub Documentation/CHICKENHUB SYSTEM SPECIFICATION.docx`

Tất cả các exception nghiệp vụ trong mã nguồn Backend kế thừa từ `shared.exception.BusinessException` và được `GlobalExceptionHandler` ánh xạ thành mã lỗi và HTTP Status thống nhất theo bảng dưới đây:

---

## 1. Lỗi Xác thực & Phân quyền (IAM & Security)

| Mã lỗi (Domain Error Code) | HTTP Status | Thông điệp mặc định / Ngữ cảnh |
|---|---|---|
| `UNAUTHORIZED` | 401 | Phiên đăng nhập hết hạn hoặc token không hợp lệ. |
| `ACCESS_DENIED` | 403 | Người dùng không có quyền thực thi thao tác này. |
| `OBJECT_SCOPE_VIOLATION` | 403 | Nhân viên cửa hàng không được phép truy cập dữ liệu của cửa hàng khác. |
| `USER_NOT_FOUND` | 404 | Không tìm thấy người dùng. |
| `USER_INACTIVE` | 403 | Tài khoản người dùng đã bị vô hiệu hóa. |

---

## 2. Lỗi Đơn đặt hàng (Ordering & Demand)

| Mã lỗi (Domain Error Code) | HTTP Status | Thông điệp mặc định / Ngữ cảnh |
|---|---|---|
| `ORDER_NOT_FOUND` | 404 | Không tìm thấy đơn đặt hàng. |
| `ORDER_INVALID_STATE` | 409 | Trạng thái hiện tại của đơn hàng không cho phép thực thi hành động này. |
| `ORDER_LOCKED` | 409 | Đơn hàng đang được xem xét (UNDER_REVIEW), đã bị khóa quyền chỉnh sửa. |
| `ORDER_PRODUCT_NOT_ORDERABLE` | 422 | Sản phẩm đã tạm ngừng kinh doanh hoặc không mở cho đặt hàng. |
| `ORDER_DELIVERY_DATE_INVALID` | 422 | Ngày giao hàng mong muốn không hợp lệ (phải sau ngày hiện tại). |
| `ORDER_CUTOFF_PASSED` | 422 | Đã quá giờ chốt đơn (Cut-off time) của ngày giao hàng mong muốn. |
| `ORDER_ITEM_QUANTITY_INVALID` | 422 | Số lượng đặt hoặc số lượng duyệt phải lớn hơn 0 và không vượt quá số lượng đặt. |

---

## 3. Lỗi Lập kế hoạch & Sản xuất (Production)

| Mã lỗi (Domain Error Code) | HTTP Status | Thông điệp mặc định / Ngữ cảnh |
|---|---|---|
| `PRODUCTION_PLAN_NOT_FOUND` | 404 | Không tìm thấy kế hoạch sản xuất. |
| `PRODUCTION_PLAN_INVALID_STATE` | 409 | Kế hoạch sản xuất không ở trạng thái hợp lệ để thực thi. |
| `PRODUCTION_MATERIAL_NOT_READY` | 409 | Chưa phong tỏa đủ 100% nguyên liệu khả dụng để chuyển sang READY_TO_PRODUCE. |
| `PRODUCTION_CAPACITY_EXCEEDED` | 422 | Tổng sản lượng trong ngày vượt quá trần công suất tối đa của Bếp. |
| `RECIPE_NOT_ACTIVE` | 422 | Không tìm thấy công thức sản xuất ACTIVE cho sản phẩm này. |

---

## 4. Lỗi Quản lý Kho & Hạn sử dụng (Inventory & FEFO)

| Mã lỗi (Domain Error Code) | HTTP Status | Thông điệp mặc định / Ngữ cảnh |
|---|---|---|
| `MATERIAL_BATCH_NOT_FOUND` | 404 | Không tìm thấy lô nguyên liệu. |
| `MATERIAL_INSUFFICIENT_AVAILABLE` | 409 | Số lượng nguyên liệu khả dụng trong kho không đủ để phong tỏa hoặc xuất kho. |
| `FG_BATCH_NOT_FOUND` | 404 | Không tìm thấy lô thành phẩm. |
| `FG_INSUFFICIENT_AVAILABLE` | 409 | Số lượng thành phẩm khả dụng không đủ để phân bổ hoặc giao hàng. |
| `MRSL_VIOLATION` | 422 | Lô thành phẩm không đạt hạn sử dụng tối thiểu còn lại (MRSL) tại ngày giao hàng. |
| `FEFO_OVERRIDE_UNAUTHORIZED` | 403 | Chỉ Coordinator hoặc Manager mới có quyền ghi đè thứ tự xuất kho FEFO. |
| `FEFO_OVERRIDE_REASON_REQUIRED` | 422 | Bắt buộc phải nhập lý do khi ghi đè thứ tự xuất kho FEFO. |
| `BATCH_EXPIRED` | 422 | Lô hàng đã hết hạn sử dụng, tuyệt đối không được phép xuất kho. |

---

## 5. Lỗi Giao nhận & Kiểm thử (Shipment & Receiving)

| Mã lỗi (Domain Error Code) | HTTP Status | Thông điệp mặc định / Ngữ cảnh |
|---|---|---|
| `SHIPMENT_NOT_FOUND` | 404 | Không tìm thấy chuyến hàng. |
| `SHIPMENT_INVALID_STATE` | 409 | Trạng thái chuyến hàng không cho phép thực hiện hành động này. |
| `SHIPMENT_BATCH_INELIGIBLE` | 422 | Lô hàng gán vào shipment không đạt tiêu chuẩn xuất kho. |
| `RECEIVING_NOT_FOUND` | 404 | Không tìm thấy phiên nhận hàng. |
| `RECEIVING_INVALID_STATE` | 409 | Phiên nhận hàng không ở trạng thái hợp lệ để cập nhật hoặc hoàn tất. |
| `RECEIVING_QUANTITY_INVALID` | 422 | Bất biến không thỏa mãn: Tổng số lượng chấp nhận + từ chối phải bằng số lượng nhận. |
| `DISCREPANCY_NOT_FOUND` | 404 | Không tìm thấy phiếu bất thường hàng hóa. |
| `DISCREPANCY_ALREADY_RESOLVED` | 409 | Phiếu bất thường đã được xử lý xong, không thể chỉnh sửa. |

---

## 6. Lỗi Hóa đơn & Thanh toán (Billing & Payment)

| Mã lỗi (Domain Error Code) | HTTP Status | Thông điệp mặc định / Ngữ cảnh |
|---|---|---|
| `INVOICE_NOT_FOUND` | 404 | Không tìm thấy hóa đơn. |
| `INVOICE_ALREADY_ISSUED` | 409 | Hóa đơn đã được phát hành chính thức, không thể thay đổi trực tiếp. |
| `INVOICE_INVALID_STATE` | 409 | Trạng thái hóa đơn không hợp lệ cho thao tác này. |
| `PAYMENT_DUPLICATE_REFERENCE` | 409 | Mã tham chiếu thanh toán (mã giao dịch) đã tồn tại trong hệ thống. |
| `PAYMENT_AMOUNT_EXCEEDED` | 422 | Số tiền thanh toán vượt quá số dư công nợ còn lại của hóa đơn. |
| `BILLING_STATEMENT_CANNOT_CLOSE` | 409 | Bảng kê tháng còn chứa hóa đơn chưa thanh toán xong, không thể khép kỳ. |

---

## 7. Lỗi Kỹ thuật Toàn cục (System & Concurrency)

| Mã lỗi (Domain Error Code) | HTTP Status | Thông điệp mặc định / Ngữ cảnh |
|---|---|---|
| `OPTIMISTIC_LOCK_CONFLICT` | 409 | Dữ liệu đã bị thay đổi bởi phiên làm việc khác. Vui lòng tải lại và thử lại. |
| `EXTERNAL_SERVICE_ERROR` | 502 | Lỗi khi kết nối với đối tác bên ngoài (Ahamove / Goong / VNPay). |
| `INTERNAL_SERVER_ERROR` | 500 | Đã xảy ra lỗi nội bộ không xác định trong hệ thống. |
