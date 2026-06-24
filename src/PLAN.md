# Mutual Fund Tracker - Implementation Plan

> **Goal:** Build a working MVP you can use personally, then scale to multi-user.
> **Approach:** Phased implementation with clear checkpoints. Each phase builds on the previous.
> **Skill Level:** Designed for someone learning Java/Spring Boot — concepts introduced gradually.

---

## Phase Overview

| Phase | Focus                          | Estimated Time | Outcome                              |
|-------|--------------------------------|----------------|--------------------------------------|
| 0     | Environment Setup              | 1-2 hours      | Working Spring Boot project          |
| 1     | Core Domain Models             | 2-3 hours      | Database schema, entities ready      |
| 2     | Fund Master Data & NAV Fetch   | 3-4 hours      | Can fetch & store NAVs from MFapi.in |
| 3     | Portfolio CRUD                 | 4-5 hours      | Create portfolio, add transactions   |
| 4     | Return Calculations            | 3-4 hours      | Calculate returns on holdings        |
| 5     | Simple Frontend                | 4-6 hours      | Basic UI to view portfolio           |
| 6     | Personal Use Deployment        | 2-3 hours      | Running locally or on a VPS          |
| 7     | Multi-User Scaling (Future)    | 4-6 hours      | Auth, user isolation                 |

---

## Phase 0: Environment Setup ⚙️

**Objective:** Get a bare-bones Spring Boot project running with database connectivity.

### Checklist

- [ ] **Install Prerequisites**
    - [ ] JDK 17 or 21 installed (`java -version`)
    - [ ] Maven installed (`mvn -version`)
    - [ ] IDE: IntelliJ IDEA (recommended) or Eclipse VSCode with Java extensions
    - [ ] Postman or curl for API testing

- [ ] **Create Spring Boot Project**
    - [ ] Go to https://start.spring.io
    - [ ] Generate with:
        - **Project:** Maven
        - **Language:** Java
        - **Spring Boot:** Latest stable
        - **Group:** `com.tracker`
        - **Artifact:** `funds`
        - **Package name:** `com.tracker.funds`
        - **Packaging:** Jar
        - **Dependencies:** Spring Web, Spring Data JPA, H2 Database, Validation, Lombok (optional), Spring Actuator
    - [ ] Download and extract to `/home/mohan/IdeaProjects/MutualFunds_Tracker`

- [ ] **Verify Project Structure**
  ```
  src/
  ├── main/
  │   ├── java/com/tracker/funds/
  │   │   └── MutualFundsTrackerApplication.java
  │   └── resources/
  │       ├── application.properties
  │       └── data.sql (optional)
  └── test/
  ```

- [ ] **Configure Database (H2 for now)**
    - [ ] Edit `src/main/resources/application.properties`:
      ```properties
      # H2 Console (for viewing DB in browser)
      spring.h2.console.enabled=true
      spring.h2.console.path=/h2-console
  
      # Database
      spring.datasource.url=jdbc:h2:mem:mftracker
      spring.datasource.driverClassName=org.h2.Driver
      spring.datasource.username=sa
      spring.datasource.password=
  
      # JPA
      spring.jpa.database-platform=org.hibernate.dialect.H2Dialect
      spring.jpa.hibernate.ddl-auto=update
      spring.jpa.show-sql=true
      ```

- [ ] **Add First Endpoint (Hello World)**
    - [ ] Create `src/main/java/com/tracker/funds/controller/HealthController.java`:
      ```java
      @RestController
      public class HealthController {
          @GetMapping("/api/health")
          public String health() {
              return "OK";
          }
      }
      ```

- [ ] **Add Actuator Endpoint**
    - [ ] Dependency: `spring-boot-starter-actuator` (already added above)
    - [ ] Verify: `GET http://localhost:8080/actuator/health` → `{"status":"UP"}`

- [ ] **Run and Test**
    - [ ] Run: `./mvnw spring-boot:run` or via IDE
    - [ ] Open browser: http://localhost:8080/api/health → Should show "OK"
    - [ ] Open H2 Console: http://localhost:8080/h2-console
        - JDBC URL: `jdbc:h2:mem:mftracker`
        - Username: `sa`
        - Password: (blank)

