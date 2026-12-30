# Poultry Hub — AI-Based Poultry Management System

A full-stack **microservices** platform for managing poultry farms, broiler batches, daily flock records, feed inventory, vaccinations, sales, expenses, executive multi-farm analytics, and an AI-powered veterinary & operations assistant grounded in live MySQL data.

---

## Architecture Overview

Poultry Hub runs as **3 independent Spring Boot microservices** with separate MySQL databases, plus a **React (Vite) frontend**:

| Service | Port | Database | Responsibility |
| :--- | :--- | :--- | :--- |
| **`auth-service`** | `8081` | `poultry_auth_db` | Registration, login, JWT issuance/validation, user & farmer profiles, internal auth APIs |
| **`operations-service`** | `8082` | `poultry_operations_db` | Farms, batches, daily records, feed loads/stock, vaccines, sales, expenses, remarks, notifications, CEO reports, PDF closing reports |
| **`ai-service`** | `8083` | `poultry_ai_db` | LangChain4j + Google Gemini AI assistant, veterinary RAG knowledge base, chat history |
| **`frontend`** | `5173` | — | React SPA with role-based dashboards (Farmer & CEO) and Vite API proxy |

Services communicate internally over HTTP (`RestClient` with HTTP/1.1 keep-alive) authenticated via `X-Internal-Key`, and user requests are authorized with shared HS256 JWTs.

---

## Tech Stack

- **Backend**: Java 21, Spring Boot 4.1.0, Spring Security (JWT), Spring Data JPA / Hibernate, HikariCP, OpenPDF, Maven Wrapper
- **AI**: LangChain4j `0.36.2` (OpenAI-compatible endpoint configured for **Google Gemini**)
- **Database**: MySQL 8+ (3 split schemas)
- **Frontend**: React 19 (JavaScript / JSX), Vite 8, Tailwind CSS 4, TanStack Query 5, Axios, React Router 7, Recharts, jsPDF, React Hook Form + Zod

---

## Key Features

- **Farmer Workspace**
  - Create and close broiler batches with automatic bird & feed validation
  - Daily mortality, feed consumption, body weight, and automatic FCR tracking
  - Feed load & bag-capacity inventory management
  - Vaccination schedules, sales, expenses, remarks, and batch closing PDF reports
  - Live alerts and notifications
  - Interactive charts (Growth Curve, FCR Trajectory, Mortality)
- **CEO / Executive Workspace**
  - Multi-farm overview, farmer directory, active & completed batch monitoring
  - Network KPIs, FCR heatmap, and CSV/PDF report exports
- **AI Assistant (Farmer & CEO)**
  - Grounded in live MySQL flock data and veterinary knowledge documents
  - Quick prompts for everyday shed operations and executive summaries
  - Mobile-responsive chat UI with one-tap **Copy** and **Retry** actions

---

## Project Structure

```text
PoultryHub/
├── auth-service/          # Port 8081 — Auth, users, farmers, JWT
├── operations-service/    # Port 8082 — Farms, batches, daily records, reports
├── ai-service/            # Port 8083 — Gemini AI assistant & veterinary RAG
├── frontend/              # Port 5173 — React + Vite + Tailwind web app
├── database/
│   ├── split_databases.sql      # Creates the 3 microservice MySQL databases
│   └── performance_indexes.sql  # Composite indexes for hot query paths
├── .env.example           # Template environment variables (never put real secrets here)
├── start-local.ps1        # One-command local launcher (Windows PowerShell)
└── PoultryHub_Architecture_and_Workflows.pdf
```

---

## Prerequisites

- **Java 21** (`java -version`)
- **Node.js 18+** & **npm** (`node -v`, `npm -v`)
- **MySQL 8+** running locally on `localhost:3306`
- **Google Gemini API key** (for live AI responses in `ai-service`)

---

## Local Setup

### 1. Database Setup

Start MySQL on `localhost:3306`, then create the 3 microservice databases using [`database/split_databases.sql`](database/split_databases.sql).

*(Optional performance indexes)* Apply [`database/performance_indexes.sql`](database/performance_indexes.sql) once against `poultry_operations_db` and `poultry_ai_db`.

### 2. Environment Configuration

Copy the relevant variables from [`.env.example`](.env.example) into each **gitignored** `.env.local` file (use UTF-8 without BOM). Never commit real secrets or API keys.

**`auth-service/.env.local`**
```properties
AUTH_DB_URL=jdbc:mysql://localhost:3306/poultry_auth_db
LOCAL_DB_USERNAME=root
LOCAL_DB_PASSWORD=your_mysql_password
JWT_SECRET=your_long_shared_jwt_secret
JWT_EXPIRATION_MS=86400000
INTERNAL_API_KEY=your_shared_internal_key
OPERATIONS_SERVICE_URL=http://localhost:8082
```

