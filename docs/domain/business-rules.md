# Danh mục Quy tắc Nghiệp vụ (Business Rules Catalog)

> **Document ID:** CH-BR-MVP-2026.10  
> **Phiên bản:** 3.0 (BA Standard Restructure Alignment)  
> **Nguồn gốc:** Đối chiếu trực tiếp từ `ChickenHub Documentation/ChickenHub_Business_Rules.docx`

---

## 1. 12 Quyết định Nghiệp vụ Cốt lõi (Resolved Core Decisions - OBR)

| Mã OBR | Tiêu đề nghiệp vụ | Quyết định chuẩn hóa (Baseline Resolution) |
|---|---|---|
| **OBR-01** | Thứ tự ưu tiên phân bổ khi nguồn cung khan hiếm | Mặc định theo: (1) `requested_delivery_date ASC` → (2) `approved_at ASC`. Cho phép Coordinator/Manager can thiệp thủ công (bắt buộc nhập `override_reason`). Không cần thuật toán AI phức tạp trong MVP. |
| **OBR-02** | Quy định Giờ chốt đơn (Store Order Cut-off) | Cấu hình linh hoạt qua bảng chính sách nghiệp vụ (`order_cutoff_time`, ví dụ 17:00 ngày D-1). Đơn gửi sau giờ cut-off sẽ tự động bị từ chối chuyển sang ngày giao mong muốn nếu không đạt lead time. |
| **OBR-03** | Chính sách Tồn kho An toàn (Safety Stock Target) | Cấu hình định mức tồn kho tối thiểu theo từng Sản phẩm (`product_inventory_policy`). Công thức nhu cầu sản xuất ròng: `Nhu cầu sản xuất = Confirmed Demand + Target Safety Stock - Available FG - Eligible Existing Production`. |
| **OBR-04** | Mô hình Trần công suất sản xuất (Production Capacity) | Đóng vai trò làm hàng rào kiểm soát (Guardrail). Đặt giới hạn công suất tối đa theo Bếp/Ngày (ví dụ 500 kg/ngày). Cảnh báo hoặc chặn tạo Plan vượt trần nếu không có Manager override. |
| **OBR-05** | Hạn sử dụng Còn lại Tối thiểu (MRSL) | Thêm thuộc tính `minimum_remaining_shelf_life_days` vào Sản phẩm. Điều kiện hợp lệ để Batch thành phẩm được cấp cho Shipment: `expiry_date - planned_delivery_date >= product.minimum_remaining_shelf_life_days`. |
| **OBR-06** | Cơ chế Ghi đè FEFO (FEFO Override) | Mặc định xuất hàng theo `expiry_date ASC`. Chỉ `COORDINATOR` hoặc `MANAGER` được phép ghi đè FEFO và bắt buộc phải lưu: `override_by`, `override_reason`, `override_at`. Tuyệt đối không cho phép ghi đè đối với Batch hết hạn hoặc vi phạm MRSL. |
| **OBR-07** | Thời điểm trừ Tồn kho Nguyên liệu vật lý | Nguyên liệu chỉ được trừ thực tế khỏi `on_hand_quantity` khi Bếp bấm **Start Production** (`READY_TO_PRODUCE → IN_PRODUCTION`). Giai đoạn lập kế hoạch chỉ thực hiện **Reservation** (phong tỏa khả dụng). Khi **Complete Production**, ghi nhận đối soát chênh lệch vật tư thực tế. |
| **OBR-08** | Phân định trách nhiệm Hàng bất thường (Discrepancy Liability) | Trạng thái khởi tạo mặc định là `responsible_party = UNDETERMINED`. Sau khi bộ phận liên quan xác minh, chốt trách nhiệm: `KITCHEN`, `DELIVERY_PROVIDER`, `STORE`, hoặc `OTHER`. |
| **OBR-09** | Đóng nghĩa vụ khi Hàng thiếu không giao bù (Settled Shortfall) | Bổ sung thực thể `FulfillmentSettlement` với các loại: `CLOSE_SHORTFALL`, `CREDIT_AND_CLOSE`, `NO_REPLACEMENT`. Đơn hàng được coi là hoàn tất khi: `SUM(Accepted Qty) + SUM(Settled Shortfall Qty) >= Approved Qty`. |
| **OBR-10** | Chính sách Gom Hóa đơn (Invoice Grouping) | Baseline MVP áp dụng chính sách: **1 Completed Receiving → Tối đa 1 Active Invoice**. Hóa đơn tập hợp toàn bộ các `BillableTransaction` chưa thanh toán phát sinh từ đợt nhận hàng đó. |
| **OBR-11** | Hạn thanh toán Hóa đơn (Invoice Due Date) | Tính toán tự động theo chính sách kỳ hạn thanh toán: `due_date = invoice_date + payment_term_days`. Không hard-code số ngày trong mã nguồn. |
| **OBR-12** | Khép kỳ Bảng kê tháng (Billing Statement Closing) | 1 Store + 1 Tháng = 1 Bảng kê. Bảng kê chỉ được chuyển sang trạng thái `CLOSED` khi tất cả Hóa đơn trong kỳ đều ở trạng thái tài chính cuối cùng (`PAID` hoặc `CANCELLED`). |