### Learning Checkpoint ✅
By the end of this phase, you should understand:
- [ ] How Spring Boot projects are structured
- [ ] How to run a Spring Boot app
- [ ] What `@RestController` and `@GetMapping` do
- [ ] How H2 in-memory database works

### Troubleshooting
| Problem                          | Solution                                      |
|----------------------------------|-----------------------------------------------|
| Port 8080 already in use         | Change port: `server.port=8081` in properties |
| H2 console not showing           | Ensure `spring.h2.console.enabled=true`       |
| Dependencies not downloading     | Run `mvn clean install -U`                    |

---

## Phase 1: Core Domain Models 📦

**Objective:** Define the database schema through JPA entities.

### Checklist

- [ ] **Create Entity: User**
    - [ ] File: `src/main/java/com/tracker/funds/model/User.java`
    - [ ] Fields: `id`, `email`, `name`, `createdAt`
    - [ ] Annotations: `@Entity`, `@Id`, `@GeneratedValue`, `@Column`
    - [ ] Template:
      ```java
      @Entity
      @Table(name = "users")
      public class User {
          @Id
          @GeneratedValue(strategy = GenerationType.IDENTITY)
          private Long id;
  
          @Column(unique = true, nullable = false)
          private String email;
  
          @Column(nullable = false)
          private String name;
  
          @Column(name = "created_at")
          private LocalDateTime createdAt = LocalDateTime.now();
  
          // Getters and Setters
      }
      ```

- [ ] **Create Entity: Portfolio**
    - [ ] File: `src/main/java/com/tracker/funds/model/Portfolio.java`
    - [ ] Fields: `id`, `user`, `name`, `createdAt`
    - [ ] Relationship: `@ManyToOne` to User

- [ ] **Create Entity: Fund**
    - [ ] File: `src/main/java/com/tracker/funds/model/Fund.java`
    - [ ] Fields: `id`, `amfiCode`, `name`, `fundHouse`, `schemeCategory`, `schemeType`, `fundType`, `nav`, `lastUpdated`

- [ ] **Create Entity: Transaction**
    - [ ] File: `src/main/java/com/tracker/funds/model/Transaction.java`
    - [ ] Fields: `id`, `portfolio`, `fund`, `transactionType`, `amount`, `navAtPurchase`, `units`, `transactionDate`
    - [ ] Enum for type: `enum TransactionType { SIP, LUMPSUM, REDEEM }`

- [ ] **Create Entity: NavCache** (optional for MVP)
    - [ ] File: `src/main/java/com/tracker/funds/model/NavCache.java`
    - [ ] Fields: `id`, `fund`, `navValue`, `navDate`, `createdAt`

- [ ] **Create Repositories (Interfaces)**
    - [ ] `UserRepository extends JpaRepository<User, Long>`
    - [ ] `PortfolioRepository extends JpaRepository<Portfolio, Long>`
    - [ ] `FundRepository extends JpaRepository<Fund, Long>`
    - [ ] `TransactionRepository extends JpaRepository<Transaction, Long>`

- [ ] **Verify Schema Creation**
    - [ ] Restart the app
    - [ ] Check H2 Console — tables should auto-create
    - [ ] Run: `SELECT * FROM INFORMATION_SCHEMA.TABLES;`

### Learning Checkpoint ✅
By the end of this phase, you should understand:
- [ ] What JPA entities are
- [ ] How `@Entity` maps to database tables
- [ ] What `@Id` and `@GeneratedValue` do
- [ ] How `@ManyToOne` relationships work
- [ ] What a Repository interface does

### Reference
See `ARCHITECTURE.md` for the full ER diagram.

---

## Phase 2: Fund Master Data & NAV Fetch 📈

**Objective:** Fetch NAV data from MFapi.in and store it in the database.

### Checklist

- [ ] **Add RestClient Dependency**
    - [ ] In `pom.xml`, verify `spring-boot-starter-web` is present (includes RestClient)