**`operations-service/.env.local`**
```properties
OPERATIONS_DB_URL=jdbc:mysql://localhost:3306/poultry_operations_db
LOCAL_DB_USERNAME=root
LOCAL_DB_PASSWORD=your_mysql_password
JWT_SECRET=your_long_shared_jwt_secret
JWT_EXPIRATION_MS=86400000
INTERNAL_API_KEY=your_shared_internal_key
AUTH_SERVICE_URL=http://localhost:8081
```

**`ai-service/.env.local`**
```properties
AI_DB_URL=jdbc:mysql://localhost:3306/poultry_ai_db
LOCAL_DB_USERNAME=root
LOCAL_DB_PASSWORD=your_mysql_password
JWT_SECRET=your_long_shared_jwt_secret
JWT_EXPIRATION_MS=86400000
INTERNAL_API_KEY=your_shared_internal_key
AUTH_SERVICE_URL=http://localhost:8081
OPERATIONS_SERVICE_URL=http://localhost:8082
AI_PROVIDER=gemini
AI_API_KEY=your_gemini_api_key
AI_MODEL=gemini-3.5-flash
AI_BASE_URL=https://generativelanguage.googleapis.com/v1beta/openai/
```

> **Important:** `JWT_SECRET`, `JWT_EXPIRATION_MS`, and `INTERNAL_API_KEY` must match across all 3 microservices.

The frontend uses [`frontend/.env.development`](frontend/.env.development) automatically during `npm run dev`:
```env
VITE_AUTH_API_URL=http://localhost:8081
VITE_OPERATIONS_API_URL=http://localhost:8082
VITE_AI_API_URL=http://localhost:8083
```

### 3. Install Frontend Dependencies

```powershell
cd frontend
npm install
```

---

## Execution Methods

### Method 1: One-Command Launch (Recommended on Windows)

From the repository root (`d:\PoultryHub`), run:

```powershell
.\start-local.ps1
```

This opens 4 titled PowerShell windows for `auth-service`, `operations-service`, `ai-service`, and `frontend`.

### Method 2: Start Services Manually (4 Terminals)

**Terminal 1 — Auth Service (`8081`)**
```powershell
cd auth-service
.\mvnw.cmd -o spring-boot:run
```

**Terminal 2 — Operations Service (`8082`)**
```powershell
cd operations-service
.\mvnw.cmd -o spring-boot:run
```

**Terminal 3 — AI Service (`8083`)**
```powershell
cd ai-service
.\mvnw.cmd -o spring-boot:run
```

**Terminal 4 — Frontend (`5173`)**
```powershell
cd frontend
npm run dev
```

*(If running Maven for the first time without cached dependencies, omit `-o` so Maven can download them.)*

### Access the Application

- **Web App**: `http://localhost:5173`
- **Auth Health**: `http://localhost:8081/api/health`
- **Operations Health**: `http://localhost:8082/api/health`
- **AI Health**: `http://localhost:8083/api/health`

---

## Build & Verification Commands

**Frontend (from `frontend/`)**
```powershell
npm run lint     # ESLint check
npm run build    # Production bundle (outputs to dist/)
npm run preview  # Preview built bundle locally
```

**Backend (from each service directory)**
```powershell
.\mvnw.cmd -o -DskipTests compile   # Compile sources
.\mvnw.cmd -o -DskipTests package   # Build executable JAR in target/
.\mvnw.cmd -o test                  # Run integration tests (requires local MySQL)
```

**Verify all 3 backend services are healthy (PowerShell)**
```powershell
Invoke-RestMethod http://localhost:8081/api/health
Invoke-RestMethod http://localhost:8082/api/health
Invoke-RestMethod http://localhost:8083/api/health
```

---

## Troubleshooting

- **Port already in use / `401 Unauthorized` on `/api/health`**: Check which process owns ports `8081`, `8082`, or `8083`:
  ```powershell
  Get-NetTCPConnection -LocalPort 8081,8082,8083 -State Listen | Select-Object LocalPort, OwningProcess
  ```
  Stop any conflicting process with `Stop-Process -Id <PID> -Force` and restart Poultry Hub.
- **Database health shows `DOWN`**: Ensure MySQL is running on `localhost:3306`, the 3 databases exist, and `LOCAL_DB_USERNAME` / `LOCAL_DB_PASSWORD` are set correctly in each service's `.env.local`.
- **Gemini AI returns `503 Server Unavailable`**: That indicates temporary capacity limits on the selected model (e.g. `gemini-3.5-flash`). You can switch `AI_MODEL=gemini-3.5-flash-lite` in `ai-service/.env.local` and restart `ai-service`.
- **UTF-8 BOM in `.env.local`**: If the first property key fails to load on Windows, save `.env.local` as UTF-8 **without BOM**.
<<<<<<< HEAD
=======



# Terminal 1
cd d:\PoultryHub\auth-service
.\mvnw.cmd -o spring-boot:run

# Terminal 2
cd d:\PoultryHub\operations-service
.\mvnw.cmd -o spring-boot:run

# Terminal 3
cd d:\PoultryHub\ai-service
.\mvnw.cmd -o spring-boot:run

# Terminal 4
cd d:\PoultryHub\frontend; 
npm run dev
>>>>>>> 9a1bfba (version 1.1)
