# Mutual Fund Tracker - MVP Architecture

## Overview

A **monolithic Spring Boot application** designed for rapid prototyping of a Mutual Fund and Index Fund tracking system. This architecture prioritizes **speed of implementation** over scalability, accepting documented technical debt for later refactoring.

---

## System Context

```
┌─────────────────┐     ┌──────────────────────────────────────┐     ┌─────────────────┐
│   User Browser  │────▶│      Spring Boot Monolith            │────▶│   MFapi.in      │
│   (React/HTML)  │     │  - REST API                          │     │   (NAV Data)    │
└─────────────────┘     │  - Business Logic                    │     └─────────────────┘
                        │  - In-Memory / H2 Database           │
                        │  - Scheduled NAV Fetcher             │     ┌─────────────────┐
                        └──────────────────────────────────────┘────▶│ Alpha Vantage   │
                                                                      (Global Funds)
```

---

## Technology Stack

| Layer           | Technology              | Rationale                              |
|-----------------|-------------------------|----------------------------------------|
| Backend         | Spring Boot 3.x         | Leverages existing Java expertise      |
| Build Tool      | Maven                   | Standard, well-understood              |
| Database        | H2 (dev) / PostgreSQL   | H2 for quick local testing             |
| Frontend        | React + Vite            | Lightweight, fast setup                |
| API Client      | Spring RestClient       | Simple, blocking, no reactive overhead |
| Scheduling      | Spring @Scheduled       | Built-in, no external queue needed     |
| API Docs        | OpenAPI / Swagger       | Auto-generated API documentation       |

---

## Project Structure

```
mutual-funds-tracker/
├── src/
│   ├── main/
│   │   ├── java/com/tracker/funds/
│   │   │   ├── MutualFundsTrackerApplication.java
│   │   │   ├── config/
│   │   │   │   ├── SecurityConfig.java
│   │   │   │   ├── RestClientConfig.java
│   │   │   │   └── SchedulerConfig.java
│   │   │   ├── controller/
│   │   │   │   ├── UserController.java
│   │   │   │   ├── PortfolioController.java
│   │   │   │   ├── TransactionController.java
│   │   │   │   ├── FundController.java
│   │   │   │   └── DashboardController.java
│   │   │   ├── model/
│   │   │   │   ├── User.java
│   │   │   │   ├── Portfolio.java
│   │   │   │   ├── Transaction.java
│   │   │   │   ├── Fund.java
│   │   │   │   └── NavCache.java
│   │   │   ├── dto/
│   │   │   │   ├── request/
│   │   │   │   │   ├── CreatePortfolioRequest.java
│   │   │   │   │   └── AddTransactionRequest.java
│   │   │   │   └── response/
│   │   │   │       ├── PortfolioResponse.java
│   │   │   │       ├── FundDataResponse.java
│   │   │   │       └── DashboardSummaryResponse.java
│   │   │   ├── repository/
│   │   │   │   ├── UserRepository.java
│   │   │   │   ├── PortfolioRepository.java
│   │   │   │   ├── TransactionRepository.java
│   │   │   │   ├── FundRepository.java
│   │   │   │   └── NavCacheRepository.java
│   │   │   ├── service/
│   │   │   │   ├── UserService.java
│   │   │   │   ├── PortfolioService.java
│   │   │   │   ├── TransactionService.java
│   │   │   │   ├── FundService.java
│   │   │   │   ├── NavFetchService.java
│   │   │   │   └── ReturnCalculationService.java
│   │   │   └── scheduler/
│   │   │       └── NavUpdateScheduler.java
│   │   └── resources/
│   │       ├── application.properties
│   │       ├── application-dev.yml
│   │       ├── application-prod.yml
│   │       └── data.sql (optional seed data)
│   └── test/
│       └── java/com/tracker/funds/
│           └── (test classes)
├── frontend/
│   ├── src/
│   │   ├── components/
│   │   ├── pages/
│   │   ├── services/
│   │   └── App.jsx
│   ├── package.json
│   └── vite.config.js
├── pom.xml
├── docker-compose.yml (optional, for PostgreSQL)
└── ARCHITECTURE.md
```

---

## Database Schema (MVP)

### ER Diagram