---

## 2. Danh mục Quy tắc Nghiệp vụ theo Miền (Business Rules Summary)

### 2.1 Identity & Organization (IAM / ORG)
- **BR-IAM-01:** Mọi request nghiệp vụ đều phải được xác thực qua JWT hợp lệ và phân quyền theo Role/Privilege.
- **BR-IAM-02:** Tài khoản `STORE_STAFF` bắt buộc phải gắn liền với một `store_id` cố định.
- **BR-IAM-03:** Store Staff chỉ được truy vấn và thao tác trên dữ liệu thuộc quyền sở hữu của Cửa hàng mình (`user.store_id == resource.store_id`).
- **BR-ORG-01:** Mô hình MVP gồm 1 Bếp trung tâm (`CentralKitchen`) và 1 Kho bếp (`KitchenWarehouse`).
- **BR-ORG-02:** Mỗi Cửa hàng nhượng quyền (`FranchiseStore`) sở hữu đúng 1 Kho cửa hàng (`StoreWarehouse`).
- **BR-ORG-03:** Toàn bộ thông tin địa chỉ Cửa hàng và Bếp phải được chuẩn hóa tọa độ địa lý (Latitude/Longitude) qua Goong API để phục vụ tính cự ly giao vận.

### 2.2 Catalog & Recipe (CAT / RCP)
- **BR-CAT-01:** Sản phẩm chỉ được phép đưa vào đơn đặt hàng khi có `status = ACTIVE` và `orderable = TRUE`.
- **BR-CAT-02:** Mỗi Sản phẩm bắt buộc phải khai báo `shelf_life_days` và `minimum_remaining_shelf_life_days` (MRSL).
- **BR-CAT-03:** Giá bán niêm yết (`current_price`) là giá hiện hành; khi đơn hàng được duyệt, giá này được đóng băng vào `unit_price_snapshot` và không thay đổi hồi tố.
- **BR-RCP-01:** Một Sản phẩm có thể có nhiều phiên bản Recipe, nhưng tại một thời điểm chỉ có **tối đa 1 phiên bản ở trạng thái ACTIVE**.
- **BR-RCP-02:** Recipe ở trạng thái ACTIVE đã được sử dụng trong bất kỳ Production Plan nào thì **không được phép chỉnh sửa trực tiếp**; nếu có thay đổi công thức, phải tạo Version mới.
- **BR-RCP-03:** Định mức vật tư trong Recipe Detail: `required_quantity > 0` và liên kết với một `material_id` hợp lệ.

