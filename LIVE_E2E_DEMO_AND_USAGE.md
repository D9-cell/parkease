# ParkEase Live E2E Demo And Usage Guide

Generated on May 18, 2026.

## Current Live Test Result

The live browser end-to-end test passed against the currently running local stack.

Validated flow:

- Driver app loaded successfully.
- Search results and vehicle selector rendered.
- A direct booking was created successfully.
- The assistant flow returned a response successfully.
- Admin app loaded successfully.
- Admin dashboard cards and sections rendered successfully.

The automated test command used was:

```bash
cd parkease-web
npm run test:e2e
```

## What Is Running

Local web apps:

- Driver app: `http://localhost:4173`
- Admin app: `http://localhost:4174`

Backend services:

- Identity: `http://localhost:8081`
- Listing: `http://localhost:8082`
- Search: `http://localhost:8083`
- Booking: `http://localhost:8084`
- Payment: `http://localhost:8085`
- Notification: `http://localhost:8086`
- Trust: `http://localhost:8087`
- Analytics: `http://localhost:8088`
- AI: `http://localhost:8089`

Backend runtime profile used by the Docker stack:

- `SPRING_PROFILES_ACTIVE=local`

## How To Start The App Properly

### 1. Start the backend stack

From the infra workspace:

```bash
cd parkease-infra
docker compose up -d
```

This starts:

- Postgres, Redis, Redpanda, MinIO, MailHog, ClickHouse
- Prometheus, Tempo, Grafana, OpenTelemetry Collector
- database migrations
- all ParkEase backend services on ports `8081` to `8089`

### 2. Start the web apps

Install dependencies once:

```bash
cd parkease-web
npm install
```

Build the apps:

```bash
cd parkease-web
npm run build
```

Run preview servers in two terminals:

```bash
cd parkease-web
npm run preview -w @parkease/driver
```

```bash
cd parkease-web
npm run preview -w @parkease/admin
```

Open these URLs in the browser:

- `http://localhost:4173` for the driver app
- `http://localhost:4174` for the admin app

## How To Check Profiles In The App

There is no separate dedicated profile page in the current web apps. Profile data is exposed through the session and identity cards.

### Driver profile

Open `http://localhost:4173`.

In the `Demo identity switcher` panel you can inspect the active demo user profile:

- `Active demo user` dropdown shows seeded demo users.
- The identity card shows:
  - full name
  - phone number
  - roles
  - wallet balance
  - rating
- The `Booking vehicle` dropdown shows all vehicles for the selected user.
- The mini stat pills show:
  - token prefix
  - total vehicles
  - booking count
  - whether host mode is on

How to inspect different user profiles:

1. Open the `Active demo user` dropdown.
2. Select a different seeded user.
3. Watch the identity card update.
4. Check the `Booking vehicle` dropdown to see that user's vehicles.
5. Check `My bookings` to see their booking history.
6. If the selected user has the `HOST` role, check the `Host HQ` section for host metrics.

### Admin or host profile

Open `http://localhost:4174`.

In the `Host or admin identity` panel you can inspect the active host or admin profile:

- `Active admin user` dropdown shows seeded users with `HOST` or `ADMIN` capability.
- The identity card shows:
  - full name
  - phone number
  - wallet balance
  - rating
- The badge on the surface shows the current user roles.

How to inspect different admin or host profiles:

1. Open the `Active admin user` dropdown.
2. Switch between seeded host or admin users.
3. Check the identity card values.
4. Review how the downstream data changes in host inventory, bookings, payments, reviews, disputes, and notifications.

## How To Use The Driver App Properly

Open `http://localhost:4173`.

### Main areas in the driver app

#### 1. Demo identity switcher

Use this panel to choose the active demo user and vehicle before testing any booking flow.

#### 2. Discover seeded parking supply

Use the search form to filter by:

- city
- sub-area
- free-text request
- vehicle type
- max price per hour
- start and end time
- amenities

Click `Search seeded supply` to refresh results.

#### 3. Booking-ready detail

Click any result card to inspect the spot deck. This area shows:

- spot title and description
- host name
- price per hour
- review count and rating
- highlights
- weekly windows
- blocked slots
- current availability

If the spot is available and a valid vehicle is selected, click `Book this spot`.

#### 4. Driver booking timeline

After booking, check the `Driver booking timeline` section.

This section shows:

- spot title
- city and sub-area
- start time
- booking PIN
- locked price
- vehicle number
- status

Available actions may include:

- `Cancel`
- `Check in`
- `Check out`

#### 5. Host HQ

If the active demo user also has a host role, the `Host HQ` section shows:

- active spots
- total bookings
- monthly revenue
- utilization
- owned spot summaries

#### 6. Conversational booking agent

