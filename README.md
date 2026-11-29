# Flash-Sale Ticketing System

A production-style, event-driven microservices backend for high-concurrency ticket sales — built with **Java 21**, **Spring Boot 4.2**, **PostgreSQL**, **Redis**, and **Apache Kafka**.

---

## Architecture Overview

```
Client
  │
  ▼
API Gateway (:8080)  ──► Redis (rate limiting / routing)
  ├──► Auth Service (:8081)         ──► auth_db (PostgreSQL) + Redis + Kafka
  └──► Ticketing Service (:8082)    ──► ticketing_db (PostgreSQL) + Redis + Kafka
                                              │
                                    Kafka (user-events, ...)
                                              ▼
                                    Notification Service (:8083) ──► Mailpit (SMTP :1025)
```

---

## Microservices

| Service | Port | Database | What It Does |
| :--- | :---: | :--- | :--- |
| **`api-gateway`** | `8080` | — | Single entry point for clients; handles routing, JWT validation via JWKS, and Redis-backed rate limiting. |
| **`auth-service`** | `8081` | `auth_db` | User registration, email verification, RS256 JWT + JWKS, refresh token rotation with reuse detection, instant Redis token revocation, login brute-force lockout, admin user management, and transactional outbox publishing to Kafka. |
| **`ticketing-service`** | `8082` | `ticketing_db` | Event catalog, inventory/seat holds, idempotent booking & checkout flows under flash-sale concurrency. |
| **`notification-service`** | `8083` | `notification_db` | Consumes Kafka domain events (`user.verification-requested`, booking events) and delivers emails (via Mailpit locally). |

---

## Tech Stack

| Category | Technologies |
| :--- | :--- |
| **Language & Runtime** | Java 21 (Virtual Threads enabled), Maven |
| **Framework** | Spring Boot 4.2, Spring WebMVC, Spring Security (OAuth2 Resource Server), Spring Data JPA |
| **Database & Migrations** | PostgreSQL 16, Flyway, Hibernate 7, UUIDv7 primary keys |
| **Caching & Coordination** | Redis 7 (JWT revocation blacklist + login lockout), ShedLock (distributed `@Scheduled` locking) |
| **Messaging** | Apache Kafka 3.7 (KRaft mode, idempotent producer, `acks=all`) |
| **API Docs** | SpringDoc OpenAPI 3 / Swagger UI (`springdoc-openapi-starter-webmvc-ui`) |
| **Testing** | JUnit 5, AssertJ, Mockito, Spring MockMvc, Testcontainers (Postgres, Redis, Kafka) |
| **Dev & Infra Tools** | Docker Compose, Adminer, RedisInsight, Kafka UI, Mailpit |

---

## Key Engineering Patterns (`auth-service`)

- **Asymmetric JWT (RS256 + JWKS):** `auth-service` signs tokens with its private key and exposes `/.well-known/jwks.json` so downstream services verify JWTs without sharing secrets.
- **Instant Token Revocation:** Logout, `logout-all`, password changes, and admin blocks revoke active JWTs immediately via Redis (`jti` & `revoked_after` checks).
- **Refresh Token Rotation & Reuse Detection:** HttpOnly `SameSite=Strict` refresh cookies rotate on every refresh; replaying an old token revokes the entire token family.
- **Transactional Outbox + ShedLock:** Events are saved to `outbox_events` in the same DB transaction as business state, then published in-order to Kafka by a ShedLock-guarded scheduler.
- **Brute-Force Lockout:** 5 failed logins lock the account for 15 minutes in Redis (`429 RATE_LIMITED` + `Retry-After`).

---

## Quick Start

### 1. Start Infrastructure (Postgres, Redis, Kafka, UIs)
```bash
docker compose up -d postgres redis kafka mailpit adminer redisinsight kafka-ui
```

### 2. Run `auth-service`
```bash
cd auth-service
./mvnw spring-boot:run
```

### 3. Run Unit & Integration Tests (requires Docker for Testcontainers)
```bash
cd auth-service
./mvnw verify
```

---

## Local Tooling URLs

| Tool | URL |
| :--- | :--- |
| **Auth Service Swagger UI** | `http://localhost:8081/swagger-ui.html` |
| **Auth Service Health** | `http://localhost:8081/actuator/health` |
| **Adminer (PostgreSQL UI)** | `http://localhost:8085` |
| **RedisInsight** | `http://localhost:8086` |
| **Kafka UI** | `http://localhost:8087` |
| **Mailpit (Email Inbox)** | `http://localhost:8025` |