```
┌─────────────────────┐       ┌─────────────────────┐
│       USER          │       │        FUND         │
├─────────────────────┤       ├─────────────────────┤
│ id (PK)             │       │ id (PK)             │
│ email               │       │ amfi_code           │
│ name                │       │ name                │
│ created_at          │       │ fund_house          │
└─────────────────────┘       │ scheme_category     │
         │                    │ scheme_type         │
         │                    │ fund_type           │
         │                    │ nav                 │
         │                    │ last_updated        │
         │                    └─────────────────────┘
         │                              │
         │                    ┌─────────────────────┐
         │                    │    NAV_CACHE        │
         │                    ├─────────────────────┤
         │                    │ id (PK)             │
         ▼                    │ fund_id (FK)        │
┌─────────────────────┐       │ nav_value           │
│     PORTFOLIO       │       │ date                │
├─────────────────────┤       └─────────────────────┘
│ id (PK)             │
│ user_id (FK)        │              │
│ name                │              │
│ created_at          │              ▼
└─────────────────────┘       ┌─────────────────────┐
         │                    │    TRANSACTION      │
         │                    ├─────────────────────┤
         └───────────────────▶│ id (PK)             │
                              │ portfolio_id (FK)   │
                              │ fund_id (FK)        │
                              │ type (SIP/LUMPSUM/  │
                              │      REDEEM)        │
                              │ amount              │
                              │ nav_at_purchase     │
                              │ units               │
                              │ transaction_date    │
                              └─────────────────────┘
```

### SQL DDL

```sql
-- Users table
CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(255) UNIQUE NOT NULL,
    name VARCHAR(255) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Portfolios (a user can have multiple portfolios)
CREATE TABLE portfolios (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    name VARCHAR(255) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Funds (master data, cached from MFapi)
CREATE TABLE funds (
    id BIGSERIAL PRIMARY KEY,
    amfi_code VARCHAR(50) UNIQUE NOT NULL,
    name VARCHAR(500) NOT NULL,
    fund_house VARCHAR(255),
    scheme_category VARCHAR(255),
    scheme_type VARCHAR(100),
    fund_type VARCHAR(100),
    nav DECIMAL(18, 4),
    last_updated TIMESTAMP
);

-- Transactions (SIPs and lumpsum investments)
CREATE TABLE transactions (
    id BIGSERIAL PRIMARY KEY,
    portfolio_id BIGINT NOT NULL REFERENCES portfolios(id),
    fund_id BIGINT NOT NULL REFERENCES funds(id),
    transaction_type VARCHAR(20) NOT NULL, -- 'SIP', 'LUMPSUM', or 'REDEEM'
    amount DECIMAL(15, 2) NOT NULL,
    nav_at_purchase DECIMAL(18, 4) NOT NULL,
    units DECIMAL(18, 6) NOT NULL,
    transaction_date DATE NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- NAV cache (daily snapshots)
CREATE TABLE nav_cache (
    id BIGSERIAL PRIMARY KEY,
    fund_id BIGINT NOT NULL REFERENCES funds(id),
    nav_value DECIMAL(18, 4) NOT NULL,
    nav_date DATE NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(fund_id, nav_date)
);

-- Indexes for performance
CREATE INDEX idx_transactions_portfolio ON transactions(portfolio_id);
CREATE INDEX idx_transactions_fund ON transactions(fund_id);
CREATE INDEX idx_transactions_date ON transactions(transaction_date);
CREATE INDEX idx_nav_cache_fund_date ON nav_cache(fund_id, nav_date);

-- Fund search index (cached from MFapi /mf endpoint for fast search)
CREATE TABLE scheme_search_index (
    scheme_code VARCHAR(50) PRIMARY KEY,
    scheme_name VARCHAR(500) NOT NULL,
    last_updated TIMESTAMP
);
```

---

## API Endpoints (REST)

| Method | Endpoint                        | Description                     |
|--------|---------------------------------|---------------------------------|
| POST   | /api/users                      | Create a new user               |
| GET    | /api/users/{id}/portfolios      | List user's portfolios          |
| POST   | /api/portfolios                 | Create a portfolio              |
| GET    | /api/portfolios/{id}            | Get portfolio with holdings     |
| POST   | /api/portfolios/{id}/transactions | Add SIP/Lumpsum transaction |
| GET    | /api/funds/search?q=            | Search funds by name            |
| GET    | /api/funds/{amfiCode}/nav       | Get current NAV                 |
| GET    | /api/dashboard/{userId}         | Portfolio summary & returns     |
| POST   | /api/nav/refresh                | Manual NAV refresh trigger      |

