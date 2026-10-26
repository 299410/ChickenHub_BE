# Phase 01: Foundation Platform & Clean Skeleton
**Strategy:** Greenfield Clean Rewrite (Không phụ thuộc vào `com.swp.ckms`)  
**Status:** ✅ Complete  
**Branch:** `feature/modular-monolith-refactor`  

---

## 1. Objective (Mục tiêu của Phase 1)
Thiết lập bộ khung nền tảng sạch 100% cho `com.chickenhub`, loại bỏ hoàn toàn mã cũ khỏi luồng thực thi:
1. Tạo entry point duy nhất: `com.chickenhub.ChickenHubApplication.java`.
2. Thiết lập tầng **Global Configuration** (`com.chickenhub.config`):
   - `OpenApiConfig`: Swagger UI 3.0 với Bearer JWT Authentication Scheme.
   - `JacksonConfig`: Format chuẩn cho ngày giờ Java 8+ (`LocalDate`, `Instant`, `LocalDateTime`).
   - `JpaConfig`: Kích hoạt Auditing (`@EnableJpaAuditing`) và quản lý Transaction.
   - `WebConfig`: CORS policy an toàn cho Frontend.
3. Thiết lập tầng **Security & Authentication Core** (`com.chickenhub.security`):
   - `SecurityConfig`: Stateless REST API, tắt CSRF, cấu hình Route RBAC.
   - `JwtTokenProvider`: Ký và verify JWT token (HS512), trích xuất Claims (`userId`, `email`, `roleCodes`, `storeId`).
   - `JwtAuthenticationFilter`: Chặn bắt header `Authorization: Bearer <token>`, nạp vào `SecurityContextHolder`.
   - `CurrentUser`: Static helper hoặc resolver để lấy trực tiếp `AuthenticatedUser` trong Controller/Service.
4. Thiết lập tầng **Shared Enterprise Foundation** (`com.chickenhub.shared`):
   - `shared.dto.ApiResponse<T>`: Envelope phản hồi chuẩn nhất quán `{success, code, message, data, timestamp}`.
   - `shared.exception.ErrorCode`: Enum định nghĩa đầy đủ các mã lỗi nghiệp vụ chuẩn HTTP status.
   - `shared.exception.BaseException`: Lớp Exception gốc.
   - `shared.exception.GlobalExceptionHandler`: Bộ đón bắt lỗi tập trung (Validation errors, Optimistic locking conflict, Access denied, Business exceptions).
   - `shared.auditing.BaseAuditableEntity`: MappedSuperclass chứa `createdAt`, `updatedAt`, `createdBy`, `updatedBy` và `@Version version` (chống ghi đè đồng thời).
   - `shared.pagination.PageResponse<T>`: DTO phân trang chuẩn.
   - `shared.util.MoneyUtils`: Tiện ích làm tròn và tính toán tiền tệ `NUMERIC(18,2)` tránh sai số float.
5. **Cách ly Code cũ:** Vô hiệu hóa hoặc đóng băng `com.swp.ckms` để `mvn clean compile` chỉ build mã nguồn sạch của `com.chickenhub`.

---

## 2. Implementation Checklist & Verification

- [x] Tạo thư mục `BE/src/main/java/com/chickenhub/` và các package con.
- [x] Viết `ChickenHubApplication.java` với `@SpringBootApplication`.
- [x] Viết trọn bộ các class trong `shared/` (`ApiResponse`, `ErrorCode`, `BaseException`, `GlobalExceptionHandler`, `BaseAuditableEntity`, `MoneyUtils`).
- [x] Viết trọn bộ các class trong `config/` (`JpaConfig`, `OpenApiConfig`, `JacksonConfig`, `WebConfig`).
- [x] Viết trọn bộ các class trong `security/` (`SecurityConfig`, `JwtTokenProvider`, `JwtAuthenticationFilter`, `CurrentUser`).
- [x] Cấu hình cách ly code cũ (di chuyển `com/swp` sang `src/legacy/` giữ nguyên tham khảo).
- [x] Chạy `mvn clean compile` từ thư mục `BE/` xác nhận build thành công 100%.
- [x] Chạy `mvn test` với 6 unit tests đều pass (0 failure, 0 error, 0 skipped).
- [ ] Commit Git: `feat(platform): implement clean architecture foundation and modular skeleton`.
