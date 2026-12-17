package com.chickenhub.shared.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Standard enterprise error codes dictionary.
 * Maps domain errors to HTTP Status and machine-readable error codes.
 */
@Getter
public enum ErrorCode {

    // 400 Bad Request
    BAD_REQUEST(HttpStatus.BAD_REQUEST, "BAD_REQUEST", "Yêu cầu không hợp lệ"),
    VALIDATION_FAILED(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Dữ liệu đầu vào không hợp lệ"),
    DOMAIN_RULE_VIOLATION(HttpStatus.BAD_REQUEST, "DOMAIN_RULE_VIOLATION", "Vi phạm quy tắc nghiệp vụ hệ thống"),
    RECEIVING_ITEM_SUM_MISMATCH(HttpStatus.BAD_REQUEST, "RECEIVING_ITEM_SUM_MISMATCH", "Tổng số lượng chấp nhận và từ chối phải bằng số lượng thực nhận"),

    // 401 Unauthorized
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Yêu cầu xác thực tài khoản"),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Email hoặc mật khẩu không chính xác"),
    TOKEN_EXPIRED(HttpStatus.UNAUTHORIZED, "TOKEN_EXPIRED", "Phiên đăng nhập đã hết hạn"),
    TOKEN_INVALID(HttpStatus.UNAUTHORIZED, "TOKEN_INVALID", "Mã xác thực không hợp lệ"),

    // 403 Forbidden
    FORBIDDEN(HttpStatus.FORBIDDEN, "FORBIDDEN", "Bạn không có quyền thực hiện hành động này"),
    STORE_ACCESS_DENIED(HttpStatus.FORBIDDEN, "STORE_ACCESS_DENIED", "Bạn chỉ được thao tác trên cửa hàng được phân công"),

