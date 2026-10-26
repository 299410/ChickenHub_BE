# ADR-003: Quản lý Xuất kho Thành phẩm theo FEFO và Ràng buộc Hạn sử dụng Tối thiểu (MRSL)

## Trạng thái
**ACCEPTED** (Chấp thuận - Baseline Inventory Rule)

## Ngày quyết định
2026-10-26 (OBR-05, OBR-06)

## Ngữ cảnh (Context)
Nguyên liệu và thành phẩm trong chuỗi nhà hàng thức ăn nhanh có hạn sử dụng ngắn (Perishable Goods). Nếu áp dụng phương pháp FIFO (First-In, First-Out) thông thường, các lô hàng sản xuất sau nhưng có hạn dùng ngắn hơn có nguy cơ bị tồn kho và hết hạn. Đồng thời, nếu giao một lô hàng sắp hết hạn cho Cửa hàng, Cửa hàng sẽ không kịp bán hoặc chế biến, dẫn đến hao hụt.

## Quyết định (Decision)
Hệ thống quyết định áp dụng bộ quy tắc kiểm soát xuất kho thành phẩm kép:
1. **Thuật toán FEFO (First-Expired, First-Out):**
   - Mặc định hệ thống tự động chọn các lô thành phẩm (`FinishedGoodsBatch`) có `expiry_date ASC` còn hạn sử dụng và có số lượng khả dụng > 0.
2. **Ràng buộc Hạn sử dụng Còn lại Tối thiểu (MRSL):**
   - Mỗi Sản phẩm bắt buộc khai báo `minimum_remaining_shelf_life_days`.
   - Một lô hàng chỉ đủ điều kiện cấp phát cho Shipment nếu thỏa mãn điều kiện tại ngày giao hàng:
     `expiry_date - planned_delivery_date >= product.minimum_remaining_shelf_life_days`
   - Lô hàng không thỏa mãn MRSL sẽ bị loại khỏi danh sách gợi ý xuất kho.
3. **Quy trình Ghi đè FEFO có kiểm soát (FEFO Override Protocol):**
   - Chỉ người dùng có vai trò `COORDINATOR` hoặc `MANAGER` mới có thẩm quyền chọn lô khác với gợi ý của FEFO.
   - Thao tác ghi đè bắt buộc phải lưu vết kiểm toán: `override_by`, `override_reason`, `override_at`.
   - **Cấm kỵ:** Tuyệt đối không cho phép ghi đè đối với lô đã hết hạn hoặc vi phạm ràng buộc MRSL.

## Hệ quả (Consequences)

### Tích cực:
- Giảm thiểu tối đa tỷ lệ hủy hàng do hết hạn tại Bếp trung tâm.
- Đảm bảo chất lượng thực phẩm và thời gian lưu kho an toàn tại Cửa hàng nhượng quyền.
- Minh bạch lý do khi có can thiệp thủ công vào quy trình xuất kho.

### Tiêu cực / Hạn chế:
- Thuật toán truy vấn cần lọc và kiểm tra ngày động trên mỗi lần lập kế hoạch giao hàng.
