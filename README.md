# PromoWise AI — AI-Driven Personalized Promotion and Inventory Alignment Planner

PromoWise AI is a full-stack modular monolithic Spring Boot + React enterprise application that aligns **customer segmentation**, **regional demand estimation**, **omnichannel inventory availability**, and **profit-aware promotion recommendations**.

## Architecture

```
promowise-ai/
├── backend/    # Java 21 + Spring Boot 3.4 + Spring Data JPA + Smile K-Means + MySQL 8 / H2
├── frontend/   # React 18 + Vite + Tailwind CSS + Recharts + Axios + Lucide React
└── README.md
```

### Core Modules
1. **Executive Dashboard (`/`)** — Live KPIs, 6-month sales trends, inventory health breakdown, AI business insights, top promotions, and priority stock alerts.
2. **AI Promotion Engine (`/promotions`)** — Evaluates Scenarios A–E (Shortage Avoidance, Overstock Clearance, Controlled Growth, Margin Protection, and Category Affinity) from live database records.
3. **What-If Profit Simulator (`/simulator`)** — Real-time Spring Boot recalculation of discounted price, predicted demand, achievable sales (capped at available stock), gross profit, margin, stockout risk, and 10% / 20% / 30% comparisons.
4. **Inventory Management (`/inventory`)** — Product catalog CRUD, store stock adjustments (negative stock strictly rejected), low/overstock/out-of-stock alerts, reorder suggestions, and audit history.
5. **Campaign Management (`/campaigns`)** — Full lifecycle (`DRAFT`, `PENDING_APPROVAL`, `APPROVED`, `ACTIVE`, `COMPLETED`, `REJECTED`), editing, approval, rejection with reason, and actual vs. predicted performance.
6. **Customer Intelligence (`/customers`)** — RFM metrics + Smile K-Means clustering (with RFM rule-based fallback) across 6 customer segments.

> **Synthetic Data Notice:** On first startup, `DataSeeder` automatically seeds realistic synthetic stores, products, customers, 6 months of retail transactions, multi-store inventory, and sample campaigns.

---

## Running the Application

### Prerequisites
- Java 21+ (`JAVA_HOME` configured)
- Apache Maven 3.9+
- Node.js 18+ and npm
- MySQL 8 (optional if running with the `h2` fallback profile)

### 1. Start the Backend (Spring Boot on port `8080`)

**Option A — MySQL 8 (default profile):**
Ensure MySQL 8 is running on `localhost:3306` and set credentials if different from `root`/`root`:
```powershell
cd d:\promwise\promowise-ai\backend
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
mvn spring-boot:run
```

**Option B — H2 File-Backed Database (zero-setup fallback):**
```powershell
cd d:\promwise\promowise-ai\backend
mvn spring-boot:run "-Dspring-boot.run.profiles=h2"
```

- Backend API base URL: `http://localhost:8080/api`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- H2 Console (when using `h2` profile): `http://localhost:8080/h2-console`

### 2. Start the Frontend (React + Vite on port `5173`)
```powershell
cd d:\promwise\promowise-ai\frontend
npm install
npm run dev
```

Open `http://localhost:5173` in your browser.

### 3. Run Automated Tests & Build Checks
```powershell
# Backend integration tests
cd d:\promwise\promowise-ai\backend
mvn test

# Frontend production build check
cd d:\promwise\promowise-ai\frontend
npm run build
```