- [ ] **Create Service: NavFetchService**
    - [ ] File: `src/main/java/com/tracker/funds/service/NavFetchService.java`
    - [ ] Method to fetch single fund:
      ```java
      @Service
      public class NavFetchService {
  
          private final RestClient restClient;
  
          public NavFetchService(RestClient.Builder builder) {
              this.restClient = builder.baseUrl("https://api.mfapi.in").build();
          }
  
          public FundData fetchFund(String amfiCode) {
              return restClient.get()
                  .uri("/mf/" + amfiCode)
                  .retrieve()
                  .body(FundData.class);
          }
  
          // Inner class for response structure
          public record FundData(
              String status,
              Meta meta,
              List<NavEntry> data
          ) {}
  
          public record Meta(
              String fund_house,
              String scheme_category,
              String scheme_code,
              String scheme_name
          ) {}
  
          public record NavEntry(
              String date,
              String nav
          ) {}
      }
      ```

- [ ] **Create Controller: FundController**
    - [ ] File: `src/main/java/com/tracker/funds/controller/FundController.java`
    - [ ] Endpoint to search funds by name:
      ```java
      @GetMapping("/api/funds/search")
      public List<Fund> searchFunds(@RequestParam String q) {
          return fundRepository.findByNameContainingIgnoreCase(q);
      }
      ```

- [ ] **Implement Save Fund Logic**
    - [ ] When a user adds a fund to their portfolio, fetch from MFapi.in if not in DB
    - [ ] Method in `FundService`: `getOrFetchFund(String amfiCode)`

- [ ] **Test NAV Fetch Manually**
    - [ ] Use Postman: `GET http://localhost:8080/api/funds/120503/nav`
    - [ ] Should return: `{ "code": "120503", "nav": 856.42, "date": "2026-06-14" }`

- [ ] **Add Unit Test (Optional)**
    - [ ] File: `src/test/java/com/tracker/funds/service/NavFetchServiceTest.java`

- [ ] **Cache Fund Search Index**
    - [ ] Fetch `GET https://api.mfapi.in/mf` (returns all scheme codes + names)
    - [ ] Store in `scheme_search_index` table for fast `/api/funds/search` queries
    

### Learning Checkpoint ✅
By the end of this phase, you should understand:
- [ ] How `RestClient` works for HTTP calls
- [ ] What JSON deserialization looks like in Spring
- [ ] How to handle external API responses
- [ ] The concept of "master data" (funds rarely change)

### API Reference
- Single Fund: `https://api.mfapi.in/mf/{schemeCode}`
- All Fund Codes: `https://api.mfapi.in/mf` (cache this locally)

---

## Phase 3: Portfolio CRUD Operations 📝

**Objective:** Allow users to create portfolios and add SIP/lumpsum transactions.

### Checklist

- [ ] **Create DTO Classes (Data Transfer Objects)**
    - [ ] `src/main/java/com/tracker/funds/dto/request/CreatePortfolioRequest.java`
      ```java
      public record CreatePortfolioRequest(String name) {}
      ```
    - [ ] `src/main/java/com/tracker/funds/dto/request/AddTransactionRequest.java`
      ```java
      public record AddTransactionRequest(
          Long fundId,
          String transactionType,  // "SIP" or "LUMPSUM"
          BigDecimal amount,
          LocalDate transactionDate
      ) {}
      ```

- [ ] **Create Service: PortfolioService**
    - [ ] File: `src/main/java/com/tracker/funds/service/PortfolioService.java`
    - [ ] Methods:
        - `createPortfolio(Long userId, String name)`
        - `getPortfolio(Long portfolioId)`
        - `addTransaction(Long portfolioId, AddTransactionRequest request)`
        - `getAllTransactions(Long portfolioId)`

