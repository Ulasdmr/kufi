# Kufi — Barber & Salon Appointment Platform

> Graduation Project | Altınbaş University, Software Engineering | 2026–2027
> Student: Ulaş Demir | Student ID: 210513252
> Repository: https://github.com/Ulasdmr/kufi
> Current development branch: `week8-development` (push/remote verification still required)

## Project Overview
Kufi helps customers discover salons, compare services and staff, choose available appointment times and manage bookings. A separate BARBER dashboard enables shop owners to manage their own shop, service and staff information. Week 8 UI V2 is a **responsive browser client** served by the existing Spring Boot process; it is not a React/mobile application.

## Problem
Local bookings are frequently coordinated through calls or messaging. Kufi centralizes a salon catalog and appointment workflow with backend conflict checks, while separating `CUSTOMER` and `BARBER` roles.

## Objectives and main features
- Registration followed by **separate login** with bearer JWT; BCrypt password hashing.
- Public salon discovery by name (partial case-insensitive search) and district.
- Salon details, service prices/durations and staff directory.
- 15-minute-grid available starting times for a chosen date, service and staff member.
- Customer booking, owned-appointment rescheduling/cancellation, and review submission **after the booking's end time**.
- Owner-only shop listing (`GET /api/v1/shops/mine`), shop/service creation, staff creation and updates.
- Server-side prevention of same-staff overlapping appointments; different staff in the same shop may book the same time.

## Architecture
The project is a Java Spring Boot monolith with Spring MVC controllers, a dedicated appointment service, Spring Data JPA and PostgreSQL 16 in Docker. H2 is used for automated Java tests. Static assets are served from `src/main/resources/static/`.

![Week 8 architecture](docs/week-08/architecture/kufi-code-architecture-v2.png)

Flow diagram: [Booking lifecycle](docs/week-08/architecture/kufi-booking-flow-v2.png).

## Technology stack
Java 17 compilation target; Spring Boot 3.5.5; Maven; Spring Security + JWT; Hibernate/JPA; PostgreSQL 16; H2 for tests; vanilla HTML/CSS/JavaScript; Python 3 standard library for HTTP smoke checks. The student's verification machine used Java 24.0.2 and Docker Desktop on macOS Apple Silicon.

## Installation and configuration
```bash
# From project root
cp -n .env.example .env
# Edit .env privately. Set DB_PASSWORD and a random JWT_SECRET of at least 32 UTF-8 bytes.
# In the demonstrated Mac environment DB_URL uses localhost:5433.
docker compose config --quiet
docker compose up -d postgres
docker compose ps
```

Expected Docker mapping in the checked-in Compose configuration: **host port 5433 → PostgreSQL container port 5432**. Never commit `.env`, database dumps, or real credentials. Week 8 locally adds staff/review tables and an optional appointment staff relation; back up existing PostgreSQL data before first start with this schema. `ddl-auto=update` is for the local MVP only, **not** a production migration method.

## Run the application
```bash
set -a
source .env
set +a
mvn spring-boot:run
```
Open http://localhost:8080 in your browser. On the welcome page select **Create account**, register a CUSTOMER or BARBER account, then **Sign in** on the separate login screen.

### Customer usage
Discover → choose salon → select service and staff → select date and available slot → confirm. Use **My bookings** to change/cancel bookings or review a completed booking.

### Owner usage
Sign in as BARBER → dashboard → create/manage your own shops → add services and staff. `GET /api/v1/shops/mine` is role restricted and owner scoped.

## Running tests
```bash
mvn --batch-mode --no-transfer-progress clean verify
# In another shell with API running on port 8080:
python3 scripts/week8_feature_smoke.py --base-url http://localhost:8080
```

**Observed results (30 Nov 2026):** After the Professional UI V2 update, student-confirmed JUnit suite **27 run, 0 failures, 0 errors, 0 skipped; BUILD SUCCESS**. Before the final V2 UI patch, the Week 8 PostgreSQL HTTP smoke script reported **20 PASS, 0 FAIL**; this 20-case test has **not yet been demonstrated again after V2**. Week 7 separately recorded 14/14 HTTP scenarios, 13/13 clean-checkout JUnit and a `[201,409]` concurrent booking case. See [evidence boundaries](docs/week-08/EVIDENCE_AND_VERIFICATION.md).

## UI previews (illustrative, not live application screenshots)
These images were generated against **example/mock salon data** to communicate the intended design. They do **not** substitute for instructor-requested screenshots captured from the student's running browser.

| Page | Preview |
|---|---|
| Welcome | [Opening screen](docs/week-08/visual-previews/kufi-ui-preview-home.png) |
| Discover | [Salon search](docs/week-08/visual-previews/kufi-ui-preview-discover.png) |
| Salon details | [Booking flow](docs/week-08/visual-previews/kufi-ui-preview-salon.png) |
| Bookings | [My appointments](docs/week-08/visual-previews/kufi-ui-preview-bookings.png) |
| Owner | [Shop management](docs/week-08/visual-previews/kufi-ui-preview-owner.png) |
| Mobile | [Responsive view](docs/week-08/visual-previews/kufi-ui-preview-mobile.png) |

## Repository structure
```text
src/main/java/com/kufi/backend/   # auth, shop, staff, appointment, review, security
src/main/resources/static/        # UI V2 (index.html, styles.css, app.js)
src/test/java/                    # 27 Java tests across domain and MockMvc
scripts/                          # HTTP smoke checks and optional benchmark
docs/week-08/                     # cumulative report, diagrams, preview images, evidence notes
evidence/week-07/                 # recorded Week 7 HTTP/concurrency logs
evidence/week-08/                 # local Week 8 logs; only commit sanitized outputs
```

## Known limitations
No online payments, reminders, production deployment, or verified 50-worker p95 load target. Available slots use shared shop opening hours, not individual shifts/leave/breaks. A review is eligible once the booked end time passes; actual in-person service completion is not independently verified. Local `ddl-auto=update`, JWT/browser session management and full security hardening are not production-ready. The UI previews are illustrative; final live screenshots remain outstanding if requested by the supervisor.

## Future improvements / Week 9
Capture **real** browser screens, rehearse full owner/customer workflows, rerun the 20-case PostgreSQL smoke suite after V2, audit credential and Git history, conduct real load tests, complete versioned migrations and update the near-final Week 8 report with only verified additions.

## Authors and references
Ulaş Demir — course project. Technical references: [Spring Boot](https://docs.spring.io/spring-boot/3.5/), [PostgreSQL 16](https://www.postgresql.org/docs/16/), [JUnit 5](https://junit.org/junit5/docs/current/user-guide/), [JWT RFC 7519](https://www.rfc-editor.org/rfc/rfc7519). Also see the project’s Week 1–8 course documents and `docs/week-08/report/`.