    // 404 Not Found
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "Không tìm thấy dữ liệu yêu cầu"),
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Không tìm thấy người dùng"),
    STORE_NOT_FOUND(HttpStatus.NOT_FOUND, "STORE_NOT_FOUND", "Không tìm thấy cửa hàng"),
    PRODUCT_NOT_FOUND(HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND", "Không tìm thấy sản phẩm"),
    ORDER_NOT_FOUND(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Không tìm thấy đơn đặt hàng"),
    PRODUCTION_PLAN_NOT_FOUND(HttpStatus.NOT_FOUND, "PRODUCTION_PLAN_NOT_FOUND", "Không tìm thấy kế hoạch sản xuất"),
    BATCH_NOT_FOUND(HttpStatus.NOT_FOUND, "BATCH_NOT_FOUND", "Không tìm thấy lô hàng trong kho"),
    MATERIAL_BATCH_NOT_FOUND(HttpStatus.NOT_FOUND, "MATERIAL_BATCH_NOT_FOUND", "Không tìm thấy lô nguyên liệu trong kho"),
    FG_BATCH_NOT_FOUND(HttpStatus.NOT_FOUND, "FG_BATCH_NOT_FOUND", "Không tìm thấy lô thành phẩm trong kho"),
    SHIPMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "SHIPMENT_NOT_FOUND", "Không tìm thấy chuyến hàng"),
    RECEIVING_NOT_FOUND(HttpStatus.NOT_FOUND, "RECEIVING_NOT_FOUND", "Không tìm thấy biên bản nhận hàng"),
    INVOICE_NOT_FOUND(HttpStatus.NOT_FOUND, "INVOICE_NOT_FOUND", "Không tìm thấy hóa đơn"),

    // 409 Conflict & Concurrency
    OPTIMISTIC_LOCK_CONFLICT(HttpStatus.CONFLICT, "OPTIMISTIC_LOCK_CONFLICT", "Dữ liệu đã bị thay đổi bởi người khác, vui lòng tải lại trang"),
    RESOURCE_ALREADY_EXISTS(HttpStatus.CONFLICT, "RESOURCE_ALREADY_EXISTS", "Dữ liệu đã tồn tại trong hệ thống"),
    ORDER_INVALID_STATE(HttpStatus.CONFLICT, "ORDER_INVALID_STATE", "Trạng thái đơn hàng không cho phép thực hiện thao tác này"),
    PRODUCTION_PLAN_INVALID_STATE(HttpStatus.CONFLICT, "PRODUCTION_PLAN_INVALID_STATE", "Trạng thái kế hoạch sản xuất không hợp lệ"),
    PRODUCTION_MATERIAL_NOT_READY(HttpStatus.CONFLICT, "PRODUCTION_MATERIAL_NOT_READY", "Chưa phong tỏa đủ 100% nguyên liệu khả dụng để chuyển sang READY_TO_PRODUCE"),
    SHIPMENT_INVALID_STATE(HttpStatus.CONFLICT, "SHIPMENT_INVALID_STATE", "Trạng thái chuyến hàng không hợp lệ"),
    RECEIVING_ALREADY_COMPLETED(HttpStatus.CONFLICT, "RECEIVING_ALREADY_COMPLETED", "Biên bản nhận hàng đã hoàn tất trước đó"),
    INVOICE_ALREADY_ISSUED(HttpStatus.CONFLICT, "INVOICE_ALREADY_ISSUED", "Hóa đơn đã phát hành và đóng băng, không thể chỉnh sửa"),

    // 422 Unprocessable Entity - Supply Chain Domain Invariants
    ORDER_PRODUCT_NOT_ORDERABLE(HttpStatus.UNPROCESSABLE_ENTITY, "ORDER_PRODUCT_NOT_ORDERABLE", "Sản phẩm không ở trạng thái ACTIVE hoặc không được phép đặt hàng"),
    MATERIAL_INSUFFICIENT_AVAILABLE(HttpStatus.UNPROCESSABLE_ENTITY, "MATERIAL_INSUFFICIENT_AVAILABLE", "Nguyên liệu khả dụng trong kho không đủ để phong tỏa sản xuất"),
    FG_INSUFFICIENT_AVAILABLE(HttpStatus.UNPROCESSABLE_ENTITY, "FG_INSUFFICIENT_AVAILABLE", "Thành phẩm khả dụng (đạt chuẩn MRSL) trong kho không đủ để phân bổ/xuất hàng"),
    SHIPMENT_STORE_MISMATCH(HttpStatus.UNPROCESSABLE_ENTITY, "SHIPMENT_STORE_MISMATCH", "Tất cả mặt hàng trong cùng một chuyến giao hàng phải thuộc cùng một Cửa hàng đích"),
    PRODUCTION_CAPACITY_EXCEEDED(HttpStatus.UNPROCESSABLE_ENTITY, "PRODUCTION_CAPACITY_EXCEEDED", "Tổng sản lượng trong ngày vượt quá trần công suất tối đa của Bếp"),
    RECIPE_NOT_ACTIVE(HttpStatus.UNPROCESSABLE_ENTITY, "RECIPE_NOT_ACTIVE", "Không tìm thấy công thức sản xuất ACTIVE cho sản phẩm này"),
    BATCH_EXPIRED(HttpStatus.UNPROCESSABLE_ENTITY, "BATCH_EXPIRED", "Lô hàng đã hết hạn sử dụng, tuyệt đối không được phép xuất kho"),
    INVENTORY_NEGATIVE_STOCK(HttpStatus.UNPROCESSABLE_ENTITY, "INVENTORY_NEGATIVE_STOCK", "Hành động dẫn tới tồn kho âm, giao dịch bị hủy"),
    MRSL_VIOLATION_EXPIRY_TOO_SHORT(HttpStatus.UNPROCESSABLE_ENTITY, "MRSL_VIOLATION_EXPIRY_TOO_SHORT", "Lô hàng vi phạm tỷ lệ hạn dùng tối thiểu (MRSL), không thể xuất cho cửa hàng"),
    FEFO_OVERRIDE_REQUIRES_REASON(HttpStatus.UNPROCESSABLE_ENTITY, "FEFO_OVERRIDE_REQUIRES_REASON", "Bỏ qua thứ tự FEFO bắt buộc phải cung cấp lý do kiểm toán"),

    // 500 Internal Server Error
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_SERVER_ERROR", "Lỗi xử lý nội bộ hệ thống");

    private final HttpStatus httpStatus;
    private final String code;
    private final String defaultMessage;

    ErrorCode(HttpStatus httpStatus, String code, String defaultMessage) {
        this.httpStatus = httpStatus;
        this.code = code;
        this.defaultMessage = defaultMessage;
    }
}
