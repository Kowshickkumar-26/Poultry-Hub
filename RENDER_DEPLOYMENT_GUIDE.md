# Poultry Hub — Render Deployment Guide

This guide covers deploying all **3 independent Spring Boot microservices** (`auth-service`, `operations-service`, `ai-service`) to **Render** as separate Docker Web Services connected to your existing **Clever Cloud MySQL** database, with the React frontend deployed separately on **Vercel**.

---

## 1. Service Overview & Deployment Matrix

| Service | Render Name | Root Directory | Dockerfile Path | Docker Context | Fallback Port | Health Check Path |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Auth** | `poultry-auth-service` | `auth-service` | `auth-service/Dockerfile` | `auth-service` | `8081` | `/api/health` |
| **Operations** | `poultry-operations-service` | `operations-service` | `operations-service/Dockerfile` | `operations-service` | `8082` | `/api/health` |
| **AI** | `poultry-ai-service` | `ai-service` | `ai-service/Dockerfile` | `ai-service` | `8083` | `/api/health` |

> **Note on Render Docker settings:** When **Root Directory** is set to `auth-service` (etc.), Render automatically treats that directory as the Docker build context and looks for `Dockerfile` inside it. You can enter `Dockerfile` as the Dockerfile Path (relative to Root Directory).
>
> **Branch:** `main` | **Runtime:** `Docker` | **Build Context:** service root directory

Each service already implements both `/api/health` and `/actuator/health` (public, unauthenticated), which verify live MySQL connectivity via `connection.isValid(3)` and return:
- `200 OK` (`"status": "UP"`) when the database is reachable
- `503 Service Unavailable` (`"status": "DEGRADED"`) when the database is unreachable

---

## 2. Exact Container Configuration

Each service has its own multi-stage Java 21 Dockerfile and `.dockerignore`:

- [`auth-service/Dockerfile`](auth-service/Dockerfile) → builds `target/auth-service-1.0.0.jar`
- [`operations-service/Dockerfile`](operations-service/Dockerfile) → builds `target/operations-service-1.0.0.jar`
- [`ai-service/Dockerfile`](ai-service/Dockerfile) → builds `target/ai-service-1.0.0.jar`

All three Dockerfiles:
- Use `maven:3.9-eclipse-temurin-21-jammy` with `settings.xml` (Google Maven Central mirror: `https://maven-central.storage-download.googleapis.com/maven2/`) to avoid Maven Central HTTP 429 rate-limiting on Render
- Pre-fetch dependencies (`dependency:resolve`) before copying `src/` for layer caching, and retry only transient network/HTTP errors (429/502/503/504/connection timeouts) with exponential backoff (10s, 20s)
- Build with `mvn -s settings.xml -B -DskipTests package` (no Maven Wrapper download required)
- Use `eclipse-temurin:21-jre-jammy` for a minimal runtime image
- Run as a dedicated non-root user (`spring:spring`)
- Configure container-aware JVM memory and interface binding (`ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=55.0 -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Dserver.address=0.0.0.0"`) for Render's 512 MB free-tier instances
- Bind dynamically to Render's `PORT` environment variable (`server.port=${PORT:8081|8082|8083}`)

---

## 3. Environment Variables Checklist (Verified from Code)

**Never commit real secrets or `.env.local` files to GitHub.** Enter these directly in each service's **Render Dashboard → Environment** tab.

### Clever Cloud MySQL Values (Reference)

- **Host:** `b31hdjsacfyrvjg9oaxx-mysql.services.clever-cloud.com`
- **Port:** `3306`
- **Database:** `b31hdjsacfyrvjg9oaxx`
- **JDBC URL:** `jdbc:mysql://b31hdjsacfyrvjg9oaxx-mysql.services.clever-cloud.com:3306/b31hdjsacfyrvjg9oaxx`
- **Username:** `uq72ovk7pvjebqyg`
- **Password:** *(copy from your Clever Cloud dashboard)*

> **Important (Clever Cloud Free Tier Connection Limit):** Clever Cloud free MySQL plans typically cap concurrent connections at **5**. By default, each service sets `DB_POOL_SIZE=5` (up to 15 total across 3 services!). Set **`DB_POOL_SIZE=1`** and **`DB_MIN_IDLE=1`** on all 3 services in Render so you stay well under the connection limit.

---

### A. `poultry-auth-service` (`auth-service`)