- [ ] **Create Controller: PortfolioController**
    - [ ] File: `src/main/java/com/tracker/funds/controller/PortfolioController.java`
    - [ ] Endpoints:
      ```java
      @PostMapping("/api/portfolios")
      public Portfolio create(@RequestBody CreatePortfolioRequest request)
  
      @GetMapping("/api/portfolios/{id}")
      public Portfolio get(@PathVariable Long id)
  
      @PostMapping("/api/portfolios/{id}/transactions")
      public Transaction addTransaction(
          @PathVariable Long id,
          @RequestBody AddTransactionRequest request
      )
  
      @GetMapping("/api/portfolios/{id}/transactions")
      public List<Transaction> listTransactions(@PathVariable Long id)
      ```

- [ ] **Calculate Units on Transaction**
    - [ ] When adding transaction: fetch NAV at transaction date from NavCache (or live API if not cached)
    - [ ] Calculate: `units = amount / navAtPurchase`
    - [ ] For REDEEM: `redeemedAmount = units * navAtRedemption`, and deduct units from holding

- [ ] **Test with Postman**
    - [ ] Create a user: `POST /api/users` with `{ "email": "you@example.com", "name": "Your Name" }`
    - [ ] Create portfolio: `POST /api/portfolios` with `{ "userId": 1, "name": "My SIPs" }`
    - [ ] Add transaction: `POST /api/portfolios/1/transactions`

### Learning Checkpoint ✅
By the end of this phase, you should understand:
- [ ] What DTOs are and why we use them
- [ ] How `@RequestBody` binds JSON to Java objects
- [ ] The Service layer pattern
- [ ] How to calculate units from amount and NAV

---

## Phase 4: Return Calculations 🧮

**Objective:** Calculate returns on holdings — absolute and annualized.

### Checklist

- [ ] **Create Service: ReturnCalculationService**
    - [ ] File: `src/main/java/com/tracker/funds/service/ReturnCalculationService.java`
    - [ ] Methods:
      ```java
      public BigDecimal calculateAbsoluteReturn(BigDecimal invested, BigDecimal currentValue)
  
      public BigDecimal calculateCAGR(BigDecimal initialValue, BigDecimal currentValue, int days)
  
      public BigDecimal calculateXIRR(List<CashFlow> cashFlows)
      ```

- [ ] **Implement Absolute Return**
    - [ ] Formula: `((currentValue - invested) / invested) * 100`
    - [ ] Add to portfolio response

- [ ] **Implement CAGR (for lumpsum)**
    - [ ] Formula: `Math.pow(currentValue / initialValue, 365.0 / days) - 1`

- [ ] **Implement XIRR (for SIPs)**
    - [ ] Add dependency: `org.apache.commons:commons-math3` in `pom.xml`
    - [ ] Use Newton-Raphson method via `NewtonSolver` or `LaguerreSolver`
    - [ ] Cash flows: negative amounts for investments, positive for current value + redemptions

- [ ] **Create Dashboard Endpoint**
    - [ ] File: `src/main/java/com/tracker/funds/controller/DashboardController.java`
    - [ ] Response structure:
      ```java
      public record DashboardSummary(
          BigDecimal totalInvested,
          BigDecimal currentValue,
          BigDecimal absoluteReturn,
          BigDecimal xirr,
          List<HoldingSummary> holdings
      ) {}
  
      public record HoldingSummary(
          String fundName,
          BigDecimal units,
          BigDecimal avgNav,
          BigDecimal currentNav,
          BigDecimal currentValue,
          BigDecimal returnPercent
      ) {}
      ```

- [ ] **Aggregate Holdings by Fund**
    - [ ] Group transactions by fund
    - [ ] Calculate average NAV per fund
    - [ ] Compare with current NAV

- [ ] **Test Calculations**
    - [ ] Create sample data with known values
    - [ ] Verify calculations match Excel/online calculators

### Learning Checkpoint ✅
By the end of this phase, you should understand:
- [ ] How to work with `BigDecimal` for financial calculations
- [ ] The difference between absolute return and CAGR
- [ ] Why XIRR is needed for SIPs (multiple cash flows)
- [ ] How to aggregate data from multiple transactions

