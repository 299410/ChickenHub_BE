# ADR-002: Chốt Nghĩa vụ Tài chính Dựa trên Hàng Thực nhận Đạt chuẩn (Accepted Quantity)

## Trạng thái
**ACCEPTED** (Chấp thuận - Baseline Financial Rule)

## Ngày quyết định
2026-10-26

## Ngữ cảnh (Context)
Trong chuỗi cung ứng thực phẩm nhượng quyền F&B, số lượng hàng xuất từ Bếp trung tâm (Shipped Quantity) và số lượng hàng thực tế nhận được tại Cửa hàng (Received Quantity) thường xuyên xảy ra sai lệch do:
- Hư hỏng, dập nát trong quá trình vận chuyển của đơn vị logistics (Damaged).
- Thất thoát hoặc giao thiếu thùng hàng (Missing).
- Giao nhầm mã hàng hoặc thừa hàng (Excess / Wrong Product).

Cần xác định điểm chốt chặn phát sinh nghĩa vụ tài chính (Billable Fact) giữa Bếp trung tâm và Cửa hàng nhượng quyền: Tính tiền dựa trên số lượng đặt (Requested), số lượng duyệt (Approved), số lượng xuất kho (Shipped) hay số lượng thực nhận đạt chuẩn (Accepted)?

## Quyết định (Decision)
Hệ thống ChickenHub quyết định:
1. **`Accepted Quantity` tại khâu Store Receiving là căn cứ DUY NHẤT** để ghi nhận giao dịch tính tiền (`BillableTransaction`) và phát hành Hóa đơn (`Invoice`).
2. Tuyệt đối **KHÔNG** dùng Shipped Quantity, Delivered Quantity hoặc Received Quantity thô để tính tiền.
3. Hàng thừa đạt chuẩn chỉ được tính tiền khi được duyệt theo quy trình `ACCEPT_EXTRA`. Khi đó, hệ thống sinh một `BillableTransaction` mới độc lập, không chỉnh sửa bản ghi ban đầu.

## Hệ quả (Consequences)

### Tích cực:
- **Minh bạch tài chính:** Cửa hàng chỉ phải trả tiền cho những gì họ thực sự nhận được và đạt chuẩn chất lượng. Triệt tiêu tranh chấp công nợ giữa bên nhượng quyền và bên nhận quyền.
- **Bảo vệ toàn vẹn kho bãi:** Tồn kho Cửa hàng (`StoreInventoryBatch`) tăng chính xác theo `Accepted Quantity`, khớp hoàn toàn 1:1 với hóa đơn tính tiền.
- **Tuân thủ quy tắc kiểm toán (Auditing):** Mỗi dòng hóa đơn đều truy vết ngược trực tiếp về đúng đợt kiểm hàng và mã shipment cụ thể.

### Tiêu cực / Hạn chế:
- Luồng hoàn tất nhận hàng (`completeReceiving`) đòi hỏi quy trình kiểm hàng nghiêm ngặt từ Store Staff.
- Trách nhiệm đối với hàng hỏng/thiếu do đơn vị vận chuyển (Ahamove) cần được xử lý bồi hoàn riêng qua quy trình `Discrepancy` thay vì trừ trực tiếp vào đơn hàng ban đầu.