| Variable | Required | Value / Notes |
| :--- | :--- | :--- |
| `AUTH_DB_URL` | Yes | `jdbc:mysql://b31hdjsacfyrvjg9oaxx-mysql.services.clever-cloud.com:3306/b31hdjsacfyrvjg9oaxx` |
| `DB_USERNAME` | Yes | `uq72ovk7pvjebqyg` |
| `DB_PASSWORD` | Yes | Your Clever Cloud MySQL password |
| `DB_POOL_SIZE` | Recommended | `1` (or `2` on paid DB plans) |
| `DB_MIN_IDLE` | Recommended | `1` |
| `JWT_SECRET` | Yes | Strong random string (min 32+ chars; **must match all 3 services**) |
| `JWT_EXPIRATION_MS` | Optional | `86400000` (24 hours; default is `86400000`) |
| `INTERNAL_API_KEY` | Yes | Strong random string (**must match all 3 services**) |
| `OPERATIONS_SERVICE_URL` | Yes | Live URL of `poultry-operations-service` (e.g. `https://poultry-operations-service.onrender.com`, no trailing slash) |
| `FRONTEND_URL` | Yes (for CORS) | Your Vercel URL (e.g. `https://your-app.vercel.app`; supports comma-separated origins) |

---

### B. `poultry-operations-service` (`operations-service`)

| Variable | Required | Value / Notes |
| :--- | :--- | :--- |
| `OPERATIONS_DB_URL` | Yes | `jdbc:mysql://b31hdjsacfyrvjg9oaxx-mysql.services.clever-cloud.com:3306/b31hdjsacfyrvjg9oaxx` |
| `DB_USERNAME` | Yes | `uq72ovk7pvjebqyg` |
| `DB_PASSWORD` | Yes | Your Clever Cloud MySQL password |
| `DB_POOL_SIZE` | Recommended | `1` (or `2` on paid DB plans) |
| `DB_MIN_IDLE` | Recommended | `1` |
| `JWT_SECRET` | Yes | **Exact same** value as `auth-service` |
| `JWT_EXPIRATION_MS` | Optional | `86400000` |
| `INTERNAL_API_KEY` | Yes | **Exact same** value as `auth-service` |
| `AUTH_SERVICE_URL` | Yes | Live URL of `poultry-auth-service` (e.g. `https://poultry-auth-service.onrender.com`, no trailing slash) |
| `FRONTEND_URL` | Yes (for CORS) | Your Vercel URL (comma-separated if multiple) |

---

### C. `poultry-ai-service` (`ai-service`)

| Variable | Required | Value / Notes |
| :--- | :--- | :--- |
| `AI_DB_URL` | Yes | `jdbc:mysql://b31hdjsacfyrvjg9oaxx-mysql.services.clever-cloud.com:3306/b31hdjsacfyrvjg9oaxx` |
| `DB_USERNAME` | Yes | `uq72ovk7pvjebqyg` |
| `DB_PASSWORD` | Yes | Your Clever Cloud MySQL password |
| `DB_POOL_SIZE` | Recommended | `1` (or `2` on paid DB plans) |
| `DB_MIN_IDLE` | Recommended | `1` |
| `JWT_SECRET` | Yes | **Exact same** value as `auth-service` |
| `JWT_EXPIRATION_MS` | Optional | `86400000` |
| `INTERNAL_API_KEY` | Yes | **Exact same** value as `auth-service` |
| `AUTH_SERVICE_URL` | Yes | Live URL of `poultry-auth-service` |
| `OPERATIONS_SERVICE_URL` | Yes | Live URL of `poultry-operations-service` |
| `FRONTEND_URL` | Yes (for CORS) | Your Vercel URL (comma-separated if multiple) |
| `AI_PROVIDER` | Yes | `gemini` (also supports `groq`, `openai`, `openrouter`) |
| `AI_API_KEY` | Yes | Your live Gemini (or chosen provider) API key |
| `AI_MODEL` | Optional | `gemini-3.5-flash` (or `gemini-3.5-flash-lite` if hitting 503 capacity limits) |
| `AI_BASE_URL` | Optional | `https://generativelanguage.googleapis.com/v1beta/openai/` |
| `AI_TEMPERATURE` | Optional | `0.2` |
| `AI_TIMEOUT_SECONDS` | Optional | `25` |
| `EMBEDDING_API_KEY` | Optional | Leave empty to use the built-in zero-memory lexical fallback (recommended on 512 MB RAM) |

---

## 4. Inter-Service Communication Architecture

All inter-service HTTP calls use Spring `RestClient` + `JdkClientHttpRequestFactory` (HTTP/1.1, **10s connect timeout**, **20–25s read timeout**) and authenticate via the `X-Internal-Key` header checked with constant-time `MessageDigest.isEqual(...)`:

- **`auth-service` → `operations-service`** (`OPERATIONS_SERVICE_URL`)
  - `/api/internal/farms/**`, `/api/internal/batches/**`
- **`operations-service` → `auth-service`** (`AUTH_SERVICE_URL`)
  - `/api/internal/farmers/**`
- **`ai-service` → `auth-service`** (`AUTH_SERVICE_URL`)
  - `/api/internal/users/{id}`, `/api/internal/farmers/by-user/{userId}`
- **`ai-service` → `operations-service`** (`OPERATIONS_SERVICE_URL`)
  - `/api/internal/ai/batches/**`

