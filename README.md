# ChickenHub Backend

**B2B Supply Chain Management System** — Quản lý chuỗi cung ứng giữa Bếp trung tâm (Central Kitchen) và các Cửa hàng nhượng quyền (Franchise Stores).

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.5.x |
| Database | PostgreSQL |
| Security | Spring Security + JWT |
| API Docs | springdoc-openapi (Swagger UI) |
| Build | Maven |
| Deploy | Docker |

## Architecture

**Modular Monolith — Business-Module-First**

```text
com.chickenhub/
├── config/          — Global config (JPA, OpenAPI, Web)
├── security/        — JWT, Authentication, RBAC
├── shared/          — Base exception, common DTOs, auditing
│
├── identity/        — User, Role, Auth
├── organization/    — Kitchen, Store, Warehouse
├── catalog/         — Product, Material, Category
├── recipe/          — Recipe, BOM
├── ordering/        — Store Order lifecycle
├── production/      — Production Plan, Material Requirement
├── inventory/       — material/ | finishedgoods/ | store/
├── shipment/        — Shipment, Dispatch
├── receiving/       — Receiving, Discrepancy, Settlement
├── billing/         — Invoice, BillableTransaction
├── payment/         — Payment processing
├── policy/          — Business policy config
└── integration/     — ahamove/ | goong/ | vnpay/ | notification/
```

> Mỗi module chứa: `controller/`, `service/`, `domain/`, `repository/`, `dto/`, `mapper/`, `exception/`

## Prerequisites

- Java 21+
- Maven 3.9+
- PostgreSQL 15+

## Quick Start

```bash
# 1. Clone & setup environment
cp .env.example .env
# Edit .env with your database credentials and API keys

# 2. Build
mvn clean package -DskipTests

# 3. Run
mvn spring-boot:run

# 4. Access
# API:     http://localhost:8080
# Swagger: http://localhost:8080/swagger-ui.html
```

## Docker

```bash
# Build & run
docker compose up --build

# Or production mode
docker compose -f docker-compose.yml up -d
```

## System Roles

| Role | Responsibility |
|---|---|
| `ADMIN` | System config, user management, RBAC |
| `MANAGER` | Approve large orders, policy config, FEFO exceptions |
| `COORDINATOR` | Order coordination, demand aggregation, shipment planning |
| `KITCHEN_STAFF` | Kitchen inventory, production execution, shipment packing |
| `STORE_STAFF` | Store ordering, receiving, discrepancy reporting |

## Project Structure

```text
BE/
├── docs/
│   ├── architecture/    — System design docs
│   ├── api/             — API backlog & conventions
│   ├── reports/         — Audit reports
│   └── legacy/          — Archived reference docs
├── src/main/java/       — Application source
├── src/main/resources/  — Config & templates
└── src/test/java/       — Tests (by module)
```

## Documentation

- [PROJECT_CONTEXT.md](PROJECT_CONTEXT.md) — Domain context, architecture overview
- [AGENTS_RULES.md](AGENTS_RULES.md) — Architecture rules & coding standards
- `ChickenHub Documentation/` — BA specification documents (docx)
