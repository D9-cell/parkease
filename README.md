# ParkEase India

ParkEase is a local-first parking marketplace for Indian metro cities, implemented from the system blueprint in [parkease-design.md](/home/deepon-das/parkease/parkease-design.md). This workspace now follows the design-aligned multi-repo structure: split Spring Boot services, a shared Java library, Goose SQL migrations, an infra stack for local containers, and a Turborepo web workspace with separate driver and admin apps.

## Repository Layout

```text
parkease/
├── parkease-backend/         Multi-module Maven backend with 8 services + seed module
├── parkease-shared/          Shared Java library for auth, DTOs, outbox, and observability
├── parkease-db-migrations/   Goose SQL migrations and migration tooling
├── parkease-infra/           Docker Compose and observability configuration
├── parkease-web/             Turborepo web workspace with driver/admin apps and shared packages
└── parkease-design.md        Architecture blueprint
```

## What Is Implemented

- `parkease-backend` contains the design-sliced local service estate: `identity-svc`, `listing-svc`, `search-svc`, `booking-svc`, `payment-svc`, `notification-svc`, `trust-svc`, `analytics-svc`, and `ai-svc`
- `parkease-shared` provides the common DTO, auth, exception, outbox, and tracing surfaces referenced by the service modules
- `parkease-backend/seed` keeps the deterministic large demo dataset and reusable marketplace orchestration used by the services in local mode
- `parkease-web/apps/driver` implements the end-user driver experience against service-specific ports
- `parkease-web/apps/admin` implements the host and admin operations console against listing, booking, payment, trust, analytics, and notification slices
- `parkease-web/packages/api-client`, `packages/ui`, and `packages/utils` provide workspace-shared client code and UI primitives
- `parkease-db-migrations` includes per-schema Goose migrations for `identity`, `listing`, `booking`, `payment`, `notification`, and `trust`
- `parkease-infra` includes infrastructure-only and full-stack Docker Compose definitions plus Prometheus, Grafana, Tempo, and OpenTelemetry Collector configuration

## Seed Data

The local seed module boots a deterministic large dataset intended for realistic product flows.

- 6 metro regions: Bengaluru, Pune, Mumbai, Delhi NCR, Hyderabad, Chennai
- 72 seeded sub-areas
- 90+ users across driver, host, and admin roles
- 250+ parking spots
- 600+ historical and upcoming bookings
- host metrics, payment previews, reviews, disputes, notification previews, and AI booking interactions derived from the same seeded marketplace graph

## Service Map

| Service | Port | Responsibility |
|---|---:|---|
| `identity-svc` | 8081 | demo auth/session, user profile, vehicles |
| `listing-svc` | 8082 | spot inventory, host listings, spot details |
| `search-svc` | 8083 | bootstrap, search, availability search entry points |
| `booking-svc` | 8084 | booking creation and lifecycle |
| `payment-svc` | 8085 | payment summaries and ledger previews |
| `notification-svc` | 8086 | internal notification previews |
| `trust-svc` | 8087 | reviews and disputes |
| `analytics-svc` | 8088 | host analytics and metrics |
| `ai-svc` | 8089 | conversational booking assistant |

## Web Workspace

`parkease-web` is structured as a Turborepo-style npm workspace.

- `apps/driver`: driver booking UI
- `apps/admin`: host/admin operations console
- `packages/api-client`: shared service fetch client and shared DTO exports
- `packages/ui`: shared UI primitives
- `packages/utils`: shared date/error helpers

The driver app uses split service routing instead of a single backend base URL. The admin app uses the same service routing model to inspect listings, bookings, payments, trust, analytics, and notifications.

## Local Development

### Backend validation

```bash
cd parkease-backend
mvn -q test
```

### Web validation

```bash
cd parkease-web
npm install
npm run build
```

### Infrastructure only

```bash
cd parkease-infra
docker compose -f docker-compose.infra.yml up -d
```

### Migrations

```bash
cd parkease-db-migrations
make migrate-up-all
make status-all
```

`goose.env.local` is set up for host-based local Postgres access. The full-stack compose file overrides the migration connection string to the Compose `postgres` service automatically.

### Full local stack

```bash
cd parkease-infra
docker compose up -d
```

This stack brings up:

- Postgres 16 + PostGIS
- Redis 7
- Redpanda
- MinIO
- MailHog
- ClickHouse
- Tempo
- OpenTelemetry Collector
- Prometheus
- Grafana
- Nexus
- one-shot Goose migrations
- all Spring Boot services on ports `8081` to `8089`

## Observability

All Spring Boot services expose `/actuator/health`, `/actuator/info`, and `/actuator/prometheus`.

- Prometheus config: [parkease-infra/prometheus/prometheus.yml](/home/deepon-das/parkease/parkease-infra/prometheus/prometheus.yml)
- OpenTelemetry Collector config: [parkease-infra/otel-collector/config.yaml](/home/deepon-das/parkease/parkease-infra/otel-collector/config.yaml)
- Tempo config: [parkease-infra/tempo/tempo.yaml](/home/deepon-das/parkease/parkease-infra/tempo/tempo.yaml)
- Grafana datasources: [parkease-infra/grafana/provisioning/datasources/datasources.yml](/home/deepon-das/parkease/parkease-infra/grafana/provisioning/datasources/datasources.yml)

## Database Migrations

The migration repo mirrors the design blueprint and keeps schemas split by bounded context.

- `migrations/identity`
- `migrations/listing`
- `migrations/booking`
- `migrations/payment`
- `migrations/notification`
- `migrations/trust`

The booking schema includes the GiST-based overlap guard expected by the design, and the listing schema includes PostGIS-backed `GEOGRAPHY(POINT, 4326)` storage for spot search.

## Current Alignment Notes

This workspace now matches the blueprint structurally: split services, split schemas, split web apps, shared libraries, migration tooling, and local observability infrastructure are all present. The service implementations remain local-first and seed-driven so the project stays runnable without external cloud dependencies.

## Reference

- Blueprint: [parkease-design.md](/home/deepon-das/parkease/parkease-design.md)