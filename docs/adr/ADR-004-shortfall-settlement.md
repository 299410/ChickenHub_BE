# ADR-004: Xử lý Đóng Đơn hàng khi Giao thiếu không Giao bù (Fulfillment Settlement)

## Trạng thái
**ACCEPTED** (Chấp thuận - Baseline Order Fulfillment Rule)

## Ngày quyết định
2026-10-26 (OBR-09)

## Ngữ cảnh (Context)
Trong thực tế giao hàng:
- Cửa hàng được duyệt giao 100 kg gà phi lê (`approved_quantity = 100`).
- Khi kiểm hàng, thực nhận đạt chuẩn chỉ là 95 kg (`accepted_quantity = 95`).
- 5 kg còn lại bị thiếu hoặc dập nát.
- Hai bên thỏa thuận không giao bù 5 kg này (do cửa hàng đã hết ca bán hoặc bếp không còn nguyên liệu bù kịp trong ngày).

**Vấn đề:** Nếu hệ thống chỉ tính đơn hoàn tất khi `SUM(Accepted Quantity) == Approved Quantity`, đơn hàng này sẽ bị treo vĩnh viễn ở trạng thái `FULFILLING`. Nhưng nếu tự động sửa `approved_quantity = 95` thì sẽ làm sai lệch lịch sử phê duyệt ban đầu của Coordinator.

## Quyết định (Decision)
Hệ thống bổ sung thực thể nghiệp vụ **`FulfillmentSettlement`**:
1. Cho phép Coordinator/Manager lập biên bản đóng phần thiếu hụt với các loại hình:
   - `CLOSE_SHORTFALL`: Đóng phần thiếu, không giao bù.
   - `CREDIT_AND_CLOSE`: Ghi nhận công nợ bồi hoàn và đóng đơn.
   - `NO_REPLACEMENT`: Xác nhận hủy phần còn thiếu.
2. Công thức đánh giá hoàn tất nghĩa vụ đơn hàng:
   `Fulfilled Obligation = SUM(Accepted Quantity) + SUM(Settled Shortfall Quantity)`
3. Đơn hàng được phép chuyển sang trạng thái `COMPLETED` khi:
   `Fulfilled Obligation >= approved_quantity` (cho tất cả các dòng sản phẩm trong đơn) và không còn phiếu `Discrepancy` nào đang mở (`OPEN`).

## Hệ quả (Consequences)

### Tích cực:
- Cho phép khép lại vòng đời đơn hàng sạch sẽ, không bị treo trạng thái `FULFILLING`.
- Bảo toàn tính trung thực của dữ liệu lịch sử: `approved_quantity` ban đầu vẫn là 100 kg, `accepted_quantity` thực tế vẫn là 95 kg, và 5 kg được ghi nhận giải trình rõ ràng qua `FulfillmentSettlement`.

### Tiêu cực / Hạn chế:
- Cần xây dựng thêm UI và API cho tính năng giải quyết shortfall.
