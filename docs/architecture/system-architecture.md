# Kiến trúc Hệ thống ChickenHub (System Architecture)

> **Document ID:** CH-ARCH-MVP-2026.10  
> **Phiên bản:** 2.0 (BA Standard Restructure Alignment)  
> **Trạng thái:** Approved Baseline Architecture  
> **Nguồn gốc:** Đối chiếu trực tiếp từ `ChickenHub Documentation/CHICKENHUB SYSTEM SPECIFICATION.docx`

---

## 1. Tổng quan Kiến trúc: Modular Monolith

Hệ thống ChickenHub lựa chọn mô hình **Modular Monolith (Business-Module-First)** cho giai đoạn MVP.

### 1.1 Lý do lựa chọn (Architectural Rationale)
- **Quy mô hiện tại:** 1 Bếp trung tâm (Central Kitchen), hàng chục Cửa hàng nhượng quyền (Franchise Stores), 5 nhóm vai trò người dùng chính.
- **Tính toàn vẹn dữ liệu (Data Integrity):** Luồng giao dịch cốt lõi `Receiving → Store Inventory → Billing` đòi hỏi tính nhất quán tuyệt đối (**Strong Consistency**). Nếu áp dụng Microservices quá sớm, hệ thống sẽ phải xử lý Distributed Transactions, Saga Pattern, Eventual Consistency, làm tăng độ phức tạp và rủi ro vận hành không đáng có.
- **Tối ưu chi phí & Triển khai:** Một ứng dụng duy nhất kết nối một database PostgreSQL tập trung, dễ backup, dễ kiểm soát transaction.

```mermaid
graph TD
    Client["Client (Web App / Mobile)"] --> REST["REST API Layer (/api/v1)"]
    
    subgraph Modular_Monolith ["ChickenHub Backend (Modular Monolith)"]
        direction TB
        subgraph Platform ["Platform & Shared"]
            Config["Global Config"]
            Security["Security & RBAC (JWT)"]
            Shared["Shared (BaseException, DTO, Auditing)"]
        end
        
        subgraph Modules ["Business Modules (Module-First)"]
            IAM["Identity & Access"]
            ORG["Organization"]
            CAT["Catalog & Recipe"]
            ORD["Ordering & Demand"]
            PRD["Production Planning"]
            INV["Inventory (Material, FG, Store)"]
            SHP["Shipment & Logistics"]
            REC["Receiving & Discrepancy"]
            BIL["Billing & Financials"]
            PAY["Payment Settlement"]
            POL["Business Policies"]
        end
        
        subgraph Integration_Adapters ["Integration Layer"]
            AhamoveAdapter["Ahamove Delivery Adapter"]
            GoongAdapter["Goong Geocoding Adapter"]
            VnPayAdapter["VNPay Payment Adapter"]
            MailAdapter["Email Notification Worker"]
        end
    end
    
    Modules --> DB[(PostgreSQL Database)]
    Integration_Adapters --> ExternalServices["External Providers (Ahamove, Goong, VNPay, SMTP)"]
```

### 1.2 Ranh giới sẵn sàng cho Microservices (Extraction Seams)
Tất cả các module được cô lập chặt chẽ theo ranh giới nghiệp vụ (Domain Boundaries), không gọi chéo Repository của nhau. Khi quy mô tăng lên, từng module có thể tách thành Microservice độc lập mà không cần viết lại nghiệp vụ:
- `ordering-service`
- `production-service`
- `inventory-service`
- `shipment-service`
- `billing-service`

---

## 2. Phân tầng Nội bộ Module (Clean / Layer Responsibilities)

Bên trong mỗi business module áp dụng mô hình phân tầng chặt chẽ:

```text
<module>/
├── controller/         # API Layer: Nhận HTTP Request, validate cú pháp, phân quyền RBAC, gọi Service
├── service/            # Application Orchestration: Quản lý Transaction (@Transactional), load entity,
│                       # gọi domain logic, lưu database, phát sinh event
├── domain/             # Domain Core: Entity, Aggregate Root, Business Invariant, Enum, Domain Event
│                       # (Nơi ra quyết định nghiệp vụ, KHÔNG có logic HTTP hay Database cụ thể)
├── repository/         # Infrastructure / Persistence: Spring Data JPA interfaces
├── dto/                # Contracts: Request / Response records (Ngăn lộ Entity ra ngoài API)
├── mapper/             # Mapper: Chuyển đổi giữa Entity và DTO
└── exception/          # Domain Exceptions: Lỗi nghiệp vụ chuyên biệt của module
```

---

## 3. Hệ thống Vai trò & Kiểm soát Truy cập (RBAC & Object Scope)

Hệ thống có 5 vai trò chuẩn:

| Role | Phạm vi trách nhiệm | Ràng buộc phạm vi dữ liệu (Object Scope) |
|---|---|---|
| `ADMIN` | Quản trị toàn hệ thống, cấu hình tham số, người dùng và phân quyền RBAC | Toàn quyền (Global) |
| `MANAGER` | Giám sát vận hành, duyệt đơn hàng lớn, cấu hình policy, xử lý ngoại lệ FEFO, điều chỉnh tài chính | Toàn quyền vận hành (Global) |
| `COORDINATOR` | Điều phối đơn hàng, gom nhu cầu (Demand Aggregation), lập kế hoạch sản xuất & vận chuyển | Toàn quyền điều phối (Global) |
| `KITCHEN_STAFF` | Quản lý kho Bếp (Material & FG), thực thi sản xuất, chuẩn bị và đóng gói shipment | Giới hạn tại Central Kitchen / Kitchen Warehouse |
| `STORE_STAFF` | Tạo đơn đặt hàng, kiểm nhận hàng (Receiving), báo cáo bất thường (Discrepancy) | **Ràng buộc cứng**: Chỉ được thao tác dữ liệu thuộc Store của mình (`user.store_id == resource.store_id`) |

---

## 4. Mô hình Giao tiếp Bất đồng bộ (Async Events & Integration)

Các tác vụ tốn thời gian hoặc cần tính chịu lỗi cao được xử lý bất đồng bộ:
- **Email Notification:** Sử dụng Background Worker / Event Listener gửi qua SMTP.
- **Webhook Integration:** Webhook từ Ahamove (trạng thái chuyến đi) hoặc VNPay (kết quả thanh toán) được thiết kế theo cơ chế **Idempotent Webhook Consumer** (kiểm tra trùng lặp theo `provider_transaction_id`).
- **Transactional Outbox (Sẵn sàng):** Lưu sự kiện vào bảng outbox trong cùng database transaction để đảm bảo dữ liệu không bị thất lạc khi publish ra Message Broker trong tương lai.