User-facing requests are authorized statelessly with shared HS256 JWTs signed by `auth-service` using `JWT_SECRET` and verified locally by `operations-service` and `ai-service`.

---

## 5. Step-by-Step Deployment Order

> Push the new `Dockerfile` and `.dockerignore` files to `main` on GitHub before creating the Render services.

1. **Verify Database Schema in Clever Cloud**
   - Because all services use `spring.jpa.hibernate.ddl-auto=none`, all required tables must already exist in `b31hdjsacfyrvjg9oaxx` before starting the services.
   - If you haven't imported your schema/data yet, run your SQL dump against `b31hdjsacfyrvjg9oaxx`.

2. **Create `poultry-auth-service` on Render**
   - New → **Web Service** → connect `Kowshickkumar-26/Poultry-Hub`
   - **Name:** `poultry-auth-service`
   - **Branch:** `main`
   - **Root Directory:** `auth-service`
   - **Runtime:** `Docker`
   - **Dockerfile Path:** `Dockerfile`
   - **Health Check Path:** `/api/health`
   - Add all environment variables from Section 3A (use a temporary placeholder for `OPERATIONS_SERVICE_URL` until step 3 is created).
   - Deploy and copy the assigned URL (e.g. `https://poultry-auth-service.onrender.com`).

3. **Create `poultry-operations-service` on Render**
   - Same repo, **Name:** `poultry-operations-service`, **Root Directory:** `operations-service`, **Runtime:** `Docker`, **Dockerfile Path:** `Dockerfile`, **Health Check Path:** `/api/health`.
   - Add all environment variables from Section 3B, setting `AUTH_SERVICE_URL` to your live `poultry-auth-service` URL.
   - Deploy and copy the assigned URL (e.g. `https://poultry-operations-service.onrender.com`).

4. **Cross-Wire `auth-service`**
   - Go back to `poultry-auth-service` → **Environment**.
   - Update `OPERATIONS_SERVICE_URL` to your live `poultry-operations-service` URL.
   - Save (Render triggers a redeploy).

5. **Create `poultry-ai-service` on Render**
   - Same repo, **Name:** `poultry-ai-service`, **Root Directory:** `ai-service`, **Runtime:** `Docker`, **Dockerfile Path:** `Dockerfile`, **Health Check Path:** `/api/health`.
   - Add all environment variables from Section 3C, setting both `AUTH_SERVICE_URL` and `OPERATIONS_SERVICE_URL`.
   - Deploy.

6. **Verify Health Endpoints**
   - `https://poultry-auth-service.onrender.com/api/health`
   - `https://poultry-operations-service.onrender.com/api/health`
   - `https://poultry-ai-service.onrender.com/api/health`
   - Each should return HTTP `200` with `"status": "UP"` and `"database": {"status": "UP"}`.

7. **Configure Frontend (Vercel) & CORS**
   - In Vercel, set your frontend env vars (`VITE_AUTH_API_URL`, `VITE_OPERATIONS_API_URL`, `VITE_AI_API_URL`) to the three live Render URLs.
   - Once Vercel gives you the live frontend URL, set `FRONTEND_URL` on **all three** Render services to that exact URL (e.g. `https://poultry-hub.vercel.app`, no trailing slash).

---

## 6. Troubleshooting Guide

- **`Too many connections` / HikariCP pool exhaustion**
  - Clever Cloud free MySQL typically allows only 5 concurrent connections. Set `DB_POOL_SIZE=1` and `DB_MIN_IDLE=1` on all 3 services.
- **Health check returns `503 DEGRADED` (`database: DOWN`)**
  - Double-check `AUTH_DB_URL` / `OPERATIONS_DB_URL` / `AI_DB_URL` (no leading `value` text before the hostname!), `DB_USERNAME`, and `DB_PASSWORD` (no trailing spaces).
- **`401 Unauthorized` on inter-service calls or user requests**
  - Confirm `JWT_SECRET` and `INTERNAL_API_KEY` are **character-for-character identical** across all 3 Render services.
- **CORS errors in the browser from Vercel**
  - Set `FRONTEND_URL` on all 3 services to your exact Vercel origin (including `https://`, no trailing slash). If using Vercel preview URLs too, supply comma-separated origins.
- **Free-tier cold starts / timeouts between services**
  - Render free web services spin down after 15 minutes of inactivity and can take 30–60s to wake up. Inter-service clients have a 10s connect / 20–25s read timeout, so the very first cross-service call after idle may fail until both services are awake.
- **AI service returns `503` from Gemini**
  - Temporary model capacity issue. Switch `AI_MODEL=gemini-3.5-flash-lite` in Render environment variables.
- **Out-of-Memory (`OOMKilled` / exit code 137)**
  - Keep `EMBEDDING_API_KEY` unset (uses zero-memory lexical fallback) and keep `JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=70.0 -Dserver.address=0.0.0.0"` (or lower `-XX:MaxRAMPercentage` to `60.0` if needed).