---

## Data Ingestion Flow (Simplified)

```
┌─────────────────────────────────────────────────────────────────┐
│                    NavUpdateScheduler                           │
│                    (@Scheduled cron = "0 0 20 * * *")           │
│                         │                                       │
│                         ▼                                       │
│  ┌─────────────────────────────────────────────────────────┐   │
│  │  1. Fetch all fund codes from funds table               │   │
│  │  2. Batch call MFapi.in (100 funds per batch)           │   │
│  │  3. Update funds.nav and funds.last_updated             │   │
│  │  4. Insert into nav_cache for historical tracking       │   │
│  └─────────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────────┘
                              │
                              ▼
                    ┌──────────────────┐
                    │   MFapi.in API   │
                    │  GET /{code}.json │
                    └──────────────────┘
```

**Cron Expression:** `0 0 20 * * *` = Daily at 8:00 PM IST (after market close)

**Implementation Notes:**
- No message queues — direct synchronous HTTP calls
- Spring's `RestClient` for simplicity (blocking is fine for MVP)
- Batch size of 100 to avoid rate limiting
- Store failures in a simple error log table (optional for MVP)

---

## Frontend Integration

### Architecture
```
┌─────────────────┐      ┌─────────────────┐      ┌─────────────────┐
│   React App     │─────▶│  Axios/Fetch    │─────▶│  Spring Boot    │
│   (Vite)        │      │   API Client    │      │   REST API      │
└─────────────────┘      └─────────────────┘      └─────────────────┘
```

### Recommended Approach
1. **Vite + React** — fastest setup, hot reload
2. **Axios** — simple HTTP client with interceptors
3. **React Query** — caching, background refetch, minimal boilerplate
4. **Tailwind CSS** — utility-first, rapid UI prototyping

### API Client Example
```javascript
// frontend/src/api/client.js
import axios from 'axios';

const api = axios.create({
  baseURL: 'http://localhost:8080/api',
  headers: { 'Content-Type': 'application/json' }
});

export const portfolioApi = {
  getPortfolio: (id) => api.get(`/portfolios/${id}`),
  addTransaction: (id, data) => api.post(`/portfolios/${id}/transactions`, data),
  getDashboard: (userId) => api.get(`/dashboard/${userId}`)
};
```

---

## Key Component Interactions

### Adding a Transaction (SIP/Lumpsum)

```
User ○──▶ PortfolioController ○──▶ PortfolioService ○──▶ TransactionRepository
                                    │
                                    ▼
                              FundRepository (verify fund exists)
                                    │
                                    ▼
                              ReturnCalculationService (update P&L)
```

### NAV Update (Scheduled)

```
@Scheduled ○──▶ NavUpdateScheduler ○──▶ NavFetchService ○──▶ MFapi.in
                      │
                      ▼
              FundRepository (bulk update)
                      │
                      ▼
              NavCacheRepository (insert snapshot)
```

### Dashboard Calculation

```
DashboardController ○──▶ PortfolioService
                              │
                              ├──▶ TransactionRepository (all buys)
                              ├──▶ FundRepository (current NAVs)
                              └──▶ ReturnCalculationService (XIRR/Absolute)
                                        │
                                        ▼
                              DashboardSummaryResponse
```

---

## Return Calculation Logic

### Absolute Returns
```
Absolute Return % = ((Current Value - Total Invested) / Total Invested) * 100
Current Value = Sum(units * currentNAV)
Total Invested = Sum(amount)
```

### Annualized Returns (XIRR for SIPs)
```java
// Use Apache Commons Math or implement Newton-Raphson
// Cash flow: [-invested1, -invested2, ..., currentValue]
// Dates: [date1, date2, ..., today]
// Solve for rate where NPV = 0
```

### Point-to-Point (Lumpsum)
```
CAGR = ((Current Value / Initial Investment) ^ (365 / days)) - 1
```

---

## Technical Debt (MVP → Production)

