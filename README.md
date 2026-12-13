# Stub: event ticket booking

A full-stack ticket booking system for concerts, conferences, sports and theatre. Users register, browse and search upcoming events, book tickets and cancel their bookings. Admins add, edit and delete events and add seats.

Built test-first: every feature started as a failing test, and the git history shows each red → green → refactor step.

![Events page](docs/screenshots/02-events.png)

| | |
|---|---|
| **Backend** | Java 21, Spring Boot 3.5 (Web, Security, Data JPA, Validation), PostgreSQL 16, Flyway |
| **Auth** | JWT (HS256) issued and verified by Spring Security's OAuth2 resource server |
| **Frontend** | React 19, TypeScript, Tailwind CSS 4, React Router, Vite |
| **Tests** | JUnit 5 + MockMvc against a real PostgreSQL; Vitest + Testing Library |
| **Delivery** | Docker (API + nginx), docker-compose, GitHub Actions CI/CD to GHCR |

**Test results:** 138 backend tests (97.5% line, 89.6% branch coverage) and 78 frontend tests, all passing. Full list in the [test report](docs/test-report.md).

> **A note on the backend language.** The kata lists Node/TypeScript, Python or Ruby for the backend. I chose Java + Spring Boot on purpose: it is the stack I know best and the one named first in the job description. That let me spend the time on TDD discipline and design quality rather than on learning a framework. Everything else follows the brief.

---

## Contents