Use the assistant panel to test the AI flow.

Suggested demo prompt:

```text
Find covered parking near my city center for tomorrow morning under Rs 70 per hour
```

What to verify:

- the assistant returns suggested spots
- clicking a suggested spot updates the selected spot deck
- some assistant responses may include a booking summary card

## How To Use The Admin App Properly

Open `http://localhost:4174`.

The admin console is an operational read-heavy dashboard. It is meant for inspecting seeded host and admin data across services.

### Main areas in the admin app

#### 1. Host or admin identity

Use this to switch the active seeded host or admin user.

#### 2. Host dashboard metrics

Shows:

- active spots
- total bookings
- revenue
- utilization

#### 3. Host inventory

Shows host-owned parking spots with:

- title
- access type
- price per hour
- rating

#### 4. Host-side reservations

Shows bookings from the host perspective with:

- spot title
- booking status
- driver name
- booking time

#### 5. Ledger preview

Shows payment details for the first visible booking, including:

- invoice number
- total amount
- host payout
- ledger events

#### 6. Reviews and disputes

Shows:

- review windows
- dispute status
- dispute reason

#### 7. Dispatch previews

Shows generated notification previews with:

- channel
- event type
- template name
- generated time

## Manual Demo Flow To Show Someone Live

Use this sequence for a live demo.

### Driver demo flow

1. Open `http://localhost:4173`.
2. Point out the seeded city, spot, booking, and user counts at the top.
3. In `Active demo user`, switch to a different driver.
4. Show the profile card and vehicle dropdown.
5. Run a search using city, sub-area, and amenities.
6. Click a search result.
7. Show the host details, pricing, and blocked slots.
8. Click `Book this spot`.
9. Scroll to `Driver booking timeline` and show the new booking entry.
10. Open the assistant and send the sample prompt.
11. Show the returned suggested spots.
12. If the current user has host capability, show `Host HQ`.

### Admin demo flow

1. Open `http://localhost:4174`.
2. Switch the active host or admin user.
3. Show the identity card.
4. Walk through `Host dashboard metrics`.
5. Walk through `Host inventory`.
6. Walk through `Host-side reservations`.
7. Walk through `Ledger preview`.
8. Walk through `Reviews and disputes`.
9. Walk through `Dispatch previews`.

## Automated Live Browser Test

The existing browser automation script is:

```text
parkease-web/e2e/live-e2e.mjs
```

It checks:

- driver page loads
- search results render
- vehicle selector is populated
- direct booking works
- assistant response renders
- admin page loads
- admin sections render

Run it with:

```bash
cd parkease-web
npm run test:e2e
```

If the test fails, the script writes a screenshot here:

```text
parkease-web/e2e/artifacts/failure.png
```

## Quick Backend And API Checks

### Check that bootstrap data is live

```bash
curl http://localhost:8083/api/v1/bootstrap
```

### Check service health

```bash
curl http://localhost:8081/actuator/health
curl http://localhost:8082/actuator/health
curl http://localhost:8083/actuator/health
curl http://localhost:8084/actuator/health
curl http://localhost:8085/actuator/health
curl http://localhost:8086/actuator/health
curl http://localhost:8087/actuator/health
curl http://localhost:8088/actuator/health
curl http://localhost:8089/actuator/health
```

### Check a demo login response directly

First fetch bootstrap data and copy a demo user id, then call:

```bash
curl -X POST http://localhost:8081/api/v1/auth/demo-login \
  -H 'Content-Type: application/json' \
  -d '{"userId":"<DEMO_USER_ID>"}'
```

This returns the same session payload used by the web apps, including:

- token
- user profile
- vehicles

## Troubleshooting

### The driver or admin page loads but shows an error banner

Usually this means one or more backend services are not reachable on `8081` to `8089`.

### The search results do not load

Check the search service:

```bash
curl http://localhost:8083/api/v1/bootstrap
```

### Booking fails

Check that:

- a demo user is selected
- a vehicle is selected
- the chosen spot is currently available for the selected time window

### Admin panels are empty

Switch to a host-capable or admin-capable demo user from the dropdown.

### The automated E2E test fails immediately

Check that all of these are up first:

- `http://localhost:4173`
- `http://localhost:4174`
- `http://localhost:8083/api/v1/bootstrap`

## Recommended Daily Use

For normal local work, this is the simplest sequence:

1. Start the backend with Docker Compose.
2. Start the driver preview app.
3. Start the admin preview app.
4. Open both UIs in the browser.
5. Use the identity switchers to inspect profiles and roles.
6. Use the driver app for booking and assistant flows.
7. Use the admin app for host, payment, trust, and notification verification.
8. Run `npm run test:e2e` whenever you want a quick live browser regression check.