### 2.3 Store Ordering & Demand (ORD / DEM)
- **BR-ORD-01:** Đơn hàng khởi tạo ở trạng thái `DRAFT`, Cửa hàng có toàn quyền thêm/sửa/xóa item.
- **BR-ORD-02:** Khi nhấn `submit()`, đơn chuyển sang `SUBMITTED`, kiểm tra số lượng item > 0 và `requested_delivery_date` hợp lệ.
- **BR-ORD-03:** Khi Coordinator nhấn `startReview()`, đơn chuyển sang `UNDER_REVIEW`. Đây là điểm khóa chỉnh sửa của Cửa hàng.
- **BR-ORD-04:** Điều chỉnh số lượng: `0 <= approved_quantity <= requested_quantity`.
- **BR-ORD-05:** Coordinator có thể yêu cầu Cửa hàng chỉnh sửa (`REVISION_REQUESTED`), đơn quay về để Cửa hàng cập nhật và gửi lại (`resubmit()`).
- **BR-ORD-06:** Coordinator có quyền từ chối (`REJECTED`) kèm theo lý do bắt buộc.
- **BR-ORD-07:** Cửa hàng chỉ được hủy đơn (`CANCELLED`) khi đơn ở trạng thái `DRAFT` hoặc `SUBMITTED`.
- **BR-DEM-01:** **Confirmed Demand** phục vụ lập kế hoạch sản xuất CHỈ được tính từ `approved_quantity` của các đơn ở trạng thái `APPROVED` hoặc `FULFILLING`.
- **BR-DEM-02:** Các đơn ở trạng thái `DRAFT`, `SUBMITTED`, `REVISION_REQUESTED`, `REJECTED`, `CANCELLED` tuyệt đối không được đưa vào Confirmed Demand.

### 2.4 Production Planning & Material (PRD / MAT)
- **BR-PRD-01:** Mỗi `ProductionPlan` sản xuất đúng 1 Sản phẩm và dùng snapshot của 1 Recipe version ACTIVE.
- **BR-PRD-02:** Nhu cầu vật tư (`MaterialRequirement`) được snapshot cố định khi lập Plan: `required_quantity = recipe.required_quantity × planned_quantity / recipe.standard_yield`.
- **BR-PRD-03:** Plan chỉ được chuyển sang `READY_TO_PRODUCE` khi đã kiểm tra đủ vật tư khả dụng và tổng công suất ngày không vi phạm trần Capacity.
- **BR-MAT-01:** Quản lý kho nguyên liệu theo từng Lô (`MaterialBatch`) với hạn sử dụng và số lượng khả dụng: `Available = on_hand_quantity - reserved_quantity`.
- **BR-MAT-02:** Luôn đảm bảo bất biến: `0 <= reserved_quantity <= on_hand_quantity`.
- **BR-MAT-03:** Xuất vật tư thực tế diễn ra khi bấm `startProduction()`: giảm `on_hand_quantity`, giảm `reserved_quantity`, ghi nhận biến động `PRODUCTION_ISSUE`.
- **BR-MAT-04:** Khi bấm `completeProduction()`: đối soát chênh lệch vật tư thực tế và ghi nhận thành phẩm vào kho.

### 2.5 Finished Goods & FEFO (FGI)
- **BR-FGI-01:** Thành phẩm sản xuất xong được tạo thành Lô (`FinishedGoodsBatch`) có `production_date` và `expiry_date`.
- **BR-FGI-02:** Thuật toán phân bổ tự động tuân thủ nguyên tắc **FEFO (First-Expired, First-Out)**: Ưu tiên xuất lô có hạn sử dụng gần nhất.
- **BR-FGI-03:** Kiểm tra điều kiện MRSL: Không phân bổ lô hàng cho Shipment nếu hạn sử dụng còn lại tại ngày giao < `product.minimum_remaining_shelf_life_days`.
- **BR-FGI-04:** Ghi đè FEFO yêu cầu quyền Coordinator/Manager kèm lý do nghiệp vụ bắt buộc (`override_reason`).

