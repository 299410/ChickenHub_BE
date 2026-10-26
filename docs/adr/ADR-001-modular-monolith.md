# ADR-001: Lựa chọn Kiến trúc Modular Monolith cho Giai đoạn MVP

## Trạng thái
**ACCEPTED** (Chấp thuận - Baseline Architecture)

## Ngày quyết định
2026-10-26

## Ngữ cảnh (Context)
Hệ thống ChickenHub là nền tảng B2B Supply Chain quản lý dòng chảy nguyên liệu và thành phẩm giữa 1 Bếp trung tâm (Central Kitchen) và hàng chục Cửa hàng nhượng quyền (Franchise Stores). Dòng chảy nghiệp vụ cốt lõi từ `Receiving → Store Inventory → Billing → Order Fulfillment` đòi hỏi tính toàn vẹn dữ liệu cực kỳ khắt khe (Strong Consistency).

Nhóm phát triển cần quyết định giữa hai kiến trúc:
1. **Microservices Architecture:** Tách ngay từ đầu thành các service riêng biệt (Ordering Service, Inventory Service, Production Service, Billing Service) giao tiếp qua HTTP/gRPC/Kafka.
2. **Modular Monolith (Business-Module-First):** Gom toàn bộ hệ thống vào một deployment unit duy nhất, nhưng chia tách ranh giới module nghiệp vụ nghiêm ngặt ở cấp độ source code (package-by-feature).

## Quyết định (Decision)
Chúng tôi quyết định áp dụng **Modular Monolith (Business-Module-First)** cho giai đoạn MVP:
- Toàn bộ backend chạy trong một Spring Boot application kết nối với 1 cơ sở dữ liệu PostgreSQL.
- Tổ chức mã nguồn theo các Business Module độc lập (`com.chickenhub.<module>`), mỗi module sở hữu dữ liệu và logic riêng.
- Cấm hoàn toàn việc gọi trực tiếp Repository của module khác.
- Giao dịch liên module được điều phối bởi Application Service Orchestration trong cùng một database ACID transaction.

## Hệ quả (Consequences)

### Tích cực:
- **Đảm bảo toàn vẹn dữ liệu:** Giao dịch nhận hàng (`completeReceiving`) có thể commit hoặc rollback toàn bộ kho cửa hàng và giao dịch tài chính một cách nguyên tử mà không cần Saga Pattern hay Distributed Transactions phức tạp.
- **Tiết kiệm chi phí vận hành:** Chỉ cần 1 VPS/container duy nhất, giảm thiểu độ trễ mạng giữa các service (network overhead).
- **Phát triển và debug nhanh:** Dễ dàng chạy và debug end-to-end trên môi trường local.
- **Sẵn sàng cho Microservices:** Vì ranh giới module đã được đóng gói kỹ lưỡng và không phụ thuộc repository chéo, việc trích xuất (extraction seam) thành Microservice độc lập sau này có thể thực hiện dễ dàng khi quy mô tải thực sự đòi hỏi.

### Tiêu cực / Hạn chế:
- Toàn bộ ứng dụng dùng chung tài nguyên CPU/RAM; một lỗi nghiêm trọng ở tầng hạ tầng có thể ảnh hưởng đến toàn bộ hệ thống.
- Cần có quy tắc kiểm soát code nghiêm ngặt để các lập trình viên không phá vỡ ranh giới module (được quy định trong `AGENTS_RULES.md`).
