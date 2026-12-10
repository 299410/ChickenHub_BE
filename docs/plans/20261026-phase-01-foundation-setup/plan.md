# MASTER PLAN: CHICKENHUB B2B ENTERPRISE - CLEAN SLATE REWRITE
**Architecture:** Modular Monolith (Spring Boot 3.5.5, Java 21, PostgreSQL)  
**Strategy:** Greenfield Clean Rewrite (Con Đường 2 - Xây mới 100% chuẩn Enterprise, FE xây mới đồng bộ)  
**Baseline Date:** 26/10/2026  
**Status:** 🟡 In Progress  

---

## 1. Executive Summary & Strategy Commitment
- **Legacy Backup:** Nhánh `legacy/swp-backup-v1` đã được tạo để lưu trữ toàn bộ code cũ `com.swp.ckms`.
- **Target Clean Package:** Toàn bộ mã nguồn mới nằm trọn vẹn trong `com.chickenhub.*`.
- **Frontend Sync:** Backend xuất chuẩn OpenAPI Spec (`swagger.json`) theo từng chặng, Frontend xây dựng mới dựa trên API contract chuẩn.

---

## 2. Master Roadmap (8 Phases)

| Phase | Module / Trọng tâm | Trách nhiệm cốt lõi | Status | Progress |
|---|---|---|---|---|
| **Phase 1** | **Foundation Platform** | `config`, `security` (JWT, RBAC), `shared` (ApiResponse, GlobalException, Auditing, MoneyUtils), `ChickenHubApplication` | ✅ Complete | 100% |
| **Phase 2** | **Master Data & Identity** | `identity` (Users, Roles, Auth), `organization` (Kitchen, Store, Warehouse), `catalog` (Products, UoM, Materials), `recipe` (Recipe Versioning) | ✅ Complete | 100% |
| **Phase 3** | **Ordering & Commercial** | `ordering`: 9 trạng thái State Machine, Khóa `UNDER_REVIEW`, Chốt `unit_price_snapshot` lúc `APPROVED`, Tính Confirmed Demand | ✅ Complete | 100% |
| **Phase 4** | **Production Planning** | `production`: 1 Plan = 1 Product + 1 Recipe Snapshot, Phong tỏa NVL (`MaterialReservation` FEFO), Trừ kho vật lý khi `startProduction()`, Sinh `FinishedGoodsBatch` khi `completeProduction()` | ✅ Complete | 100% |
| **Phase 5** | **Multi-tier Inventory Ledger** | `inventory`: 3 kho độc lập (`material` ✅, `finishedgoods` core ✅, `store` ⬜), FEFO & MRSL Engine, FEFO Override, Store Adjustments | 🟡 In Progress | 50% |
| **Phase 6** | **Logistics & Receiving** | `shipment`: Gom chuyến, dispatch xe; `receiving`: Nghiệm thu $Received = Accepted + Rejected$; `discrepancy`: Lập biên bản hỏng/thiếu; `fulfillment_settlement`: Chốt bù thiếu | ⬜ Pending | 0% |
| **Phase 7** | **Billing & Finance** | `billing`: Sinh `BillableTransaction` từ sự kiện Nhận hàng ($Accepted \times Price$), Hóa đơn `invoices`, Chiết khấu/đền bù `billing_adjustments`; `payment`: VNPay, Bank transfer | ⬜ Pending | 0% |
| **Phase 8** | **E2E & FE Handoff** | Test kịch bản E2E toàn trình "Gà rán B2B" từ Cửa hàng đặt $\rightarrow$ Bếp sản xuất $\rightarrow$ Giao hàng $\rightarrow$ Nghiệm thu $\rightarrow$ Thanh toán VNPay; Xuất `swagger.json` cho FE | ⬜ Pending | 0% |

---

## 3. Quick Commands
- Bắt đầu triển khai Phase 3: `/code phase-03`
- Kiểm tra tiến độ tổng thể: `/next`
- Lưu bộ não/ngữ cảnh: `/save-brain`
