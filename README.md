# 🐔 PoultryHub — Smart Broiler Farm Management System

> **Version 3.0** | Full-stack poultry farm management platform with AI veterinary assistant, real-time FCR tracking, CSV/PDF reports, separate local & production profiles, and multi-role access control.

---

## 📋 Table of Contents

- [Overview](#overview)
- [Features](#features)
- [Tech Stack](#tech-stack)
- [Project Structure](#project-structure)
- [Getting Started](#getting-started)
  - [Prerequisites](#prerequisites)
  - [Database Setup](#database-setup)
  - [Backend Setup (Local vs Production)](#backend-setup-local-vs-production)
  - [Frontend Setup](#frontend-setup)
- [Default Accounts](#default-accounts)
- [Configuration & Deployment](#configuration--deployment)
- [API Overview](#api-overview)
- [Key Business Logic](#key-business-logic)
- [Version History](#version-history)

---

## Overview

**PoultryHub** is a full-stack web application designed for broiler poultry farm management. It supports a **CEO/Admin** who oversees multiple farms and **Farmers** who log daily operations. The platform provides live FCR (Feed Conversion Ratio) calculations, batch lifecycle tracking, expense & sales management, automated PDF report generation, CSV/PDF directory exports, and an integrated **AI veterinary & operations assistant** powered by Groq Cloud LLMs with a memory-safe RAG fallback.

---

## ✨ Features

### 👨‍💼 CEO / Admin
- Executive dashboard with farm, farmer, and live active/completed batch summaries
- Individual farm and batch PDF report downloads (both active performance and completed closing reports)
- One-click **CSV** and **PDF** directory exports for farmers, farms, active batches, and completed batches
- Multi-farm comparative rankings, FCR heatmap, and network KPIs
- AI Assistant with RAG on the poultry veterinary knowledge base and live MySQL context
- Manage farmer profiles and farm details

### 👨‍🌾 Farmer
- Register and manage farm profile
- Create and manage broiler batches (`BATCH-01`, `BATCH-02` … sequential codes)
- **Daily Records** — log mortality, feed bags/capacity consumed, and optional sample body weight per day
- **Auto-calculated FCR** — `FCR = Cumulative Feed (kg) / Live Biomass (kg)`
- **Standard FCR** — auto-populated Cobb 500 benchmarks by flock age
- Capacity-aware feed load management with real-time bag & kg stock tracking
- Sales records in **Indian Rupees (₹)**
- Expense recording and category breakdown (`FEED`, `MEDICINE`, `LABOR`, `TRANSPORT`, `UTILITIES`, `MISC`)
- Vaccine schedule logging
- Batch remarks / notes per day
- PDF batch performance & closing report (with `Rs.` / INR revenue summary)
- History of all past batches
- AI Veterinary Assistant (chat-based, grounded in live MySQL records)

### 🤖 AI Assistant
- Powered by **Groq Cloud** (`qwen/qwen3.8-27b` default; configurable for Gemini, OpenAI, OpenRouter, Ollama)
- Memory-safe RAG via remote Embedding API (OpenAI / Gemini) with automatic zero-memory lexical vector fallback (`ResilientEmbeddingModel`)
- Context-aware answers about flock health, FCR, feed, disease, and live farm metrics
- Automatic database-grounded fallback if the external LLM API is unavailable
- Separate persistent chat sessions for CEO and farmers

---

## 🛠 Tech Stack

### Backend
| Layer | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4.1.0 |
| Security | Spring Security + JWT (JJWT 0.12.6) |
| ORM | Hibernate 7 / Spring Data JPA |
| Database | MySQL 8.0 (Local MySQL / Clever Cloud MySQL) |
| AI / LLM | LangChain4j 0.36.2 + Groq Cloud API |
| Embeddings | Remote Embedding API with zero-memory lexical vector fallback |
| PDF Reports | OpenPDF 2.0.3 (server-side) |
| Build & Container | Maven (`mvnw` wrapper + Google Maven mirror) & Docker (Eclipse Temurin 21) |

### Frontend
| Layer | Technology |
|---|---|
| Language | JavaScript (ES2023 + JSX) |
| Framework | React 19 + Vite 8 |
| UI & Styling | Tailwind CSS 4 + Base UI / shadcn |
| State & Data Fetching | TanStack Query v5 |
| Routing | React Router v7 |
| Forms & Validation | React Hook Form + Zod v4 |
| Charts | Recharts v3 |
| PDF / CSV Export | jsPDF + jspdf-autotable |
| Icons & HTTP Client | Lucide React + Axios |

### Hosting & Deployment
| Tier | Platform |
|---|---|
| Frontend | Vercel (`frontend/vercel.json` SPA rewrite) |
| Backend | Render (Docker container, 512 MB RAM optimized) |
| Database | Clever Cloud MySQL |

---

## 📁 Project Structure

```text
PoultryHub/
├── backend/                              # Spring Boot 4.1 API (Java 21)
│   ├── src/main/java/com/poultry/poultrymanagement/
│   │   ├── config/                       # AI/RAG setup, DataInitializer
│   │   ├── controller/                   # REST & health controllers
│   │   ├── dto/                          # Request / Response DTOs
│   │   ├── entity/                       # JPA entities
│   │   ├── exception/                    # GlobalExceptionHandler & custom exceptions
│   │   ├── repository/                   # Spring Data JPA repositories
│   │   ├── security/                     # SecurityConfig, JwtAuthFilter, JwtService
│   │   └── service/                      # Business logic, AI/RAG, OpenPDF reports
│   ├── src/main/resources/
│   │   ├── application.properties        # Common settings + spring.profiles.default=prod
│   │   ├── application-local.properties  # Local MySQL profile
│   │   ├── application-prod.properties   # Render + Clever Cloud MySQL profile
│   │   ├── knowledge/                    # Veterinary Markdown knowledge base
│   │   └── db-migration-*.sql            # Incremental schema migrations
│   ├── Dockerfile                        # Multi-stage Java 21 Render image
│   ├── settings.xml                      # Google Maven Central mirror
│   └── pom.xml
│
├── frontend/                             # React 19 + JavaScript + Vite 8 app
│   ├── src/
│   │   ├── components/                   # Reusable UI, charts, layouts, modals
│   │   ├── context/                      # AuthContext (JWT session state)
│   │   ├── lib/
│   │   │   ├── api.js                    # Centralized Axios client (VITE_API_BASE_URL)
│   │   │   ├── api/                      # Domain API modules
│   │   │   ├── validation/               # Zod schemas
│   │   │   ├── reportExportUtils.js      # Client-side CSV & PDF export helpers
│   │   │   └── utils.js                  # Shared formatting & error utilities
│   │   ├── pages/
│   │   │   ├── ceo/                      # CEO dashboard, farms, batches, reports, AI
│   │   │   └── farmer/                   # Farmer dashboard, daily records, feed, sales, expenses, vaccines, AI
│   │   ├── routes/                       # ProtectedRoute (role-based routing)
│   │   ├── types/auth.js                 # Role constants
│   │   ├── App.jsx
│   │   └── main.jsx
│   ├── eslint.config.js
│   ├── jsconfig.json
│   ├── vercel.json                       # Vercel SPA rewrite rules
│   ├── vite.config.js                    # Vite + local /api dev proxy
│   └── package.json
│
└── README.md
```

---

## 🚀 Getting Started

### Prerequisites

| Tool | Version |
|---|---|
| Java | 21+ |
| Maven | 3.9+ (or use `./mvnw`) |
| Node.js | 18+ (20+ recommended) |
| npm | 9+ |
| MySQL | 8.0+ |

---

### Database Setup

1. Start MySQL and create the local database:

```sql
CREATE DATABASE IF NOT EXISTS poultry_management
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
```

2. Import the clean schema:

```bash
mysql -u root -p poultry_management < poultry_management_clean.sql
```

> The app uses `spring.jpa.hibernate.ddl-auto=none` — schema tables must exist before startup.

---

### Backend Setup (Local vs Production)

1. Copy `backend/.env.example` to `backend/.env.local` (gitignored) and configure your local MySQL credentials:

```env
LOCAL_DB_URL=jdbc:mysql://localhost:3306/poultry_management
LOCAL_DB_USERNAME=root
LOCAL_DB_PASSWORD=your_local_mysql_password
```

2. Run with the **`local`** Spring profile:

**PowerShell (Windows):**
```powershell
cd backend
$env:SPRING_PROFILES_ACTIVE='local'
./mvnw spring-boot:run -s settings.xml
```

**Linux / macOS / Bash:**
```bash
cd backend
SPRING_PROFILES_ACTIVE=local ./mvnw spring-boot:run -s settings.xml
```

Or build and run the JAR:

```bash
./mvnw package -DskipTests -s settings.xml
java -Dspring.profiles.active=local -jar target/poultry-management-0.0.1-SNAPSHOT.jar
```

Backend starts at: **http://localhost:8080**

---

### Frontend Setup

1. Copy `frontend/.env.example` to `frontend/.env.development` (gitignored):

```env
VITE_API_BASE_URL=http://localhost:8080
```

2. Install dependencies and start the Vite dev server:

```bash
cd frontend
npm install
npm run dev
```

Frontend starts at: **http://localhost:5173**

---

## 🔐 Default Accounts

> Seeded/updated automatically on backend startup by `DataInitializer`.

| Role | Email | Password |
|---|---|---|
| CEO / Admin | `ceo@poultry.local` | `password123` |

Farmer accounts can be created via the **Register** page, or seeded via SQL.

### Demo Farmer Accounts (seed data)

| Name | Email | Password | Batch |
|---|---|---|---|
| Rajan Kumar | `rajan@poultry.local` | `farmer123` | BATCH-01 (Completed, 42 days) |
| Priya Devi | `priya@poultry.local` | `farmer123` | BATCH-02 (Active, running) |

---

## ⚙️ Configuration & Deployment

### Environment Separation
- **Local (`local` profile):** Activated with `SPRING_PROFILES_ACTIVE=local`; reads `application-local.properties` + `backend/.env.local` (`LOCAL_DB_URL`, `LOCAL_DB_USERNAME`, `LOCAL_DB_PASSWORD`). Frontend reads `frontend/.env.development` (`VITE_API_BASE_URL=http://localhost:8080`).
- **Production (`prod` profile, default on Render):** `application.properties` sets `spring.profiles.default=prod`, loading `application-prod.properties` with Render environment variables:
  - Backend (Render): `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `AI_PROVIDER`, `AI_API_KEY`, `AI_MODEL`, `PORT`
  - Frontend (Vercel): `VITE_API_BASE_URL` pointing to the deployed Render backend URL

> Never commit `.env`, `.env.local`, `.env.development`, `.env.production`, or real credentials.

---

## 📡 API Overview

| Group | Base Path | Description |
|---|---|---|
| Health | `/actuator/health`, `/api/health` | Application & database health check |
| Auth | `/api/auth` | Login, Register |
| Users | `/api/users` | Current authenticated user profile |
| Farmers | `/api/farmers` | Farmer profile CRUD & stats |
| Farms | `/api/farms` | Farm CRUD |
| Batches | `/api/batches` | Batch lifecycle & PDF report download |
| Daily Records | `/api/batches/{batchId}/daily-records` | Per-day flock data |
| Feed Loads / Stock | `/api/batches/{batchId}/feed-loads`, `/feed-stock` | Feed deliveries & inventory |
| Sales | `/api/batches/{batchId}/sales` | Sale transactions |
| Expenses | `/api/batches/{batchId}/expenses` | Cost tracking & category breakdown |
| Vaccines | `/api/batches/{batchId}/vaccines` | Vaccination schedule |
| Remarks | `/api/batches/{batchId}/remarks` | Batch notes |
| Notifications | `/api/notifications` | Batch & stock alerts |
| AI Chat | `/api/ai` | AI veterinary assistant & conversation history |
| CEO Reports | `/api/ceo/reports` | Multi-farm comparative overview |

All endpoints (except `/api/auth/**`, `/actuator/health`, and `/api/health`) require `Authorization: Bearer <JWT>`.

---

## 📊 Key Business Logic

### FCR Calculation
```text
FCR = Cumulative Feed Consumed (kg)
      ─────────────────────────────
      Remaining Birds × Avg Weight (g) / 1000
```

### Standard FCR (Cobb 500 Benchmark)
Auto-populated by flock age in days — from 0.750 (Day 1) to 1.800 (Day 42+).

### Batch Code Generation
Sequential codes: `BATCH-01`, `BATCH-02`, `BATCH-03` …

### Currency
All web UI monetary values use **Indian Rupees (`₹`)**, and OpenPDF reports use **`Rs.`** formatting.

---

## 🗂 Version History

### v3.0 — December 2026 *(Current)*
- ✅ Migrated entire frontend from TypeScript to clean **JavaScript + JSX** (React 19, Vite 8, ESLint flat config, `jsconfig.json`)
- ✅ Separated **Local** (`application-local.properties` + `frontend/.env.development`) and **Production** (`application-prod.properties` + Render/Vercel env vars) configurations
- ✅ Added CEO Dashboard & Batches/Farms directory **CSV and PDF export** options plus individual batch PDF report downloads
- ✅ Enabled PDF **Performance Reports** for active in-progress batches alongside completed Closing Reports, with proper Blob error decoding
- ✅ Standardized remaining UI currency labels & icons to Indian Rupees (`₹` / `IndianRupee`)
- ✅ Added Expense entry form (`ExpensesPage.jsx`), fixed blank optional number validation (`DailyRecordsPage.jsx`), timezone-safe local date defaults (`SalesPage.jsx`, `VaccinesPage.jsx`), `400` malformed request handling (`GlobalExceptionHandler.java`), and AI placeholder key detection (`AiConfig.java`)
- ✅ Optimized Render 512 MB RAM deployment (remote/lexical resilient embeddings, HikariCP pool limits, Google Maven mirror in Docker, Vercel SPA rewrites, Render CORS & health endpoint)
- ✅ Cleaned dead prototype files, unused `next-app/` starter scaffold, duplicate exception handlers, and stray logs/artifacts

### v2.0 — November 2026
- Fixed registration/login auth bugs, FCR live biomass calculation, Cobb 500 benchmarks, INR (`₹`) currency formatting, sequential batch codes, AI RAG assistant, and PDF closing reports

### v1.0 — October 2026
- Initial commit — base CRUD for farms, batches, daily records, JWT auth, role-based routing (CEO / FARMER), and React + Tailwind UI

---

## 📄 License

This project is for academic and demonstration purposes.

---

## 👨‍💻 Author

**Kowshickkumar** — [GitHub](https://github.com/Kowshickkumar-26)