### 2.6 Shipment & Logistics (SHP)
- **BR-SHP-01:** Tất cả các item trong cùng một `Shipment` bắt buộc phải có chung một Cửa hàng đích (`destination_store_id`).
- **BR-SHP-02:** Mỗi `ShipmentItem` liên kết đúng một `StoreOrderItem` và xuất từ một `FinishedGoodsBatch` cụ thể.
- **BR-SHP-03:** Cho phép giao một phần (`Partial Shipment`): Một dòng đơn hàng có thể giao qua nhiều đợt Shipment.
- **BR-SHP-04:** Cho phép gom chuyến (`Consolidated Shipment`): Nhiều dòng đơn hàng từ các đơn khác nhau của cùng 1 Store có thể gom vào 1 chuyến xe.
- **BR-SHP-05:** Lệnh xuất kho `dispatch()` là atomic transaction: Trừ kho thành phẩm Bếp, giải phóng Reservation, chuyển Shipment sang `IN_TRANSIT`.
- **BR-SHP-06:** Tích hợp đối tác giao hàng (Ahamove): Cập nhật mã vận đơn `provider_delivery_id` và trạng thái chuyến đi qua Webhook. Lưu ý: Ahamove `DELIVERED` chỉ là trạng thái giao hàng của shipper, KHÔNG tương đương với Store `ACCEPTED`.

### 2.7 Receiving & Discrepancy (REC / DIS / FUL)
- **BR-REC-01:** Khi xe giao đến, Store Staff mở phiên kiểm hàng (`PENDING → INSPECTING`).
- **BR-REC-02:** Bất biến kiểm hàng: `accepted_quantity + rejected_quantity = received_quantity`.
- **BR-REC-03:** Chỉ có `accepted_quantity` mới được cộng vào kho cửa hàng (`StoreInventoryBatch`) và tính vào hóa đơn.
- **BR-DIS-01:** Mọi sai lệch (Thiếu, Hỏng, Thừa, Sai loại) đều phải lập phiếu `Discrepancy`.
- **BR-DIS-02:** Hàng thừa đạt chuẩn được xử lý qua `ACCEPT_EXTRA` (được duyệt bởi Manager/Coordinator) và sẽ phát sinh dòng công nợ bổ sung độc lập.
- **BR-FUL-01:** Bất biến hoàn tất đơn hàng: `Fulfilled Obligation = SUM(Accepted Quantity) + SUM(Settled Shortfall Quantity)`.
- **BR-FUL-02:** Khi hai bên đồng ý không giao bù số lượng thiếu, tạo `FulfillmentSettlement` loại `CLOSE_SHORTFALL` để đóng đơn hàng hợp lệ.

### 2.8 Billing, Invoicing & Payments (BIL / PAY / BST)
- **BR-BIL-01:** Dữ liệu tính tiền sinh ra dưới dạng `BillableTransaction` bất biến: `amount = accepted_quantity × unit_price_snapshot`.
- **BR-BIL-02:** Mỗi đợt Nhận hàng hoàn tất (`Receiving COMPLETED`) sẽ phát hành 1 Hóa đơn (`Invoice`).
- **BR-BIL-03:** Hóa đơn khi đã chuyển sang `ISSUED` sẽ đóng băng toàn bộ số liệu; việc điều chỉnh tài chính do sai lệch hàng hóa phải thực hiện qua `BillingAdjustment` (CREDIT / DEBIT).
- **BR-PAY-01:** Hỗ trợ thanh toán từng phần (Partial Payment): Một Invoice có thể có nhiều đợt thanh toán.
- **BR-PAY-02:** Công nợ còn lại: `Outstanding = Invoice Total - SUM(Confirmed Payments)`.
- **BR-PAY-03:** Trạng thái thanh toán hóa đơn:
  - Chưa thanh toán: `ISSUED`
  - Đã thanh toán 1 phần (`0 < Confirmed Paid < Total`): `PARTIALLY_PAID`
  - Đã thanh toán đủ (`Confirmed Paid >= Total`): `PAID`
- **BR-BST-01:** Bảng kê tài chính tháng (`BillingStatement`) tổng hợp toàn bộ Hóa đơn của 1 Cửa hàng trong 1 tháng dương lịch.
- **BR-BST-02:** Bảng kê chỉ được khép kỳ (`CLOSED`) khi tất cả Hóa đơn trong kỳ đều ở trạng thái cuối cùng (`PAID` hoặc `CANCELLED`).