| Area                | MVP Approach                    | Production Refactor              | Priority |
|---------------------|---------------------------------|----------------------------------|----------|
| **Database**        | H2 in-memory / single PostgreSQL| Shard by user, read replicas     | High     |
| **NAV Fetching**    | Single-threaded @Scheduled      | Distributed job (Quartz/K8s)     | High     |
| **API Rate Limits** | No retry/backoff                | Resilience4j circuit breaker     | Medium   |
| **Authentication**  | None / basic token              | OAuth2 / JWT with refresh        | High     |
| **Frontend State**  | React Query only                | Redux/Zustand for complex state  | Low      |
| **Error Handling**  | Simple @ControllerAdvice        | Centralized logging (ELK)        | Medium   |
| **Testing**         | Basic unit tests                | Full integration + E2E           | Medium   |
| **Deployment**      | Fat JAR                         | Containerized, K8s               | Medium   |
| **Data Validation** | Manual entry only               | CAMS/Karvy statement parsing     | High     |
| **Caching**         | Database nav_cache              | Redis for hot NAVs               | Medium   |
| **Observability**    | Spring Actuator (health/info)   | Prometheus + Grafana dashboards   | Low      |
| **Audit Trail**     | None                            | Event sourcing / audit logs      | Low      |

---

## Security Considerations (MVP Limitations)

**What we're deferring:**
- No user authentication/authorization in MVP (add Spring Security later)
- No input sanitization beyond Bean Validation
- No HTTPS enforcement (localhost only)
- No SQL injection concerns (using JPA)
- No rate limiting on API endpoints

**Minimum for any external testing:**
- Add basic API key authentication
- Enable CORS only for known origins
- Add `@Valid` on all request DTOs

---

## Deployment (MVP)

### Local Development
```bash
# Backend
./mvnw spring-boot:run

# Frontend
cd frontend && npm run dev
```

### Single-Container (Optional)
```yaml
# docker-compose.yml
services:
  app:
    build: .
    ports:
      - "8080:8080"
    environment:
      - SPRING_PROFILES_ACTIVE=prod
      - SPRING_DATASOURCE_URL=jdbc:postgresql://db:5432/mftracker
  db:
    image: postgres:15
    environment:
      - POSTGRES_DB=mftracker
      - POSTGRES_USER=tracker
      - POSTGRES_PASSWORD=secret
    volumes:
      - pgdata:/var/lib/postgresql/data
volumes:
  pgdata:
```

---

## Monitoring & Observability (Deferred)

| MVP State              | Production Target         |
|------------------------|---------------------------|
| System.out.println     | Structured logging (Logback) |
| Manual log checking    | Grafana/Prometheus        |
| No health endpoints    | Spring Actuator + probes  |
| No tracing             | OpenTelemetry / Jaeger    |

---

## Appendix: MFapi.in API Reference

### Fetch Single Fund
```
GET https://api.mfapi.in/mf/{schemeCode}
```

**Response:**
```json
{
  "status": "SUCCESS",
  "meta": {
    "fund_house": "HDFC Mutual Fund",
    "scheme_type": "Open Ended Schemes",
    "scheme_category": "Equity Scheme - Large Cap Fund",
    "scheme_code": "120503",
    "scheme_name": "HDFC Top 100 Fund - Direct Plan"
  },
  "data": [
    { "date": "14-06-2026", "nav": "856.42" },
    { "date": "13-06-2026", "nav": "854.10" }
  ]
}
```

### Fetch All Fund Codes
```
GET https://api.mfapi.in/mf
```
Returns array of `{ schemeCode, schemeName }` — cache this locally.

---

## Decision Log

| Decision                        | Rationale                          | Date       |
|---------------------------------|------------------------------------|------------|
| Monolith over microservices     | Speed of MVP, no DevOps overhead   | 2026-06-14 |
| H2 for development              | Zero setup, fast iteration         | 2026-06-14 |
| Blocking RestClient             | Simpler than WebClient for MVP     | 2026-06-14 |
| No authentication initially     | Validate core mechanics first      | 2026-06-14 |
| Daily NAV fetch at 8 PM IST     | After market close, consistent     | 2026-06-14 |
| Manual portfolio entry          | Avoid parsing complexity upfront   | 2026-06-14 |

---

## Revision History

| Version | Date       | Author | Changes |
|---------|------------|--------|---------|
| 1.0     | 2026-06-14 | MVP    | Initial architecture |