### Resources
- [Understanding XIRR](https://en.wikipedia.org/wiki/Extended_internal_rate_of_return)
- [ ] Consider using a library like `org.apache.commons:commons-math3` for XIRR — already added in Phase 4

---

## Phase 5: Simple Frontend 🎨

**Objective:** Build a basic UI to view your portfolio without using Postman.

### Checklist

- [ ] **Set Up React + Vite**
    - [ ] Run: `npm create vite@latest frontend -- --template react`
    - [ ] Install dependencies:
      ```bash
      cd frontend
      npm install axios @tanstack/react-query
      ```

- [ ] **Create Basic Components**
    - [ ] `src/components/PortfolioCard.jsx` — Display portfolio summary
    - [ ] `src/components/HoldingRow.jsx` — Display each fund holding
    - [ ] `src/components/AddTransactionForm.jsx` — Form to add SIP/lumpsum

- [ ] **Set Up API Integration**
    - [ ] `src/api/client.js`:
      ```javascript
      import axios from 'axios';
  
      const api = axios.create({
        baseURL: 'http://localhost:8080/api'
      });
  
      export const portfolioApi = {
        getDashboard: (userId) => api.get(`/dashboard/${userId}`),
        getPortfolio: (id) => api.get(`/portfolios/${id}`)
      };
      ```

- [ ] **Create Main Page**
    - [ ] `src/App.jsx`:
      ```jsx
      function App() {
        const { data, isLoading } = useQuery({
          queryKey: ['dashboard', 1],
          queryFn: () => portfolioApi.getDashboard(1)
        });
  
        if (isLoading) return <div>Loading...</div>;
  
        return (
          <div>
            <h1>My Portfolio</h1>
            <PortfolioCard data={data} />
          </div>
        );
      }
      ```

- [ ] **Add Basic Styling**
    - [ ] Option 1: Plain CSS in `App.css`
    - [ ] Option 2: Install Tailwind CSS (`npm install -D tailwindcss`)

- [ ] **Run Frontend**
    - [ ] `npm run dev`
    - [ ] Open: http://localhost:5173

### Learning Checkpoint ✅
By the end of this phase, you should understand:
- [ ] How React components work
- [ ] What React Query does (caching, auto-refetch)
- [ ] How to call a REST API from JavaScript
- [ ] Basic state management in React

### Alternative (No JavaScript Framework)
If React feels too steep, use:
- **HTMX** — HTML-first, no build step
- **Alpine.js** — Lightweight, jQuery-like syntax
- Pure HTML + fetch API with vanilla JS

---

## Phase 6: Personal Use Deployment 🚀

**Objective:** Run the app persistently (not just `mvn spring-boot:run` in a terminal).

### Checklist

- [ ] **Switch to PostgreSQL (Optional but Recommended)**
    - [ ] Install PostgreSQL: `sudo apt install postgresql`
    - [ ] Create database: `createdb mftracker`
    - [ ] Update `application.properties`:
      ```properties
      spring.datasource.url=jdbc:postgresql://localhost:5432/mftracker
      spring.datasource.username=mohan
      spring.datasource.password=yourpassword
      spring.jpa.hibernate.ddl-auto=update
      ```
    - [ ] Add dependency: `postgresql` in `pom.xml`
    - [ ] **Data migration note:** H2 data is in-memory and will NOT persist. Switch to PostgreSQL before adding real transactions.

- [ ] **Build Fat JAR**
    - [ ] Run: `./mvnw clean package -DskipTests`
    - [ ] JAR location: `target/funds-0.0.1-SNAPSHOT.jar`

- [ ] **Run as Background Service**
    - [ ] Option 1: Simple nohup
      ```bash
      nohup java -jar target/funds-0.0.1-SNAPSHOT.jar &
      ```
    - [ ] Option 2: Create systemd service (Linux)
    - [ ] Option 3: Docker (see below)

- [ ] **Optional: Dockerize**
    - [ ] Create `Dockerfile`:
      ```dockerfile
      FROM eclipse-temurin:21-jre-alpine
      COPY target/funds-*.jar app.jar
      ENTRYPOINT ["java", "-jar", "/app.jar"]
      ```
    - [ ] Build: `docker build -t mf-tracker .`
    - [ ] Run: `docker run -p 8080:8080 mf-tracker`

- [ ] **Set Up Auto-Start (Optional)**
    - [ ] Add to crontab: `@reboot java -jar /path/to/app.jar`

### Learning Checkpoint ✅
By the end of this phase, you should understand:
- [ ] The difference between H2 and PostgreSQL
- [ ] How to build a JAR with Maven
- [ ] How to run a Java app in the background
- [ ] Basic Docker concepts

---

## Phase 7: Multi-User Scaling (Future) 🔐

**Objective:** Add authentication and prepare for multiple users.

### Prerequisites
Only tackle this after the MVP is working for your personal use.

### Checklist

- [ ] **Add Spring Security**
    - [ ] Dependency: `spring-boot-starter-security`
    - [ ] Basic auth first, then JWT later

- [ ] **Add User Authentication**
    - [ ] Add `password` field to User entity
    - [ ] Create `/api/auth/login` and `/api/auth/register` endpoints
    - [ ] Store passwords hashed (BCrypt)

- [ ] **Add Authorization**
    - [ ] Users can only see their own portfolios
    - [ ] Add `@PreAuthorize` annotations

- [ ] **Add JWT (Optional)**
    - [ ] Use `jjwt` library for token-based auth
    - [ ] Frontend stores token in localStorage

### Learning Checkpoint ✅
By the end of this phase, you should understand:
- [ ] How Spring Security works
- [ ] Authentication vs Authorization
- [ ] What JWT tokens are
- [ ] How to hash passwords

---

## Progress Tracker

Copy this table to track your progress:

| Phase | Status      | Date Started | Date Completed | Notes                          |
|-------|-------------|--------------|----------------|--------------------------------|
| 0     | ☐ Not Started |              |                |                                |
| 1     | ☐ Not Started |              |                |                                |
| 2     | ☐ Not Started |              |                |                                |
| 3     | ☐ Not Started |              |                |                                |
| 4     | ☐ Not Started |              |                |                                |
| 5     | ☐ Not Started |              |                |                                |
| 6     | ☐ Not Started |              |                |                                |
| 7     | ☐ Not Started |              |                | Future enhancement             |

---

## Common Pitfalls & Solutions

| Problem                                  | Likely Cause                          | Solution                                         |
|------------------------------------------|---------------------------------------|--------------------------------------------------|
| `Application context not loaded`         | Missing dependency or typo in config  | Check `pom.xml`, run `mvn dependency:tree`       |
| `Could not find repository method`       | Method name doesn't match convention  | Use `@Query` annotation or follow naming rules   |
| `JSON deserialization error`             | API response structure changed        | Print raw response, update record class          |
| `LazyInitializationException`            | Accessing relationship outside session | Use `@Transactional` or `JOIN FETCH`             |
| `Port already in use`                    | Another app on 8080                   | Change port in `application.properties`          |

---

## Glossary (For Learning)

| Term            | Meaning                                                    |
|-----------------|------------------------------------------------------------|
| **JPA**         | Java Persistence API — maps Java objects to database tables|
| **Entity**      | A Java class annotated with `@Entity` representing a table |
| **Repository**  | Interface for database operations (CRUD)                   |
| **DTO**         | Data Transfer Object — carries data between layers         |
| **Controller**  | Handles HTTP requests and returns responses                |
| **Service**     | Business logic layer between controller and repository     |
| **RestClient**  | Spring's HTTP client for calling external APIs             |
| **XIRR**        | Extended Internal Rate of Return — for SIP calculations    |
| **CAGR**        | Compound Annual Growth Rate — for lumpsum returns          |

---

## Next Steps After MVP

Once the MVP is working:

1. **Add statement import** — Parse CAMS/Karvy PDFs
2. **Add alerts** — Notify when NAV drops below threshold
3. **Add goal tracking** — Target amounts with timelines
4. **Add tax calculation** — LTCG/STCG based on holding period
5. **Add index fund support** — Fetch from different APIs (NSE/BSE)

---

**Remember:** The goal is a *working prototype*, not production perfection. Ship each phase, use it personally, then iterate.

Good luck! 🚀