1. [Run it](#run-it)
2. [API](#api)
3. [Business rules and where they are enforced](#business-rules-and-where-they-are-enforced)
4. [Design decisions](#design-decisions)
5. [How it was built (TDD)](#how-it-was-built-tdd)
6. [Project structure](#project-structure)
7. [CI/CD](#cicd)
8. [Screenshots](#screenshots)
9. [My AI usage](#my-ai-usage)

---

## Run it

### Option A: everything in Docker

```bash
cp .env.example .env          # then set real values
docker compose up --build     # http://localhost:3000
```

Sign in with the `ADMIN_EMAIL` / `ADMIN_PASSWORD` from `.env` to manage events, or register a regular account. To load demo events:

```bash
API=http://localhost:3000 ADMIN_EMAIL=... ADMIN_PASSWORD=... scripts/seed-demo.sh
```

### Option B: run backend and frontend locally

Requirements: Java 21, Maven 3.9+, Node 22+, PostgreSQL 16.

```bash
# 1. Database for the app (tests start their own in Docker)
psql -U postgres -c "CREATE USER ticketing WITH PASSWORD 'ticketing';"
psql -U postgres -c "CREATE DATABASE ticketing OWNER ticketing;"
#    or: docker compose up db

# 2. API on :8080 (Flyway creates the schema on start)
cd backend
JWT_SECRET=$(openssl rand -base64 48) ADMIN_EMAIL=admin@example.com ADMIN_PASSWORD=admin-pass-123 mvn spring-boot:run

# 3. Web app on :5173 (proxies /api to :8080)
cd frontend
npm ci
npm run dev
```

| Variable | Default | Purpose |
|---|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | `jdbc:postgresql://localhost:5432/ticketing`, `ticketing`, `ticketing` | Database connection |
| `JWT_SECRET` | **none: required** | Token signing key, at least 32 characters. The app refuses to start without it, so production can never run with a known dev key. |
| `JWT_TTL` | `PT2H` | Token lifetime |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | empty | The admin account created on startup (registration only ever creates regular users) |

### Run the tests

```bash
cd backend && mvn verify       # needs Docker running; coverage in target/site/jacoco
cd frontend && npm test        # or: npm run coverage
```

The backend tests start their own PostgreSQL 16 in Docker (Testcontainers), so no database setup is needed. To use an existing database instead, set `TEST_DB_URL`, `TEST_DB_USERNAME` and `TEST_DB_PASSWORD`.

---

## API

All endpoints except register and login need `Authorization: Bearer <token>`.

| Method | Path | Who | Notes |
|---|---|---|---|
| POST | `/api/auth/register` | anyone | `{name, email, password}` → `201 {token, expiresAt, user}` |
| POST | `/api/auth/login` | anyone | `{email, password}` → `200 {token, expiresAt, user}` |
| GET | `/api/events` | signed in | Upcoming events, soonest first, one page at a time: `?page=0&size=20` (size 1–100) → `{items, page, size, totalItems, totalPages}` |
| GET | `/api/events/search` | signed in | Query: `name`, `venue` (partial, case-insensitive), `category`, `from`, `to` (dates such as `2027-01-10`, matched to the date at each event's venue), `minPrice`, `maxPrice`, plus `page`/`size`. All optional and combined with AND; ranges include both ends. Paged like the list. |
| POST | `/api/events` | admin | `{code, name, venue, category, localStartsAt, timeZone, ticketPrice, seatsAvailable}`, where `localStartsAt` is venue wall-clock time (`2027-01-10T19:30`) and `timeZone` an IANA region (`Asia/Kolkata`). Responses add `startsAt` (the exact UTC moment), `timeZone` and `localStartsAt`. |
| PUT | `/api/events/{id}` | admin | Same fields minus `seatsAvailable` |
| DELETE | `/api/events/{id}` | admin | `204`; `409` while the event has confirmed bookings |
| POST | `/api/events/{id}/add-seats` | admin | `{seats}`; optional `Idempotency-Key` header (see below) |
| POST | `/api/events/{id}/book` | signed in | `{tickets}` → `201` booking; optional `Idempotency-Key` header (see below) |
| GET | `/api/bookings/me` | signed in | Own bookings, newest first, each with a `cancellable` flag |
| POST | `/api/bookings/{id}/cancel` | booking owner | → updated booking |
| GET | `/actuator/health` | anyone | Liveness/readiness for orchestrators |
| GET | `/v3/api-docs`, `/swagger-ui.html` | anyone (API port only) | The OpenAPI contract and a browsable UI. The committed copy is `api/openapi.json`. |

Every error has the same [RFC 7807](https://www.rfc-editor.org/rfc/rfc7807) shape:

```json
{ "status": 409, "title": "Conflict", "detail": "Only 3 seats are available" }
{ "status": 400, "title": "Bad Request", "detail": "Some fields are invalid", "errors": { "code": "must be 3-20 letters, digits or dashes" } }
```

`400` invalid input · `401` not signed in / bad credentials · `403` not allowed · `404` not found · `409` conflicts with current state · `422` idempotency key reused for different details · `429` + `Retry-After` after 5 failed sign-ins (see Security) · `503` + `Retry-After` when an event is too busy to lock in time.

**Safe retries.** Booking and add-seats accept an `Idempotency-Key: <uuid>` header. Send the same key on every attempt of one action. If the first attempt already succeeded (say the response was lost on a flaky connection), the retry gets the original result back with `Idempotent-Replayed: true` and nothing is done twice. Reusing a key for different details is `422`. Keys are scoped per user. The header is optional, so plain API clients keep working; the web app always sends it.

---

## Business rules and where they are enforced

| Rule | Enforced in | Proved by |
|---|---|---|
| Event codes are unique (case-insensitive), on create and update | `EventService` check + DB `UNIQUE` (catches races) | `EventManagementTest` |
| Tickets: whole number ≥ 1, not more than seats left; seats unchanged on failure | Bean Validation + Jackson refusing `2.5` and `"2"` + `Event.reserveSeats` | `BookingTicketsTest`, `EventTest` |
| Past (started) events can't be booked | `Event.reserveSeats` | `EventTest`, `BookingTicketsTest` |
| Booking stores user, event, tickets, total at booking-time price, time, status | `Booking.confirm` | `BookingTest`, `BookingTicketsTest` (price changed afterwards) |
| Only the owner cancels, only before start, never twice; tickets go back | `Booking.cancel` | `BookingTest`, `CancelBookingTest` |
| No overselling under concurrency | Event row lock (`SELECT … FOR UPDATE`) | `ConcurrentBookingTest`: 20 users, 5 seats, exactly 5 succeed |
| A double cancel returns tickets once | Same event lock | `CancelBookingTest` |
| Event times are venue times | `localStartsAt` + `timeZone` converted with `java.time`; `@ValidVenueTime` / `@RegionTimeZone` | `EventTimeZoneTest` |
| A retried booking (lost response) never books twice | `Idempotency-Key`, checked after the event lock, plus a unique index on (user, key) | `IdempotentBookingTest`, incl. 10 simultaneous retries |
| A retried add-seats never adds twice; every addition is audited | `seat_additions` table with the same pattern | `IdempotentAddSeatsTest` |
| Admin-only actions | `@PreAuthorize("hasRole('ADMIN')")` | 403/401 scenarios in each admin test |
| Database as last line of defence | `CHECK (seats_available >= 0)`, `CHECK (tickets >= 1)`, etc. | Flyway migrations |

Rules the brief left open, decided explicitly:

- **Deleting a booked event** is refused while confirmed bookings exist, so nobody silently loses a paid booking.
- **PUT doesn't change seats.** Seats move only through add-seats and bookings, so an edit can never undo a booking.
- **Seat ceiling** of 1,000,000 per event keeps seat arithmetic away from integer overflow.

---

## Design decisions

**Concurrency: one lock, one order.** Every change to an event (book, cancel, add seats, edit, delete) first takes that event's row lock, so changes to the same event happen one after another. Different events never block each other. Cancel looks up the booking's event id, locks the event, then reads the booking, so the read is always fresh. Because the lock order is always *event → booking*, deadlocks can't happen. Alternatives considered:

- A conditional `UPDATE … WHERE seats >= n` is faster but moves the business rules into SQL.
- Optimistic `@Version` turns contention into client retries.

The lock keeps the rules in plain, unit-tested Java.

**Waiting is bounded.** A stuck transaction must not make requests pile up. `SET LOCAL lock_timeout = '2s'` caps the wait, and a timeout becomes `503` with `Retry-After`. The standard JPA lock-timeout hint was tried first: Hibernate's PostgreSQL dialect silently ignores it, which the test caught (see commit `66f6aa3` → `f07eab2`).

**Idempotency: the key is checked after the lock.** A retry that races its own original waits on the same event lock, then finds the committed booking and replays it. Checking the key before the lock would let both attempts miss each other; the unique index would then reject the retry as "different details". The 10-simultaneous-retries test catches exactly that, and was confirmed to fail when the order was swapped. The partial unique index on `(user_id, idempotency_key)` still guards the one case the lock can't serialise: a single key reused for two different events.

**Rules live in the domain.** `Event.reserveSeats`, `Booking.confirm` and `Booking.cancel` hold the rules and are unit-tested without Spring. Services coordinate transactions and repositories. Controllers only translate HTTP.

**Time is injected.** A single `Clock` bean decides "now" for upcoming events, booking, cancelling and token expiry. The frontend refreshes its own "now" every 30 seconds, so a Book button turns into "Already started" on an open page.

**Money is exact.** `BigDecimal` / `NUMERIC(10,2)`, never floating point.

**Event times are venue times.** An event starts at a wall-clock time at its venue, and that announced time is the source of truth: `local_starts_at` plus the venue's IANA zone (`time_zone`). The exact moment (`starts_at`, `TIMESTAMPTZ` in UTC) is derived from them. It is still stored, because "upcoming", the booking cut-off and sorting need it. Every screen shows the venue's clock with its zone ("7:30 pm IST"), wherever the viewer or the admin is.

- **Rule changes:** governments change time-zone rules (a country drops daylight saving), and Java ships the new rules with a JDK update, which means a restart. So at start-up `VenueTimeRealigner` recomputes the moment of every upcoming event from its venue time. The announced 7:30 pm stays 7:30 pm; only the derived moment moves. Normally nothing changes.
- **No hidden conversions:** a `hibernate.jdbc.time_zone` setting was silently shifting wall-clock times through the JVM's zone. It was found and removed, and the test suite now runs with the JVM in an unusual zone (Pacific/Chatham, UTC+12:45) so any such shift fails on every machine, including UTC CI runners.

- **Input:** admins type venue time and pick the venue's zone, and the server converts it with `java.time`. Browsers do no conversion, so an admin abroad can't shift a show by their own offset.
- **Real regions only:** zones must be IANA regions. Fixed offsets (`+05:30`) and abbreviations (`IST`) are refused, because they can't follow daylight saving or are ambiguous.
- **Daylight saving:** a time that the clocks skip (01:30 on the UK's spring-forward night) is rejected. A repeated hour uses the earlier moment.
- **"In the past" is judged at the venue,** against the injected `Clock`. `@Future` on a local time would use the server's zone instead.
- **Strict parsing:** a venue time sent with `Z` or an offset is refused instead of being silently truncated.
- **Date search** compares the stored venue time against whole days, so a 1:00 am show is found under the date on its ticket.

**Lists are paged and text search is indexed.** Lists and search return one page (20 by default, 100 at most), sorted by start time then id, so pages never repeat or skip events that share a start time. "Name/venue contains" uses `LIKE '%text%'`, which an ordinary index can't serve, so V9 adds `pg_trgm` GIN indexes on `lower(name)` and `lower(venue)`. A test checks that PostgreSQL's query plan actually uses them.

**One contract for backend and frontend.** springdoc generates the OpenAPI spec from the code. `OpenApiContractTest` fails if it differs from the committed `api/openapi.json`, and the frontend's TypeScript types are generated from that file (`npm run gen:api`). CI regenerates them and fails on any difference. A field renamed on one side can't go unnoticed on the other.

**Security details:**
- BCrypt hashing; passwords are capped at 72 characters, BCrypt's real limit.
- **Tokens name their issuer and audience** (`iss: ticketing-api`, `aud: ticketing-web`). The decoder checks both, along with the signature and expiry, so a token signed with the same key for another purpose is refused.
- **Sign-in throttling:** 5 failed sign-ins for one email from one address within 15 minutes block that pair with `429` + `Retry-After`, even for the right password, so the limit doesn't leak a correct guess.
  - It's keyed by email *and* address, so an attacker can't lock the owner out from elsewhere.
  - Unknown emails behave the same, so the limit doesn't reveal which emails exist.
  - The count lives in PostgreSQL, so it holds across several API instances.
  - nginx sets `X-Forwarded-For` to the address it actually sees. Running the stack in Docker showed that *appending* to the header let clients forge their address and dodge the limit.
- **Tabs stay in step:** signing out in one tab signs out the others at once (the browser's `storage` event).
- Login gives the same message, and similar timing, for unknown emails and wrong passwords, so accounts can't be enumerated.
- A `role` field sent to `/register` is ignored, so nobody can self-promote.
- **CSRF:** protection is off on purpose. The JWT travels in an `Authorization` header that the app's code adds itself, never in a cookie, so a malicious site can't make the browser send it. The trade-off is that a token in `localStorage` is readable by any script on the page, so XSS is the risk to close: React escapes all output, nothing inserts raw HTML, there are no third-party scripts (fonts are bundled), tokens expire after 2 hours, and nginx sends a strict **Content-Security-Policy** that only allows the app's own scripts, styles, fonts and API. Moving the token to an HttpOnly cookie would bring CSRF back, and would then need `SameSite=Strict` plus a CSRF token.

**SOLID, concretely:**
- *Single responsibility:* controller, service and domain each do one job.
- *Open/closed:* new failure types extend `ApiException` without touching the handler.
- *Interface segregation:* event locking is its own small repository fragment.
- *Dependency inversion:* the frontend's `createApi()` receives `fetch`, the token source and the 401 handler, so it is tested with no global mocks.
- Package dependencies go one way (`booking → event`). The one cross-feature query is native SQL to avoid a package cycle. `ArchitectureTest` (ArchUnit) enforces this and the layering rules on every build.

**Deliberately left out** (not required; listed so the trade-off is visible):
- Refresh tokens and server-side revocation: 2-hour tokens, and the UI signs out on `401`. Short access tokens plus a revocable refresh token in an HttpOnly cookie would be the next step.
- General rate limiting (beyond sign-in): belongs in the gateway.
- Paging "My bookings": it's per user and small.
- Admin views of past events.

---

## How it was built (TDD)

The history has 77 commits: **29 RED → 29 GREEN, 5 REFACTOR**, plus scaffold, a UI polish pass, delivery, tooling (Testcontainers, ArchUnit), two fixes found by running the real stack, demo data, one commit of regression tests, and docs.

```bash
git log --oneline --reverse          # the whole journey
git log --oneline --grep='\[RED\]'   # every failing-test commit
```

- Each `[RED]` commit adds tests only, and its message records the actual failing run (e.g. *"4 tests, 3 failures (403…), 1 error (no users table)"*).
- Each `[GREEN]` commit makes them pass and records the passing run.
- `[REFACTOR]` commits change structure with all tests passing.

Tests are written as **scenarios** in plain language (`@DisplayName("Feature: a user cancels a booking")`, methods such as `a_booking_cannot_be_cancelled_twice`), so the test report reads as a specification.

Places where a test changed the design, all recorded in the commit messages:

- `Event.book()` would have created a package cycle, so it became `Event.reserveSeats()` + `Booking.confirm()`.
- Both concurrency tests were checked by temporarily removing the lock: the race test then lets more than 5 bookings through, and the double-cancel test failed 3 out of 3 runs.
- The lock-timeout test first hung the build (a thread blocked in a JDBC read can't be interrupted) and was rewritten to fail cleanly.
- A frontend empty-state test encoded wrong copy and was split into two scenarios.
- A review after the first version found that a retried booking could book twice. Idempotency keys were added test-first (`97ec48e` onwards). The frontend cycle also caught that `crypto.randomUUID()` doesn't exist on plain-http pages, so keys now have a fallback.
- Venue time zones were added test-first after a review found that the admin's browser converted typed times using the *admin's* zone. Two follow-up findings came from tests: the first date-search query compared a timestamp with a date and lost 1:00 am shows; and Jackson's lenient parsing silently truncated a `Z`-marked time.
- After the main work, a review listed edge cases that worked but weren't proven: daylight-saving "fall back", editing into the past, retrying after a cancellation, open-ended date ranges, bad tokens, and older browsers. They were added as regression tests in one commit, labelled as such because they passed on the first run rather than being red first. The token tests include a valid control token, so each refusal is for the stated reason.
- A design review led to a further round: Testcontainers, ArchUnit rules, issuer/audience checks, sign-in throttling, venue time as the source of truth, paging with indexed search, an OpenAPI contract with generated frontend types, request cancellation, and sign-out across tabs. Two real bugs surfaced while verifying it:
  - Applying the new migration to a database with existing events showed that Hibernate was shifting wall-clock times through the JVM's zone. A red test reproduced it, and the suite now runs in an odd zone.
  - Running the real Docker stack showed that a forged `X-Forwarded-For` header bypassed the sign-in throttle; fixed in nginx.
  The ArchUnit rules were shown to bite by introducing a deliberate violation.
- A real nginx check showed the security headers never reached the app pages: nginx drops inherited `add_header` lines in any block that sets its own. They are now included per location, together with the CSP.

---

## Project structure

```
backend/
  src/main/java/com/pratham/ticketing/
    auth/        register, login, JWT issuing, admin bootstrap
    event/       Event aggregate, search specifications, row locking
    booking/     Booking aggregate, book / list / cancel
    common/      ApiException family + one RFC 7807 handler
    config/      security, JWT, clock and OpenAPI configuration
  src/main/resources/db/migration/   V1 users, V2 events, V3 bookings,
                                     V4 booking idempotency key, V5 seat additions (audit + key),
                                     V6 venue time zone, V7 login failures,
                                     V8 venue time as source of truth, V9 trigram search indexes
  src/test/java/...                  scenario tests (same packages), ArchitectureTest,
                                     OpenApiContractTest, support/ (Testcontainers, fixtures)
api/openapi.json   the API contract (generated from the code, checked by a test)
frontend/
  src/api/         typed client; schema.ts generated from api/openapi.json
  src/auth/        session storage and auth/API context
  src/components/  EventTicket, BookingDialog, BookingRow, forms, dialogs, guards
  src/pages/       Login, Register, Events, My bookings, Admin
  src/lib/         booking rules, formatting, hooks
docs/              test report and screenshots
scripts/           demo data
```

---

## CI/CD

`.github/workflows/ci.yml` runs on every push and pull request:

1. **Backend:** `mvn verify`, with PostgreSQL 16 started by Testcontainers exactly as on a developer machine; test and coverage reports uploaded as artifacts.
2. **Frontend:** `npm ci`, regenerate the API types and fail if they differ from the committed ones, typecheck, tests with coverage, production build.
3. **Images:** both Docker images are built. On `main`, and only after jobs 1 and 2 pass, they are pushed to GitHub Container Registry tagged `latest` and the commit SHA.

**Checked with Docker:** the stack was run with `docker compose` using the runtime stages of both Dockerfiles, the real compose file and a generated `.env`. That covered:
- the database migrating to V9;
- the API healthy and running as a non-root user;
- paging and booking through nginx;
- sign-out across tabs, with no CSP violations;
- the sign-in throttle holding against forged headers.

The images' build stages (Maven and npm inside Docker) run in CI.

Runtime resilience:
- graceful shutdown;
- readiness and liveness probes with Docker healthchecks;
- containers restart on failure and start in dependency order;
- non-root API container with the heap sized from the container limit;
- bounded DB connection and lock waits;
- nginx serves the frontend and proxies `/api`, so the browser sees one origin and needs no CORS;
- CSP and other security headers on every app route, verified in a real browser;
- booking and add-seats are safe to retry (idempotency keys).

---

## Screenshots

| | |
|---|---|
| ![Sign in](docs/screenshots/01-sign-in.png) | ![Booking dialog](docs/screenshots/03-booking-dialog.png) |
| Sign in | Choosing tickets: the total updates live |
| ![Search](docs/screenshots/04-search-after-booking.png) | ![My bookings](docs/screenshots/05-my-bookings.png) |
| Search by venue, after a booking | My bookings: a cancelled and an active booking |
| ![Admin](docs/screenshots/07-admin.png) | ![Duplicate code](docs/screenshots/08-admin-duplicate-code.png) |
| Admin: manage events | Admin: a duplicate event code is refused |

<img src="docs/screenshots/06-events-mobile.png" alt="Events on a phone" width="260">

---

## My AI usage

**Tool:** Claude (Anthropic), model Claude Opus 5.5, in the Claude app with its code-execution workspace. Every commit made with it carries a `Co-Authored-By: Claude` trailer. The full, unedited session is in [`prompts/`](prompts/).

**How I used it:**

- **Reading the brief:** I shared the assessment and job description PDFs and set the constraints: TDD, scenario-based tests, SOLID, nothing beyond the brief, production-grade delivery. It pointed out that Java isn't on the kata's tech list before writing any code. I chose Java anyway, for the reasons given at the top.
- **Pair-programming the TDD cycles:** for each feature it drafted the failing scenarios first, ran them to show the failure, committed them as `[RED]`, then wrote the implementation and committed `[GREEN]` with the real test output.
- **Design trade-offs:** we compared locking strategies (row lock, conditional update, optimistic versioning), the lock-timeout approach, and the package structure. The reasoning is recorded in the commit messages and the design section above.
- **Verification:** it checked the concurrency tests by temporarily removing the locks, ran the full stack in a headless browser to take the screenshots, and fixed the layout problems they showed.


## Reflection & Lessons Learned

Building and deploying this full-stack event management and ticketing system bridged the gap between local containerized development and live cloud production:

* **Environment-Driven Configuration:** Separating local Docker Compose setups from production cloud hosting highlighted the importance of clean environment variable mapping—such as converting PostgreSQL connection strings into explicit JDBC parameters (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`) and keeping secrets externalized.
* **Reverse-Proxy & Same-Origin Routing:** Using relative `/api/*` paths in the React/Vite frontend allowed both local Nginx containers and Render Static Site rewrite rules to route traffic seamlessly without hardcoding backend URLs or introducing cross-origin (CORS) friction.
* **End-to-End Debugging Across Tiers:** Troubleshooting live deployment issues—from cold-start container spin-ups to inspecting HTTP status codes and payloads across the network boundary—reinforced how to trace failures systematically between the client, proxy layer, Spring Boot API, and PostgreSQL database.
