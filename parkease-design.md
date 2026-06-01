# ParkEase India — v3 System Design & Engineering Blueprint

**Stack:** Java 21 · Spring Boot 3.3 · Spring AI · TypeScript · React · Vite  
**Mode:** Local-first (Docker Compose). Server-ready architecture — zero rework for cloud migration.  
**Version:** 3.0 · Revised architecture from v2 (FastAPI/Python) to full Java backend  

---

## Table of Contents

1. [Project Overview](#1-project-overview)
2. [Repository Structure](#2-repository-structure)
3. [Local Development Stack](#3-local-development-stack)
4. [Architecture Overview](#4-architecture-overview)
5. [Service Catalog](#5-service-catalog)
6. [Data Architecture](#6-data-architecture)
7. [End-to-End Flow: Booking](#7-end-to-end-flow-booking)
8. [End-to-End Flow: AI Booking Agent](#8-end-to-end-flow-ai-booking-agent)
9. [Design Patterns](#9-design-patterns)
10. [Inter-Service Communication](#10-inter-service-communication)
11. [Frontend Architecture](#11-frontend-architecture)
12. [Shared Library](#12-shared-library)
13. [Database Schema](#13-database-schema)
14. [API Contract Strategy](#14-api-contract-strategy)
15. [CI/CD Pipeline](#15-cicd-pipeline)
16. [Phase Delivery Plan](#16-phase-delivery-plan)
17. [Migration Path to Production Server](#17-migration-path-to-production-server)
18. [Security Hardening](#18-security-hardening)
19. [Observability](#19-observability)
20. [Development Workflow](#20-development-workflow)

---

## 1. Project Overview

ParkEase is a peer-to-peer parking marketplace for Indian metro cities. Drivers discover and book private parking spots. Hosts list their spaces and receive payouts.

**Core problem:** No reliable, real-time platform for short-duration private parking in dense Indian metros. Municipal lots are full. Road-side parking is unregulated. Residential driveways, office basements, and commercial plots sit idle.

**Business model:** Platform takes 15–20% commission. Razorpay handles driver charge and host payout via Razorpay Route. GST at 18%. TDS under Section 194O at 1% for hosts earning above INR 5L/year.

**Target markets Phase 1:** Bengaluru, Pune  
**Target markets Phase 2:** Mumbai, Delhi NCR  
**Target markets Phase 3:** Hyderabad, Chennai, Kolkata, Ahmedabad

**Stack decision rationale:**  
The v2 Python/FastAPI stack worked for prototyping but creates JVM-vs-Python friction for a team moving toward unified backend expertise. Spring Boot 3.3 with Java 21 virtual threads delivers comparable async throughput to FastAPI with far stronger typing, mature enterprise libraries, and a single language across all backend services. Spring AI replaces the LangGraph-based booking agent with a Spring-native implementation that integrates directly with the existing Spring context, transaction management, and security.

---

## 2. Repository Structure

Multi-repo. Each bounded domain has an independent repo, CI/CD pipeline, versioning, and deployment cadence.

```
parkease-backend          # All 8 Spring Boot microservices (multi-module Maven)
parkease-shared           # Java library published to private Maven repo (Nexus/GitHub Packages)
parkease-db-migrations    # Goose migration files per service schema
parkease-web              # React + Vite + TypeScript (Turborepo monorepo)
parkease-android          # Kotlin + Jetpack Compose (Phase 1+)
parkease-ios              # Swift + SwiftUI (Phase 4)
parkease-infra            # Docker Compose (local) + Terraform/Helm (future server)
```

### 2.1 `parkease-backend` — Internal Layout

```
parkease-backend/
├── pom.xml                          # Parent POM — dependency versions locked here
├── services/
│   ├── identity-svc/
│   │   ├── src/main/java/in/parkease/identity/
│   │   │   ├── IdentityApplication.java
│   │   │   ├── controller/          # REST controllers
│   │   │   ├── service/             # Business logic
│   │   │   ├── repository/          # Spring Data JPA repositories
│   │   │   ├── domain/              # JPA entities + domain objects
│   │   │   ├── dto/                 # Request/Response DTOs (records)
│   │   │   ├── event/               # Kafka event producers/consumers
│   │   │   ├── config/              # Spring config beans
│   │   │   └── exception/           # Service-specific exceptions
│   │   ├── src/main/resources/
│   │   │   ├── application.yml
│   │   │   └── application-local.yml
│   │   ├── src/test/java/
│   │   └── pom.xml
│   ├── listing-svc/
│   ├── search-svc/
│   ├── booking-svc/
│   ├── payment-svc/
│   ├── notification-svc/
│   ├── trust-svc/
│   ├── analytics-svc/
│   └── ai-svc/                      # Spring AI booking agent (NEW in v3)
├── docker-compose.yml               # Full local stack
└── docker-compose.infra.yml         # Infrastructure only (Postgres, Redis, Kafka, etc.)
```

### 2.2 `parkease-shared` — Internal Layout

```
parkease-shared/
├── src/main/java/in/parkease/shared/
│   ├── auth/
│   │   ├── JwtUtil.java
│   │   └── JwtAuthFilter.java
│   ├── kafka/
│   │   ├── KafkaEventPublisher.java
│   │   └── events/                  # Shared Kafka event POJOs
│   ├── exception/
│   │   ├── ParkEaseException.java
│   │   └── GlobalExceptionHandler.java
│   ├── dto/
│   │   └── ApiResponse.java         # Standardized response wrapper
│   ├── outbox/
│   │   ├── OutboxEvent.java
│   │   └── OutboxRelayService.java
│   └── observability/
│       └── TracingConfig.java
└── pom.xml
```

### 2.3 `parkease-db-migrations` — Internal Layout

```
parkease-db-migrations/
├── migrations/
│   ├── identity/
│   │   ├── 001_create_users.sql
│   │   ├── 002_create_otp_log.sql
│   │   ├── 003_create_vehicles.sql
│   │   └── 004_create_device_fingerprints.sql
│   ├── listing/
│   │   ├── 001_create_cities.sql
│   │   ├── 002_create_parking_spots.sql
│   │   ├── 003_create_spot_availability.sql
│   │   └── 004_create_pricing_rules.sql
│   ├── booking/
│   │   ├── 001_create_bookings.sql
│   │   ├── 002_create_outbox_events.sql
│   │   └── 003_add_gist_exclusion_constraint.sql
│   ├── payment/
│   │   ├── 001_create_payment_events.sql
│   │   └── 002_create_wallet_ledger.sql
│   ├── notification/
│   │   └── 001_create_notification_log.sql
│   └── trust/
│       ├── 001_create_reviews.sql
│       └── 002_create_disputes.sql
├── goose.env.local                  # Local DB credentials
└── Makefile                         # make migrate-up, make migrate-down, etc.
```

---

## 3. Local Development Stack

All infrastructure runs via Docker Compose. No cloud dependencies in local mode.

### 3.1 `docker-compose.infra.yml` — Infrastructure Services

| Container | Image | Port | Purpose |
|---|---|---|---|
| `postgres` | `postgis/postgis:16-3.4` | 5432 | Single Postgres instance. Separate schemas per service (identity, listing, booking, payment, notification, trust). PostGIS extension for geo queries. |
| `redis` | `redis:7-alpine` | 6379 | Slot locks, search cache, rate limiting, session store |
| `redpanda` | `redpandadata/redpanda:latest` | 9092 (Kafka), 8081 (Schema Registry), 8082 (Admin) | Kafka-compatible. Single node for local. No ZooKeeper. Drop-in for AWS MSK in production. |
| `minio` | `minio/minio:latest` | 9000 | S3-compatible object storage for photos, invoices, PDFs. Drop-in for AWS S3 in production. |
| `mailhog` | `mailhog/mailhog` | 1025 (SMTP), 8025 (Web UI) | Local email sink for notification testing |
| `grafana` | `grafana/grafana:latest` | 3000 | Dashboards |
| `prometheus` | `prom/prometheus:latest` | 9090 | Metrics scraping |
| `tempo` | `grafana/tempo:latest` | 3200, 4317 | Distributed traces |
| `otel-collector` | `otel/opentelemetry-collector` | 4317, 4318 | Collects traces from all services |
| `nexus` | `sonatype/nexus3` | 8081 | Local Maven repo for `parkease-shared` jar |

### 3.2 `docker-compose.yml` — Full Stack (Infrastructure + All Services)

Extends `docker-compose.infra.yml` and adds all Spring Boot service containers. Each service image is built from its own Dockerfile.

### 3.3 Running Locally

```bash
# Start infrastructure only
docker compose -f docker-compose.infra.yml up -d

# Run migrations (Goose)
cd parkease-db-migrations && make migrate-up-all

# Start a single service (for development iteration)
cd services/booking-svc && ./mvnw spring-boot:run -Dspring-boot.run.profiles=local

# Start all services
docker compose up -d

# Reset everything
docker compose down -v && docker compose -f docker-compose.infra.yml up -d
```

### 3.4 Seed Data

A `seed` module in `parkease-backend` uses Spring Boot `ApplicationRunner` to insert fixture data on startup when `spring.profiles.active=local`. Inserts: 3 cities, 15 sub-areas per city, 50 parking spots, 5 test users (driver + host roles), and pre-set availability windows.

---

## 4. Architecture Overview

### 4.1 System Context

```
[ Driver (Web/Android) ]                [ Host (Web/Android) ]
         |                                       |
         v                                       v
[ Spring Cloud Gateway ]  <--  JWT validation, rate limiting, routing
         |
         |---> identity-svc     (auth, user management)
         |---> listing-svc      (spot management, photos)
         |---> search-svc       (geo search, availability, pricing)
         |---> booking-svc      (booking state machine, QR)
         |---> payment-svc      (Razorpay, ledger, payouts)
         |---> ai-svc           (Spring AI booking agent)
         |---> trust-svc        (reviews, disputes)
         |---> analytics-svc    (reporting, ClickHouse)
         |
         v
[ Apache Kafka (Redpanda local) ]
         |
         |---> notification-svc  (SMS via Kaleyra, push via FCM, email via SES)
```

### 4.2 Technology Mapping

| Layer | Technology | Rationale |
|---|---|---|
| HTTP Framework | Spring Boot 3.3 | Mature, annotation-driven, strong ecosystem. Virtual thread support via Java 21 eliminates reactor complexity. |
| Java Version | Java 21 | Virtual threads (Project Loom) for high-concurrency I/O without reactive programming overhead. Record types for clean DTOs. |
| Database Access | Spring Data JPA + Hibernate 6 | JPA for OLTP services. Native SQL via `@Query` for complex geo/analytical queries. |
| Database | PostgreSQL 16 + PostGIS | Geo queries for search. Schema-per-service isolation within a single local Postgres instance. |
| Geo Queries | PostGIS `ST_DWithin` with GiST index | Sub-50ms geo search at scale. Same approach as v2. |
| Caching | Spring Data Redis + Lettuce | Slot locks, search result cache, rate limit counters. |
| Messaging | Spring Kafka | Kafka producer/consumer. CloudEvents-compliant event envelopes. |
| API Gateway | Spring Cloud Gateway | Route definitions in YAML. JWT validation filter. Rate limiting via Redis. |
| AI Agent | Spring AI 1.0 | Chat client, tool calling, prompt templates, Advisors API. Local Ollama integration + OpenAI fallback. |
| Migrations | Goose (Go-based) | Simple, language-agnostic SQL migrations. Goose is called externally — no runtime migration (Flyway/Liquibase are not used). |
| Build Tool | Maven (multi-module) | Predictable, enterprise-standard. Parent POM locks all dependency versions. |
| Frontend | React 18 + Vite 5 + TypeScript | Vite for fast HMR. React Query (TanStack) for server state. Zustand for UI state. |
| Frontend build | Turborepo | Manages `apps/driver`, `apps/admin`, `packages/ui` in a single repo. |
| Android | Kotlin + Jetpack Compose | Retained from v2. Clean Architecture. Retrofit for API. |
| Containerization | Docker + Docker Compose | Local development. Images are production-ready — same Dockerfile runs locally and in production. |
| OpenAPI | springdoc-openapi 2.x | Auto-generates OpenAPI 3.1 spec from controller annotations. Spec used to generate TypeScript API client. |

---

## 5. Service Catalog

### SVC-01 — identity-svc

**Responsibility:** User registration, OTP login, JWT issuance, vehicle management, KYC.

**Local port:** 8081  
**Schema:** `identity`  
**Kafka:** Produces `user.registered`, `user.kyc_submitted`

**Key design decisions:**
- OTP via Kaleyra SMS (local: logged to console + MailHog). 6-digit OTP, SHA-256 hash stored, TTL 5 minutes.
- JWT: RS256. Private key in `application-local.yml` (PKCS8 PEM). Spring Security `JwtDecoder` bean validates all incoming tokens at gateway + service level.
- No password. Phone number is the identity anchor.
- Vehicle profiles: one user, multiple vehicles. Vehicle type (TWO_WHEELER, FOUR_WHEELER, SUV, COMMERCIAL) determines which spots are eligible.
- KYC Phase 2: Aadhaar OTP (Sandbox API local) + PAN validation. PAN stored AES-256-GCM encrypted.

**Endpoints:**

| Method | Path | Description |
|---|---|---|
| POST | `/auth/otp/send` | Send OTP to phone number |
| POST | `/auth/otp/verify` | Verify OTP, return JWT |
| POST | `/auth/refresh` | Refresh JWT |
| GET | `/users/me` | Get authenticated user profile |
| PUT | `/users/me` | Update profile |
| POST | `/users/me/vehicles` | Add vehicle |
| DELETE | `/users/me/vehicles/{id}` | Remove vehicle |
| GET | `/internal/users/{id}` | Internal only — service-to-service user lookup |

---

### SVC-02 — listing-svc

**Responsibility:** Parking spot CRUD, photo management, availability windows, pricing rules, host onboarding.

**Local port:** 8082  
**Schema:** `listing`  
**Kafka:** Produces `spot.activated`, `spot.suspended`, `spot.blocked_dates_updated`

**Key design decisions:**
- Photo upload: client calls `GET /spots/{id}/photos/upload-url`. listing-svc returns a pre-signed MinIO PUT URL (local) or S3 URL (production). Client uploads directly. Client then calls `POST /spots/{id}/photos` with the object key. Service stores the CDN URL.
- Availability is expressed as recurring weekly windows (e.g., Mon–Fri 07:00–22:00) plus override blocked dates. A separate table `spot_availability` stores the weekly pattern. `spot_blocked_dates` stores exceptions.
- Spot verification (Phase 1): admin manually reviews and activates. Phase 2: computer vision via Spring AI + Ollama to verify photo quality and GPS coordinates match.
- Pricing rules: base_price_per_hour + peak_multiplier (hour-of-day) + surge_multiplier (demand-driven, Phase 2) + day_of_week_override. Stored per spot.

**Endpoints:**

| Method | Path | Description |
|---|---|---|
| POST | `/spots` | Create new listing (host) |
| GET | `/spots/{id}` | Get spot details |
| PUT | `/spots/{id}` | Update spot |
| DELETE | `/spots/{id}` | Deactivate spot |
| POST | `/spots/{id}/photos/upload-url` | Get pre-signed upload URL |
| POST | `/spots/{id}/photos` | Register uploaded photo |
| GET | `/host/spots` | List host's spots |
| GET | `/spots/{id}/availability` | Get availability windows |
| PUT | `/spots/{id}/availability` | Update availability |
| POST | `/spots/{id}/blocked-dates` | Block specific dates |
| GET | `/admin/spots/pending` | Admin: spots pending verification |
| POST | `/admin/spots/{id}/activate` | Admin: activate spot |

---

### SVC-03 — search-svc

**Responsibility:** Geo-filtered spot discovery, real-time availability computation, price estimation, surge pricing engine.

**Local port:** 8083  
**Schema:** None. Reads from `listing` schema via read replica connection (same Postgres locally). Uses Redis for result cache.  
**Kafka:** Consumes `booking.created`, `booking.cancelled`, `spot.activated`, `spot.suspended`

**Key design decisions:**
- Performance target: p99 < 300ms end-to-end.
- Cache-Aside pattern: Redis key `s:{sub_area_id}:{slot_hash}:{vehicle_type}`, TTL 60 seconds. Cache MISS triggers PostGIS query.
- PostGIS query: `ST_DWithin(coordinates::geography, ST_MakePoint(:lng, :lat)::geography, :radiusMeters)` with GiST index on `parking_spots.coordinates`. Executed via `@NativeQuery`.
- Availability conflict check: correlated subquery joins against `booking.bookings` on the same Postgres instance (separate schema). In production: read replica.
- Surge Pricing Engine (Phase 2): inline computation per result. `INCR bookings:{sub_area_id}:{15min_bucket}` in Redis with TTL 900s. If count exceeds `surge_threshold`, multiply `base_price` by `surge_multiplier`.
- Price lock: computed price is returned in search result and stored at booking creation time. Price is never recomputed after booking is confirmed.
- Cursor pagination: 20 spots per page. Cursor is base64url-encoded `{last_spot_id}:{distance}`.

**Endpoints:**

| Method | Path | Description |
|---|---|---|
| GET | `/spots/search` | Main search. Params: lat, lng, radius_km, vehicle_type, start_time, end_time, amenities, city_id, cursor |
| GET | `/spots/{id}/availability` | Real-time availability windows for spot detail page |
| GET | `/spots/{id}/price-estimate` | Price estimate for a given time range (with surge) |
| GET | `/sub-areas/{id}/demand` | Phase 2: current demand level and surge status for a sub-area |

---

### SVC-04 — booking-svc

**Responsibility:** Booking state machine, slot reservation, QR code generation and validation, overstay detection.

**Local port:** 8084  
**Schema:** `booking`  
**Kafka:** Produces `booking.created`, `booking.confirmed`, `booking.cancelled`, `booking.active`, `booking.completed`, `booking.overstay_detected`. Consumes `payment.captured`, `payment.timeout`.

**Key design decisions:**

**Double-guard slot reservation (non-negotiable):**
1. Redis `SET slot:{spot_id}:{start_time_iso} NX EX 300` — atomic, 5-minute TTL. If key exists: return 409 immediately. No DB write.
2. PostgreSQL GiST EXCLUDE: `EXCLUDE USING GIST (spot_id WITH =, booking_range WITH &&) WHERE (status NOT IN ('CANCELLED', 'TIMED_OUT'))`. If constraint fails: return 409, delete Redis key.

Both guards must pass. Either can fail independently. This eliminates double-booking under concurrent load.

**Idempotency:** Client sends `Idempotency-Key: {uuid_v4}` header. booking-svc checks the key against `idempotency_keys` table before any write. Duplicate request returns the same stored response.

**State machine:** `INITIATED → PENDING_PAYMENT → CONFIRMED → ACTIVE → COMPLETED`. Failure paths: `→ CANCELLED` (host cancel, user cancel before payment), `→ TIMED_OUT` (no payment in 5 minutes), `→ OVERSTAY` (no checkout after end_time + 30 min grace).

**QR token:** HMAC-SHA256(`booking_id:spot_id:start_time_iso`, shared_secret) encoded as base64url. Valid for booking duration. Host scans to confirm check-in and check-out.

**Overstay detection:** `@Scheduled(fixedDelay = 300000)` (5-minute interval). Finds `ACTIVE` bookings where `end_time + 30 min < NOW()` and no `actual_checkout_at`. Transitions to `OVERSTAY`, publishes `booking.overstay_detected`.

**Transactional Outbox:** Every booking state transition writes the new booking row AND an `outbox_events` row in a single `@Transactional` method. A separate `OutboxRelayService` (from `parkease-shared`) polls for unsent events and publishes to Kafka, then marks as sent. This guarantees exactly-once Kafka delivery relative to the DB write.

**Endpoints:**

| Method | Path | Description |
|---|---|---|
| POST | `/bookings` | Create booking. Requires `Idempotency-Key`. Double-guard executes here. Returns booking_id + Razorpay order_id. |
| GET | `/bookings/{id}` | Get booking with QR token and current status |
| GET | `/bookings/me` | List user bookings. Cursor paginated. |
| POST | `/bookings/{id}/cancel` | Cancel. Computes refund tier. Publishes `booking.cancelled`. |
| POST | `/bookings/{id}/checkin` | Validate QR token or PIN. Transition CONFIRMED → ACTIVE. |
| POST | `/bookings/{id}/checkout` | End booking. Transition ACTIVE → COMPLETED. |
| POST | `/bookings/{id}/extend` | Phase 2: Request time extension. |
| GET | `/host/bookings` | Host: list bookings for their spots |

---

### SVC-05 — payment-svc

**Responsibility:** Razorpay order creation, webhook processing, escrow, host payout via Razorpay Route, TDS computation, GST invoice generation, refund engine, append-only ledger.

**Local port:** 8085  
**Schema:** `payment`  
**Kafka:** Consumes `booking.created`, `booking.completed`, `booking.cancelled`, `booking.overstay_detected`. Produces `payment.captured`, `payment.timeout`, `payment.refunded`.

**Key design decisions:**

**Webhook security:** Razorpay signs webhook body with HMAC-SHA256(body, webhook_secret). payment-svc recomputes and compares before any DB write. Mismatched signature → 400, no action.

**Idempotent webhook handler:** Before processing any webhook, check if `razorpay_payment_id` already exists in `payment_events`. If yes → return HTTP 200 immediately (no-op). Prevents double-charge or double-payout on Razorpay retries.

**Append-only ledger:** `payment_events` table is never updated, only inserted. Each state change (CHARGE, PLATFORM_FEE, TDS_DEDUCTED, PAYOUT, REFUND, OVERSTAY_PENALTY) is a new row with type, amount, and timestamp. Current payment state is derivable from the event stream.

**Escrow flow:** On `booking.created` → create Razorpay order → store order_id. On `payment.captured` webhook → mark booking confirmed (via Kafka `payment.captured` event to booking-svc). On `booking.completed` → compute platform_fee (15%), compute TDS (1% if host crosses threshold), create Razorpay Route transfer to host's linked bank account.

**Refund tiers:**
- Cancel > 24h before start: 100% refund
- Cancel 6–24h before start: 50% refund
- Cancel < 6h before start: 0% refund (platform retains as no-show fee)

**GST Invoice:** Generated via Apache PDFBox (Java). Template stored in `resources/templates/invoice.html`. PDF stored in MinIO (local) or S3 (production). Pre-signed URL returned to client.

---

### SVC-06 — notification-svc

**Responsibility:** SMS (Kaleyra), push notification (FCM), email (AWS SES / local MailHog). Event-driven only. No REST API exposed externally.

**Local port:** 8086  
**Schema:** `notification`  
**Kafka:** Consumes all booking.* and payment.* events.

**Key design decisions:**
- Pure consumer. Receives all data via Kafka. Calls zero other services.
- Kubernetes NetworkPolicy (production): notification-svc can only reach external provider endpoints (Kaleyra API, FCM API, SES API). Cannot call any internal service.
- Local: SMS logs to console. Push logs to console. Email goes to MailHog.
- Retry: Spring Kafka `@RetryableTopic` with exponential backoff (1s, 2s, 4s, max 3 attempts). Dead-letter topic `notification.dlq` for permanently failed events.
- Template engine: Thymeleaf for email HTML templates, plain string interpolation for SMS.

---

### SVC-07 — trust-svc

**Responsibility:** Reviews (driver reviews host/spot, host reviews driver), disputes, fraud flags, host cancellation tracking.

**Local port:** 8087  
**Schema:** `trust`  
**Kafka:** Consumes `booking.completed` (enables review window for both parties).

**Key design decisions:**
- Review window: 72 hours after `booking.completed`. After that, `POST /reviews` returns 403.
- Double-blind review: both parties submit reviews independently. Neither sees the other's review until both have submitted or the window closes.
- Fraud flag: automated rules (Phase 2). Multiple cancellations in 24h, QR validation failures, disputed bookings. Flagged users go to manual review queue.

---

### SVC-08 — analytics-svc

**Responsibility:** Event ingestion from Kafka into ClickHouse, revenue reporting, demand heatmaps, TDS Form 16A export.

**Local port:** 8088  
**Schema:** ClickHouse (separate container, port 8123)  
**Kafka:** Consumes ALL topics as separate consumer group `analytics-svc-group`.

**Key design decisions:**
- Never queries OLTP databases. All data flows through Kafka.
- ClickHouse tables: `bookings_events`, `payment_events`, `user_events`, `spot_events`. MergeTree engine, `PARTITION BY toYYYYMM(created_at)`.
- Materialized views for pre-aggregated metrics: daily revenue per city, daily booking count per sub-area, rolling 7-day utilization per spot.
- ClickHouse local: `clickhouse/clickhouse-server` container in `docker-compose.infra.yml`.

---

### SVC-09 — ai-svc (NEW in v3)

**Responsibility:** Conversational booking assistant. Natural language search (e.g., "find parking near Indiranagar metro for 3 hours tomorrow morning"). Also handles spot recommendation, booking status queries, and host analytics questions.

**Local port:** 8089  
**Kafka:** Produces `booking.initiated_via_ai`  
**AI Runtime:** Ollama (local, `llama3.1:8b`). Production: OpenAI GPT-4o or Anthropic Claude via Spring AI.

**Spring AI components used:**

**ChatClient:** Primary entry point. Configured with system prompt defining the agent's role, limitations, and tool access.

**Tool Calling:** Spring AI `@Tool` annotation on service methods. The AI decides which tools to call based on user input.

```
Available tools:
  searchSpots(lat, lng, radius, vehicleType, startTime, endTime)  → calls search-svc REST
  getSpotDetails(spotId)                                           → calls listing-svc REST
  createBookingIntent(spotId, startTime, endTime, vehicleId)       → calls booking-svc REST
  getUserBookings(userId)                                          → calls booking-svc REST
  getSpotAvailability(spotId, date)                                → calls search-svc REST
```

**Advisors API:** `MessageChatMemoryAdvisor` maintains conversation context window (last 10 turns). `SafeGuardAdvisor` blocks out-of-scope requests (no financial advice, no personal data exposure).

**Prompt Templates:** Stored in `resources/prompts/`. Parameterized with user context (city, vehicle type, active bookings).

**VectorStore (Phase 2):** Spring AI `VectorStore` backed by pgvector. Enables semantic search over spot descriptions. "covered parking with CCTV near tech park" retrieves relevant spots via embedding similarity before tool call.

**Streaming:** Server-Sent Events via Spring WebFlux reactive endpoint. The frontend streams the agent response token-by-token.

**Endpoints:**

| Method | Path | Description |
|---|---|---|
| POST | `/chat` | Send message, get AI response (non-streaming) |
| POST | `/chat/stream` | Send message, get SSE stream |
| DELETE | `/chat/session` | Clear conversation memory |

---

## 6. Data Architecture

### 6.1 Database Isolation

Single PostgreSQL instance (local). Separate schema per service. In production: separate RDS instances per critical service (booking, payment) or shared Aurora with schema isolation for others.

| Service | Schema | Critical Tables |
|---|---|---|
| identity-svc | `identity` | `users`, `otp_log`, `vehicles`, `device_fingerprints` |
| listing-svc | `listing` | `cities`, `sub_areas`, `parking_spots`, `spot_availability`, `spot_blocked_dates`, `pricing_rules` |
| search-svc | `—` | None. Read-only access to `listing` schema. |
| booking-svc | `booking` | `bookings`, `outbox_events`, `idempotency_keys` |
| payment-svc | `payment` | `payment_events` (append-only), `wallet_ledger` |
| notification-svc | `notification` | `notification_log` |
| trust-svc | `trust` | `reviews`, `disputes`, `fraud_flags` |

### 6.2 Cross-Service Data Access Rules

- No service reads another service's schema directly, **except search-svc**, which has read-only access to the `listing` schema via a dedicated read-only Postgres role.
- All other cross-service data access goes through REST endpoints.
- Analytics-svc reads nothing from OLTP schemas. All data arrives via Kafka.

### 6.3 Migration Strategy

Goose manages all schema changes. Goose is NOT embedded in the Spring Boot application. It runs as a separate step before service startup, called explicitly:

```bash
# From parkease-db-migrations
GOOSE_DRIVER=postgres GOOSE_DBSTRING="postgres://..." goose -dir migrations/booking up
```

In Docker Compose (local): a one-shot `migrate` container runs `goose up` for all schemas before any service container starts (`depends_on` + `condition: service_completed_successfully`).

**Expand-Contract for zero-downtime production changes:**
1. Expand: add new column (nullable)
2. Deploy: code writes both old and new columns
3. Backfill: UPDATE where new column is null
4. Deploy: code reads new column only
5. Contract: drop old column

Each step is a separate PR and deployment.

---

## 7. End-to-End Flow: Booking

This covers the complete technical path from a driver tapping "Book" to money appearing in the host's bank account.

### Step 1 — Search (Driver)

```
Driver app → GET /spots/search?lat=12.97&lng=77.64&radius_km=1&vehicle_type=FOUR_WHEELER
           &start_time=2025-06-15T10:00:00&end_time=2025-06-15T13:00:00

Spring Cloud Gateway → validates JWT → routes to search-svc

search-svc:
  1. Compute slot_hash from start_time + end_time + vehicle_type
  2. Redis GET s:{sub_area_id}:{slot_hash}:FOUR_WHEELER
  3. Cache HIT (TTL 60s): return cached JSON
  4. Cache MISS:
     a. PostGIS: ST_DWithin query, filter ACTIVE spots
     b. Availability conflict check: exclude spots with overlapping confirmed bookings
     c. SurgePricingEngine (Phase 2): compute final price per spot
     d. Sort by distance ASC, then avg_rating DESC
     e. Redis SET with 60s TTL
     f. Return paginated results
```

### Step 2 — Booking Intent (Driver selects a spot)

```
Driver app → POST /bookings
             Headers: Authorization: Bearer {jwt}, Idempotency-Key: {uuid_v4}
             Body: { spot_id, vehicle_id, start_time, end_time, locked_price }

Spring Cloud Gateway → validates JWT → routes to booking-svc

booking-svc:
  1. Check idempotency_keys table. If exists: return stored response.
  2. Redis: SET slot:{spot_id}:{start_time_iso} NX EX 300
     → If NX fails: return 409 SLOT_LOCKED
  3. BEGIN TRANSACTION
     a. INSERT INTO booking.bookings (status=INITIATED, ...)
     b. INSERT INTO booking.outbox_events (topic='booking.created', payload={...})
  4. COMMIT
     → If GiST EXCLUDE fires on INSERT: rollback, DEL Redis key, return 409 SLOT_CONFLICT
  5. INSERT INTO idempotency_keys (key, response_body)
  6. Return: { booking_id, razorpay_order_id }

OutboxRelayService (async, polls every 1s):
  → Reads unsent outbox_events
  → Publishes booking.created to Kafka
  → Marks as sent
```

### Step 3 — Payment (Driver pays via Razorpay UPI)

```
Kafka: booking.created
  → payment-svc consumes
  → Creates Razorpay order (INR paise)
  → Stores in payment_events (type=ORDER_CREATED)
  → Returns order_id + UPI deep link to client via booking-svc callback

Driver app: opens Razorpay UPI checkout
Driver completes UPI payment

Razorpay → POST /webhooks/razorpay (payment-svc)
  → Verify HMAC-SHA256 signature
  → Check idempotency (razorpay_payment_id in payment_events?)
  → INSERT payment_events (type=CHARGE, amount, status=SUCCESS)
  → Publish payment.captured to Kafka
  → Return HTTP 200 to Razorpay

Kafka: payment.captured
  → booking-svc: UPDATE booking SET status=CONFIRMED
  → Insert outbox event booking.confirmed

Kafka: booking.confirmed
  → notification-svc: Send SMS + push with QR code to driver
```

### Step 4 — Check-in (Driver arrives)

```
Driver app shows QR code (HMAC token)
Host scans QR or driver enters PIN

Driver app → POST /bookings/{id}/checkin
             Body: { qr_token: "{hmac_base64url}" }

booking-svc:
  1. Recompute HMAC-SHA256(booking_id:spot_id:start_time_iso, secret)
  2. Compare with submitted token (constant-time compare)
  3. Check: booking status = CONFIRMED, current time within booking window (±15 min)
  4. UPDATE bookings SET status=ACTIVE, actual_checkin_at=NOW()
  5. Publish booking.active

notification-svc:
  → Driver: "Check-in confirmed. Enjoy your parking."
  → Host: "Driver has arrived at your spot."
```

### Step 5 — Check-out and Payout

```
Driver app → POST /bookings/{id}/checkout

booking-svc:
  1. UPDATE bookings SET status=COMPLETED, actual_checkout_at=NOW()
  2. Publish booking.completed

Kafka: booking.completed → payment-svc:
  1. Compute platform_fee = total_amount * 0.15
  2. Compute TDS = host_earning * 0.01 (if host crosses threshold)
  3. INSERT payment_events (type=PLATFORM_FEE)
  4. INSERT payment_events (type=TDS_DEDUCTED)
  5. Compute host_payout = total_amount - platform_fee - TDS
  6. Razorpay Route: create transfer to host's linked account
  7. INSERT payment_events (type=PAYOUT)
  8. Generate GST invoice PDF → store in MinIO/S3
  9. Publish payment.payout_initiated

Kafka: booking.completed → trust-svc:
  1. Open review window (72h) for both driver and host

Kafka: booking.completed → analytics-svc:
  1. INSERT into ClickHouse bookings_events
```

---

## 8. End-to-End Flow: AI Booking Agent

**User:** "I need covered parking near Koramangala 4th Block for my Swift Dzire tomorrow 9am to 12pm. Show me options under ₹50/hour."

```
Driver app → POST /chat/stream
             Body: { message: "I need covered parking...", session_id: "{uuid}" }

ai-svc:
  1. ChatClient receives message
  2. MessageChatMemoryAdvisor: load last 10 turns from in-memory store
  3. SafeGuardAdvisor: check message against policy (pass)
  4. LLM (Ollama/llama3.1 local, GPT-4o production) decides to call tool:
     searchSpots(
       lat=12.9307, lng=77.6206,    # geocoded from "Koramangala 4th Block"
       radius=1.0,
       vehicleType="FOUR_WHEELER",
       startTime="2025-06-16T09:00:00",
       endTime="2025-06-16T12:00:00"
     )
  5. searchSpots tool: calls search-svc REST GET /spots/search with params
  6. search-svc returns 8 spots
  7. Filter: spots with amenity COVERED and price_per_hour <= 50
  8. LLM receives filtered results (3 spots remain)
  9. LLM generates natural language response with spot summary + prices
 10. SSE stream tokens to client

User: "Book the second one."

ai-svc:
  1. LLM resolves "the second one" from conversation history to spot_id
  2. Calls createBookingIntent(spot_id=..., startTime=..., endTime=..., vehicleId=...)
  3. createBookingIntent tool: POST /bookings on booking-svc
  4. booking-svc: Redis SETNX + GiST guard executes
  5. Returns { booking_id, razorpay_order_id }
  6. ai-svc returns: "Booking initiated. Please complete payment via Razorpay."
  7. Client opens Razorpay payment sheet

After payment:
  → Standard booking flow (Step 3 onwards) runs identically
```

---

## 9. Design Patterns

### Pattern 01 — Choreography Saga

**Where:** booking-svc → payment-svc → notification-svc  
**Why:** The booking–payment–notification flow spans three services. No central orchestrator. Each service reacts to the previous service's Kafka event and emits its own. Compensating transactions (refund on cancel, slot release on payment timeout) trigger via downstream events.

```
booking.created    → payment-svc creates Razorpay order
payment.captured   → booking-svc transitions to CONFIRMED
booking.confirmed  → notification-svc sends SMS + push
payment.timeout    → booking-svc transitions to TIMED_OUT, DEL Redis key
booking.cancelled  → payment-svc processes refund
```

### Pattern 02 — Idempotent Consumer

**Where:** payment-svc (Razorpay webhook), booking-svc (idempotency_keys)  
**Why:** Razorpay retries webhook delivery if it does not receive a 200 within 5 seconds. payment-svc checks `razorpay_payment_id` existence before processing. booking-svc checks `Idempotency-Key` header before any write.

### Pattern 03 — Double Guard (Slot Reservation)

**Where:** booking-svc  
**Why:** Prevents double-booking under concurrent load. Redis SETNX is the optimistic fast-path (microseconds). GiST EXCLUDE is the pessimistic database-level guard. Either can fail independently.

```
Guard 1 — Redis (fast path):
  SET slot:{spot_id}:{start_iso} NX EX 300
  FAIL → 409 immediately, zero DB write

Guard 2 — PostgreSQL GiST (slow path):
  EXCLUDE USING GIST (spot_id WITH =, booking_range WITH &&)
  WHERE status NOT IN ('CANCELLED', 'TIMED_OUT')
  FAIL → 409, DEL Redis key
```

### Pattern 04 — Transactional Outbox

**Where:** booking-svc, payment-svc  
**Why:** A Kafka publish and a DB write cannot be made atomic natively. If the service crashes after the DB write but before the Kafka publish, the event is lost. The outbox table stores events in the same DB transaction as the main write. The `OutboxRelayService` (from `parkease-shared`) polls for unsent events and publishes to Kafka.

```java
@Transactional
public BookingResponse createBooking(BookingRequest request) {
    Booking booking = bookingRepository.save(new Booking(...));
    OutboxEvent event = OutboxEvent.of("booking.created", booking.toEvent());
    outboxEventRepository.save(event);
    return BookingResponse.from(booking);
    // OutboxRelayService polls separately and publishes
}
```

### Pattern 05 — Append-Only Ledger (Event Sourcing for Payments)

**Where:** payment-svc (`payment_events` table)  
**Why:** `payment_events` is never updated, only inserted. Current payment state is derivable from the event stream. Provides an immutable audit trail required for financial compliance and TDS reporting.

### Pattern 06 — Cache-Aside

**Where:** search-svc  
**Why:** Reduces PostGIS query load by 85%+ during peak hours. Same sub-area searched repeatedly. Redis key invalidated immediately on `booking.created` to prevent stale availability.

### Pattern 07 — Expand-Contract

**Where:** All services (Goose migrations)  
**Why:** Zero-downtime DB schema changes. Never drop a column in the same deployment that removes its usage. See Section 6.3.

### Pattern 08 — Backend-for-Frontend (BFF)

**Where:** Spring Cloud Gateway  
**Why:** JWT validation, rate limiting, route definitions, and simple request aggregation (spot detail page aggregates listing + trust + search data) live at the gateway. Services stay simple.

### Pattern 09 — Zero-Trust Internal Auth

**Where:** `/internal/*` endpoints  
**Why:** Service-to-service calls on `/internal/*` endpoints require an `X-Service-Token` header containing a short-lived service JWT. These endpoints are not routed through the gateway and not reachable from outside the Docker network (local) or VPC (production).

### Pattern 10 — Feature Flag Strangler

**Where:** All services (Flagsmith local, Flagsmith cloud production)  
**Why:** New features ship disabled. Enabled per `city_id`. Rollout: 1% → 10% → 100%. Surge pricing, AI agent, and KYC all ship this way.

---

## 10. Inter-Service Communication

### Synchronous (HTTP)

| Caller | Callee | Path | When |
|---|---|---|---|
| ai-svc | search-svc | `GET /spots/search` | Tool call during conversation |
| ai-svc | booking-svc | `POST /bookings` | Tool call after user confirms |
| booking-svc | identity-svc | `GET /internal/users/{id}` | Validate driver identity on booking |
| listing-svc | identity-svc | `GET /internal/users/{id}` | Validate host on spot creation |
| search-svc | listing-svc | `GET /internal/spots/batch` | Hydrate spot data on cache miss |

All internal HTTP calls use `RestClient` (Spring 6.1) with connection pool, timeout (3s connect, 5s read), and circuit breaker (`Resilience4j`). Retry 3 times with exponential backoff for 5xx responses. 4xx responses are not retried.

### Asynchronous (Kafka)

| Producer | Topic | Consumers |
|---|---|---|
| booking-svc | `booking.created` | payment-svc, search-svc, notification-svc, analytics-svc |
| booking-svc | `booking.confirmed` | notification-svc, analytics-svc |
| booking-svc | `booking.cancelled` | payment-svc, search-svc, notification-svc, analytics-svc |
| booking-svc | `booking.active` | notification-svc, analytics-svc |
| booking-svc | `booking.completed` | payment-svc, trust-svc, analytics-svc |
| booking-svc | `booking.overstay_detected` | payment-svc, notification-svc, analytics-svc |
| payment-svc | `payment.captured` | booking-svc |
| payment-svc | `payment.timeout` | booking-svc |
| payment-svc | `payment.refunded` | notification-svc, analytics-svc |
| listing-svc | `spot.activated` | search-svc, analytics-svc |
| listing-svc | `spot.suspended` | search-svc, analytics-svc |
| identity-svc | `user.registered` | notification-svc, analytics-svc |

**Event envelope (CloudEvents v1.0 compliant):**
```json
{
  "specversion": "1.0",
  "type": "in.parkease.booking.created",
  "source": "booking-svc",
  "id": "{uuid_v4}",
  "time": "2025-06-15T09:45:00Z",
  "datacontenttype": "application/json",
  "data": { ... }
}
```

**Consumer config:** `auto.offset.reset=earliest`. `enable.auto.commit=false`. Manual offset commit after successful processing. `@RetryableTopic` with DLT for permanent failures.

---

## 11. Frontend Architecture

### 11.1 Repository: `parkease-web`

```
parkease-web/
├── apps/
│   ├── driver/                  # Driver booking portal
│   │   ├── src/
│   │   │   ├── pages/           # Route-level components
│   │   │   ├── components/      # Feature components
│   │   │   ├── hooks/           # Custom React hooks (useSearch, useBooking, etc.)
│   │   │   ├── stores/          # Zustand stores (auth, booking flow state)
│   │   │   ├── api/             # Auto-generated from OpenAPI spec
│   │   │   └── main.tsx
│   │   └── vite.config.ts
│   └── admin/                   # Admin operations portal
│       └── src/
├── packages/
│   ├── ui/                      # Shared component library (Radix UI + Tailwind)
│   ├── api-client/              # Auto-generated TypeScript API client (openapi-typescript)
│   └── utils/                   # Shared utilities (date formatting, currency, etc.)
├── turbo.json
└── package.json                 # Root workspace
```

### 11.2 State Management

- **Server state:** TanStack Query (React Query). All API calls go through query/mutation hooks. Handles caching, background refetch, optimistic updates.
- **UI state:** Zustand. Booking flow wizard state, map viewport, auth user object.
- **Form state:** React Hook Form + Zod validation.

### 11.3 Key Libraries

| Library | Version | Purpose |
|---|---|---|
| React | 18 | UI framework |
| Vite | 5 | Build tool, HMR |
| TypeScript | 5.4 | Static typing |
| TanStack Query | 5 | Server state management |
| Zustand | 4 | UI/client state |
| React Hook Form | 7 | Forms |
| Zod | 3 | Schema validation |
| Radix UI | latest | Accessible headless components |
| Tailwind CSS | 3 | Utility CSS |
| @googlemaps/react-wrapper | latest | Google Maps integration |
| openapi-typescript | 6 | Generate TypeScript types from OpenAPI spec |
| openapi-fetch | latest | Typed fetch client from generated types |

### 11.4 API Client Generation

```bash
# Run after backend changes
cd packages/api-client
npx openapi-typescript http://localhost:8080/v3/api-docs -o ./src/schema.d.ts
```

This generates fully typed request and response types from the Spring Boot `springdoc-openapi` spec. No hand-written API client code.

### 11.5 Map Integration

Google Maps JavaScript API (local: use Maps Platform free tier). `@googlemaps/react-wrapper` handles API loading. Custom overlay renders parking spot markers with availability and price. Cluster markers beyond 20 spots visible per viewport.

### 11.6 AI Chat Widget

SSE client (`EventSource` or `fetch` with streaming) connects to `ai-svc POST /chat/stream`. Renders token-by-token output. Integrated in driver app as a persistent bottom sheet.

---

## 12. Shared Library

`parkease-shared` is a Java library published as a Maven JAR to a local Nexus instance (or GitHub Packages). All services declare it as a `<dependency>` in their `pom.xml`.

### 12.1 Components

**JwtUtil.java**
- `generateToken(userId, roles, expiry)` — generates RS256 JWT
- `validateToken(token)` — validates and extracts claims
- `extractUserId(token)` — utility method

**JwtAuthFilter.java**
- Spring Security `OncePerRequestFilter`
- Validates `Authorization: Bearer {token}` on all requests
- Skips `/actuator/**`, `/internal/**` paths (handled by gateway or service token)

**KafkaEventPublisher.java**
- `publish(topic, key, eventPayload)` — wraps payload in CloudEvents envelope, serializes to JSON, publishes via `KafkaTemplate`
- Handles serialization errors — logs to structured log, does not silently drop

**Shared Kafka Event POJOs**
- `BookingCreatedEvent`, `BookingConfirmedEvent`, `BookingCompletedEvent`, etc.
- `PaymentCapturedEvent`, `PaymentRefundedEvent`
- All are Java records. Serialized/deserialized via Jackson.

**ParkEaseException.java**
- Base exception with `errorCode`, `httpStatus`, `message`
- Subclasses: `SlotConflictException`, `BookingNotFoundException`, `UnauthorizedException`, etc.

**GlobalExceptionHandler.java**
- `@RestControllerAdvice` — catches all `ParkEaseException` subtypes
- Returns standardized `ApiResponse` with `{ success: false, error: { code, message } }`

**ApiResponse.java**
- `ApiResponse.success(data)` — wraps successful responses
- `ApiResponse.error(code, message)` — wraps error responses

**OutboxEvent.java + OutboxRelayService.java**
- Shared entity and relay logic
- Services import the relay as a Spring bean

**TracingConfig.java**
- Spring Boot auto-configuration for OpenTelemetry tracing
- Exports to OTLP endpoint (local: `otel-collector:4317`)

---

## 13. Database Schema

### `booking.bookings`

```sql
CREATE TABLE booking.bookings (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    spot_id         UUID NOT NULL,
    driver_id       UUID NOT NULL,
    vehicle_id      UUID NOT NULL,
    status          VARCHAR(20) NOT NULL,           -- INITIATED, PENDING_PAYMENT, CONFIRMED, ACTIVE, COMPLETED, CANCELLED, TIMED_OUT, OVERSTAY
    booking_range   TSTZRANGE NOT NULL,             -- For GiST exclusion
    locked_price    NUMERIC(10,2) NOT NULL,
    platform_fee    NUMERIC(10,2),
    idempotency_key UUID UNIQUE NOT NULL,
    actual_checkin_at  TIMESTAMPTZ,
    actual_checkout_at TIMESTAMPTZ,
    created_at      TIMESTAMPTZ DEFAULT NOW(),
    updated_at      TIMESTAMPTZ DEFAULT NOW(),

    EXCLUDE USING GIST (
        spot_id WITH =,
        booking_range WITH &&
    ) WHERE (status NOT IN ('CANCELLED', 'TIMED_OUT'))
);

CREATE INDEX idx_bookings_spot_id ON booking.bookings(spot_id);
CREATE INDEX idx_bookings_driver_id ON booking.bookings(driver_id);
CREATE INDEX idx_bookings_status ON booking.bookings(status);
```

### `booking.outbox_events`

```sql
CREATE TABLE booking.outbox_events (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    topic       VARCHAR(100) NOT NULL,
    event_key   VARCHAR(255),
    payload     JSONB NOT NULL,
    sent        BOOLEAN DEFAULT FALSE,
    created_at  TIMESTAMPTZ DEFAULT NOW()
);

CREATE INDEX idx_outbox_unsent ON booking.outbox_events(sent) WHERE sent = FALSE;
```

### `listing.parking_spots`

```sql
CREATE TABLE listing.parking_spots (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_id        UUID NOT NULL,
    sub_area_id     UUID NOT NULL,
    title           VARCHAR(200) NOT NULL,
    description     TEXT,
    address         TEXT NOT NULL,
    coordinates     GEOGRAPHY(POINT, 4326) NOT NULL,   -- PostGIS
    vehicle_types   TEXT[] NOT NULL,
    amenities       TEXT[],
    status          VARCHAR(20) DEFAULT 'PENDING',
    base_price_per_hour NUMERIC(8,2) NOT NULL,
    created_at      TIMESTAMPTZ DEFAULT NOW()
);

CREATE INDEX idx_spots_coordinates ON listing.parking_spots USING GIST(coordinates);
CREATE INDEX idx_spots_status ON listing.parking_spots(status);
CREATE INDEX idx_spots_sub_area ON listing.parking_spots(sub_area_id);
```

### `payment.payment_events`

```sql
CREATE TABLE payment.payment_events (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    booking_id          UUID NOT NULL,
    event_type          VARCHAR(50) NOT NULL,       -- ORDER_CREATED, CHARGE, PLATFORM_FEE, TDS_DEDUCTED, PAYOUT, REFUND, OVERSTAY_PENALTY
    amount              NUMERIC(10,2) NOT NULL,
    currency            CHAR(3) DEFAULT 'INR',
    razorpay_payment_id VARCHAR(100),               -- Index for idempotency check
    razorpay_order_id   VARCHAR(100),
    status              VARCHAR(20) NOT NULL,
    metadata            JSONB,
    created_at          TIMESTAMPTZ DEFAULT NOW()
    -- No UPDATE ever issued on this table
);

CREATE UNIQUE INDEX idx_payment_events_razorpay_id ON payment.payment_events(razorpay_payment_id)
    WHERE razorpay_payment_id IS NOT NULL;
CREATE INDEX idx_payment_events_booking ON payment.payment_events(booking_id);
```

---

## 14. API Contract Strategy

Spring Boot services expose OpenAPI 3.1 specs via `springdoc-openapi` at:
- `GET /v3/api-docs` — raw JSON
- `GET /swagger-ui.html` — Swagger UI (local only, disabled in production)

Spring Cloud Gateway aggregates all service specs at:
- `GET /v3/api-docs/{service-name}` — per-service spec
- `GET /v3/api-docs/all` — merged spec

`parkease-web` generates TypeScript types from the aggregated spec:
```bash
npx openapi-typescript http://localhost:8080/v3/api-docs/all -o packages/api-client/src/schema.d.ts
```

`parkease-android` generates Retrofit interfaces from the spec:
```bash
openapi-generator-cli generate -i http://localhost:8080/v3/api-docs/all -g kotlin -o generated-client/
```

Breaking changes in the API spec fail the frontend and Android CI pipelines. This makes breaking changes visible before they reach staging.

**Versioning:** All endpoints are prefixed `/v1/`. When a breaking change is required: add `/v2/` endpoints, support both versions until all clients migrate, then deprecate `/v1/`.

---

## 15. CI/CD Pipeline

All pipelines run in GitLab CI (matching existing `gitlab.nzminds.in` setup).

### 15.1 `parkease-backend` Pipeline

```yaml
stages:
  - validate
  - test
  - build
  - publish
  - deploy

validate:
  - mvn checkstyle:check (Google Java Style)
  - mvn pmd:check (static analysis)

test:
  - mvn test (unit tests per service)
  - mvn verify (integration tests with Testcontainers — real Postgres + Redis + Kafka)

build:
  - mvn package -DskipTests
  - docker build -t parkease/{service}:{git_sha}
  - docker push to private registry

publish-openapi:
  - start service in docker compose
  - curl /v3/api-docs → upload as artifact
  - trigger parkease-web pipeline (API client regeneration)

deploy-local: (manual trigger)
  - docker compose up -d {service}
```

### 15.2 `parkease-web` Pipeline

```yaml
stages:
  - generate
  - lint
  - test
  - build
  - deploy

generate-api-client:
  - download OpenAPI spec artifact from backend pipeline
  - npx openapi-typescript ... → regenerate schema.d.ts
  - FAIL if TypeScript compilation fails (breaking API change detected)

lint:
  - npx eslint .
  - npx tsc --noEmit

test:
  - npx vitest run (unit tests)
  - npx playwright test (E2E: search → book → pay flow)

build:
  - turbo run build
  - vite build (generates hashed assets)

deploy:
  - sync to local nginx (local preview)
  - manual trigger for staging/production
```

### 15.3 `parkease-shared` Pipeline

```yaml
stages:
  - validate
  - test
  - publish

validate:
  - mvn checkstyle:check
  - enforce semantic version bump in pom.xml

test:
  - mvn test (unit tests for all shared utilities)

publish:
  - mvn deploy (publish to local Nexus or GitHub Packages)
  - create GitLab release
  - trigger Renovate/Dependabot PRs in all consuming service repos
```

### 15.4 `parkease-db-migrations` Pipeline

```yaml
stages:
  - validate
  - test
  - apply

validate:
  - goose validate (syntax check all migration files)
  - check migration file naming convention

test:
  - spin up Postgres container
  - goose up (apply all)
  - goose down (rollback all) — must complete without error

apply-local: (manual trigger)
  - goose up against local Postgres
```

---

## 16. Phase Delivery Plan

### Phase 1 — Core Marketplace MVP (Weeks 1–14)

**Target markets:** Bengaluru, Pune  
**Goal:** Driver can find, book, and pay for parking. Host can list a spot and receive payout.

**Services to build:**
- identity-svc (OTP login, JWT, vehicle management)
- listing-svc (spot CRUD, photos, verification)
- search-svc (PostGIS search, availability, base pricing)
- booking-svc (state machine, Redis SETNX + GiST guard, QR)
- payment-svc (Razorpay UPI, escrow, payout, GST invoice)
- notification-svc (SMS, push, email)
- parkease-shared (JWT, Kafka abstractions, outbox, exceptions)
- parkease-db-migrations (all Phase 1 schemas)
- Spring Cloud Gateway (JWT validation, routing, rate limiting)
- parkease-web driver app (search map, booking flow, payment, history)
- parkease-web admin portal v1 (spot verification, user management)
- parkease-android (search, book, pay, history, QR display)

**Infrastructure (local):** Docker Compose with full stack.

**Milestone:** First real booking end-to-end (driver pays, host receives payout, both get SMS).

### Phase 2 — Growth Features (Weeks 15–26)

**Target markets:** Add Mumbai, Delhi NCR

**Add:**
- Surge pricing engine in search-svc
- Booking extensions in booking-svc
- TDS calculation + Form 16A in payment-svc
- Trust-svc (reviews, disputes)
- KYC + PAN in identity-svc (Aadhaar sandbox)
- ai-svc (Spring AI booking agent, Ollama local)
- Host analytics in analytics-svc (ClickHouse)
- Admin portal v2 (demand heatmaps, revenue dashboard)
- Monthly parking (30-day recurring bookings)

### Phase 3 — Scale + Analytics (Weeks 27–40)

**Target markets:** Hyderabad, Chennai, Kolkata, Ahmedabad

**Add:**
- analytics-svc full build (ClickHouse, Grafana dashboards)
- Fraud scoring in trust-svc
- Wallet / cashback in payment-svc
- Dispute resolution workflow
- B2B accounts (corporate parking bulk booking)
- ai-svc pgvector semantic search

### Phase 4 — Expansion (Weeks 41+)

**Add:**
- parkease-ios (Swift + SwiftUI)
- WhatsApp bot (Twilio or Meta Cloud API)
- ML-based demand pricing model
- Multi-region DR setup

---

## 17. Migration Path to Production Server

The local Docker Compose stack is designed to be drop-in replaceable. Every infrastructure component has a production equivalent that requires only environment variable changes.

| Local Component | Production Equivalent | Change Required |
|---|---|---|
| PostgreSQL (Docker) | AWS RDS Aurora PostgreSQL Multi-AZ | `spring.datasource.url` in secrets |
| Redpanda (Docker) | AWS MSK (Kafka 3.x) | `spring.kafka.bootstrap-servers` in secrets |
| Redis (Docker) | AWS ElastiCache (Valkey) | `spring.data.redis.url` in secrets |
| MinIO (Docker) | AWS S3 | `aws.s3.endpoint` removed (SDK auto-detects) |
| MailHog (Docker) | AWS SES | `spring.mail.host` in secrets |
| Ollama (Docker) | OpenAI API or Anthropic API | `spring.ai.openai.api-key` in secrets |
| Nexus (Docker) | GitHub Packages or AWS CodeArtifact | Maven `distributionManagement` URL |
| Docker Compose network | AWS EKS + VPC | Helm charts in `parkease-infra` |
| Flagsmith local | Flagsmith cloud or AWS AppConfig | Feature flag SDK config |

**Production migration steps:**
1. Provision AWS VPC, EKS cluster, RDS, MSK, ElastiCache via Terraform (`parkease-infra`).
2. Run Goose migrations against production RDS.
3. Push service Docker images to AWS ECR.
4. Deploy via Helm charts + ArgoCD.
5. Update Kubernetes secrets with production credentials (AWS Secrets Manager + External Secrets Operator).
6. Smoke test: run all critical paths (search, book, pay) against production.
7. Enable feature flags per city.

**Zero code changes required for migration.** All environment-specific config is externalized via Spring profiles (`application-production.yml`) and secrets injection.

---

## 18. Security Hardening

### JWT

- Algorithm: RS256. Private key never leaves the identity-svc. Public key distributed to all services and gateway for validation.
- Token TTL: access token 15 minutes. Refresh token 30 days.
- Token payload: `userId`, `roles`, `deviceId`. No PII in payload.

### Webhook Security

- Razorpay webhook: HMAC-SHA256(raw_body, webhook_secret). Constant-time comparison. Reject on mismatch, return 400.
- Never log raw webhook body (may contain payment details).

### API Rate Limiting

- Spring Cloud Gateway: 100 requests/minute per IP (unauthenticated). 300 requests/minute per user JWT. Implemented via Redis token bucket.

### PAN / Aadhaar Encryption

- AES-256-GCM. Key stored in environment variable (local) or AWS KMS (production). Encrypted value stored in DB. Never logged.

### Internal Service Auth

- `/internal/*` endpoints require `X-Service-Token: {service_jwt}` header. Service JWTs are short-lived (5 min), signed with a separate service signing key. Only reachable within Docker network (local) or VPC (production).

### OWASP Compliance

- SQL injection: prevented by Spring Data JPA parameterized queries. Native `@Query` uses `:param` binding, never string concatenation.
- XSS: Spring Security response headers (`X-Content-Type-Options`, `X-Frame-Options`, `Content-Security-Policy`).
- CSRF: disabled for stateless JWT API. Enabled for admin portal if it uses session cookies.

---

## 19. Observability

All observability infrastructure runs locally via Docker Compose.

### Metrics

- `spring-boot-actuator` exposes `/actuator/prometheus` on all services.
- Prometheus scrapes all services every 15 seconds.
- Grafana dashboards pre-built for: booking funnel conversion rate, payment success rate, search p99 latency, Kafka consumer lag per topic.

### Traces

- `spring-boot-starter-actuator` + `micrometer-tracing-bridge-otel` + `opentelemetry-exporter-otlp`.
- All services export traces to local OpenTelemetry Collector → Grafana Tempo.
- Trace IDs propagated via `traceparent` HTTP header through gateway to all services and to Kafka event envelopes.

### Logs

- Logback + `logstash-logback-encoder`. All logs emit as JSON.
- Log every: incoming request (method, path, trace_id, user_id, duration_ms), Kafka event published/consumed (topic, key, trace_id), DB query slow log (> 100ms).
- Never log: JWT content, raw payment webhooks, PAN, Aadhaar numbers, OTPs.

### Health Checks

- `/actuator/health` on all services. Spring Boot auto-configures DB, Redis, and Kafka health indicators.
- Docker Compose `healthcheck` for all service containers.

### SLA Targets (Phase 1)

| Service | Metric | Target |
|---|---|---|
| search-svc | p99 latency | < 300ms |
| booking-svc write | p99 latency | < 500ms |
| payment webhook ACK | p99 latency | < 2s |
| All services | Error rate (5xx) | < 0.1% |
| Kafka consumer lag | notification-svc | < 1000 messages |

---

## 20. Development Workflow

### Starting Work on a Feature

```bash
# 1. Start infrastructure
cd parkease-backend
docker compose -f docker-compose.infra.yml up -d

# 2. Apply any new migrations
cd ../parkease-db-migrations
make migrate-up-all

# 3. Start only the services your feature touches
cd ../parkease-backend/services/booking-svc
./mvnw spring-boot:run -Dspring-boot.run.profiles=local

# 4. Start frontend
cd ../../parkease-web/apps/driver
npm run dev
```

### Running Tests

```bash
# Unit tests for a single service (fast, no Docker needed)
cd services/booking-svc
./mvnw test

# Integration tests (Testcontainers — spins up real Postgres + Redis + Kafka)
./mvnw verify

# All services
cd ../../  # parkease-backend root
./mvnw verify
```

### Testcontainers Setup

Integration tests use `@SpringBootTest` + Testcontainers. Each test class starts isolated containers:
```java
@SpringBootTest
@Testcontainers
class BookingServiceIntegrationTest {
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgis/postgis:16-3.4");
    @Container
    static GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);
    @Container
    static RedpandaContainer kafka = new RedpandaContainer("redpandadata/redpanda:latest");
}
```

### Adding a New Service

1. Create `services/{new-svc}/` directory under `parkease-backend`.
2. Copy `pom.xml` from an existing service, update `<artifactId>`.
3. Add `<module>services/{new-svc}</module>` to parent `pom.xml`.
4. Create `src/main/java/in/parkease/{service}/` package structure.
5. Add `application.yml` with `server.port`, `spring.datasource`, `spring.kafka` config.
6. Create migration files in `parkease-db-migrations/migrations/{service}/`.
7. Add route to Spring Cloud Gateway `application.yml`.
8. Add service container to `docker-compose.yml`.
9. Add GitLab CI job to `parkease-backend/.gitlab-ci.yml`.

### Code Standards

- Google Java Style Guide. Enforced via `checkstyle-maven-plugin`.
- All public methods have Javadoc.
- All controller methods are annotated with `@Operation` (springdoc).
- All DB queries use parameterized bindings. No string concatenation in queries.
- All Kafka consumers implement idempotency check before processing.
- No `System.out.println`. All logging via SLF4J.
- No `@SuppressWarnings` without a comment explaining why.

### Git Branching

```
main            → production-ready. Protected. Requires 1 approval + CI pass.
develop         → integration branch. All feature branches merge here first.
feature/{ticket-id}-{description}   → one branch per feature/ticket
fix/{ticket-id}-{description}       → one branch per bug fix
```

---

*ParkEase India · System Design Blueprint · v3.0*  
*Stack: Java 21 · Spring Boot 3.3 · Spring AI · TypeScript · React · Vite*  
*9 Microservices · 7 DB Schemas · 4 Delivery Phases · Local-first · Server-ready*
