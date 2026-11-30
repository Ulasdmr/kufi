# Kufi — Barber & Salon Discovery and Appointment API

**Academic project:** Altınbaş University · Software Engineering · 2026–2027  
**Weeks 6–7 focus:** Testing & Validation (Stage 4) and Reproducibility (Stage 5)  
**Author:** Ulaş Demir · Student ID 210513252  
**Original repository:** https://github.com/Ulasdmr/kufi

> **Week 7 verified status (30 Nov 2026):** The `week7-integration` branch was pushed to GitHub; verified evidence commit `73e9360`. The original checkout ran against Docker PostgreSQL 16.16 and passed 14/14 HTTP integration checks plus a two-request concurrency test. A fresh Git checkout of that commit built with `mvn clean verify` and passed 13/13 H2-backed JUnit tests on the same Mac. This is not an independent peer or clean-machine verification. Final updated report files require a subsequent commit/push.

## Project overview
Kufi connects customers with local barber shops and salons, shows service prices/durations and supports appointment booking without overlapping reservations within a shop. The backend is a modular Spring Boot REST API using PostgreSQL for development and H2 for automated tests.

## Scope and implemented baseline
- Register and log in as `CUSTOMER` or `BARBER`, with BCrypt password hashes and bearer JWT.
- BARBER accounts can create shop profiles and service menus.
- Public visitors can browse shops and filter by district, view offered services.
- CUSTOMER accounts can create appointments; the backend computes the end time from service duration.
- Requests outside opening hours or overlapping an active appointment return HTTP 400/409 respectively.
- Customers and shop owners can cancel their appointments; cancelled slots become available again.
- **Week 6 testing:** pure-Java booking time smoke checks, JUnit domain tests, Spring MockMvc API tests, and an H2-backed concurrent booking test.

## Current limitations
No browser/mobile UI, staff-level scheduling, automatic public slot listing, user reviews, notifications, online payments, production database migrations or production deployment. A single shop is modelled as one booking resource. H2 cannot fully substitute for PostgreSQL concurrency testing. The completed Week 7 verification used real PostgreSQL for REST/concurrency tests and H2 for JUnit from a fresh Git checkout on the same Mac; no peer verification has yet occurred.

## Prerequisites
- JDK **17 or later** (`java -version`)
- Maven **3.9+** (`mvn -version`) for the Spring project and JUnit tests
- Optional for running the service: Docker Engine + Docker Compose with PostgreSQL 16, or local PostgreSQL 16

## Run tests first (PostgreSQL NOT required)
```bash
mvn --batch-mode --no-transfer-progress clean test
```
JUnit test evidence: `target/surefire-reports/` (created after execution). The verified clean-clone Week 7 summary is in `evidence/week-07/clean-clone-junit-summary.txt` once the final report/evidence commit is pushed.
The pure Java smoke check, runnable without Maven, is:
```bash
bash week6-pure-java/run-smoke.sh
```

## Launch PostgreSQL and the API
**Verified Docker setup:** macOS host port `5433` -> PostgreSQL container port `5432`, and `DB_URL=jdbc:postgresql://localhost:5433/kufi_db`.
```bash
cp .env.example .env
# Edit .env and replace DB_PASSWORD and JWT_SECRET with secure local values.
# JWT_SECRET must contain at least 32 UTF-8 bytes; never commit your real secret.
docker compose up -d
set -a; source .env; set +a
mvn spring-boot:run
```
API default: `http://localhost:8080`. If Docker is not installed, create a local PostgreSQL 16 database named `kufi_db` for user `kufi`, update `.env`, then run Maven. Stop PostgreSQL with `docker compose down` (do not use `down -v` if you want to retain data).

## Core API endpoints
| Method | Path | Access |
|---|---|---|
| POST | `/api/v1/auth/register` | Public |
| POST | `/api/v1/auth/login` | Public |
| GET | `/api/v1/users/me` | JWT |
| POST | `/api/v1/shops` | BARBER |
| GET | `/api/v1/shops?district=Gungoren` | Public |
| POST | `/api/v1/shops/{id}/services` | BARBER owning shop |
| GET | `/api/v1/shops/{id}/services` | Public |
| POST | `/api/v1/appointments` | CUSTOMER |
| PATCH | `/api/v1/appointments/{id}/cancel` | Customer/owner |
| GET | `/api/v1/appointments/my` | JWT |

### Example booking body
After registering, creating a shop and adding a service, use a **future** time and actual database IDs:
```json
{"shopId":1,"serviceId":1,"startTime":"2030-05-10T14:00:00"}
```
Expected successful response status: 201. Rebooking the same slot should yield 409. Use a later future date if 2030 is no longer in the future.

## Week 6 evidence and reports
- `docs/week-06/Kufi_Week_06_Testing_Validation_Report.docx` / `.pdf`: academic weekly report, Development Stage 4.
- `docs/week-06/TEST_CASES.csv`: test IDs, expected/actual result status.
- `docs/week-06/GITHUB_ADIM_ADIM_TR.md`: Turkish GitHub merge/push instructions.
- `postman/Kufi_Week6.postman_collection.json`: API scenario requests (for manual Postman execution).
- `evidence/week-06/pure-java-smoke-2026-11-25.log`: one **actually executed** Java-only log.
- `.github/workflows/week6-tests.yml`: run JUnit test suite in GitHub Actions after pushing.

## Design & concurrency note
The Week 5 design described a JPQL interval-overlap query inside `@Transactional`. That check alone may be vulnerable to concurrent requests because both can see an empty slot. This testing baseline adds a `PESSIMISTIC_WRITE` lock to the shop row before checking overlap, serializing requests within that shop. The H2 automated concurrency test passed as part of 13/13 JUnit tests. A separate PostgreSQL 16.16 HTTP concurrency test on 30 Nov 2026 passed: statuses [201,409] and exactly one active booking. This is a two-request test, not a production load test.

## Original requirements vs this runnable baseline
The Week 2 requirement IDs FR-01...FR-06 are authoritative, but Week 5 used different labels for some behaviors. Detailed mapping and incomplete items are listed in the Week 6 report; especially **FR-04 is partial** because a public available-slot listing does not yet exist, and **FR-06** reviews are intentionally deferred.

## References
- Spring Boot: https://docs.spring.io/spring-boot/reference/
- Spring Security: https://docs.spring.io/spring-security/reference/
- JUnit 5: https://junit.org/junit5/docs/current/user-guide/
- PostgreSQL: https://www.postgresql.org/docs/16/
- Maven Surefire: https://maven.apache.org/surefire/maven-surefire-plugin/

## Week 6 actual failure and corrective patch

- Initial Mac Maven run: 13 tests, 6 passed, 7 setup errors caused by NullPointerException at `ShopController.addService` line 40.
- Getter fix details and exact patch: `docs/week-06/STAGE4_EVIDENCE_AND_FIX_LOG.md` and `docs/week-06/week6-hibernate-lazy-fix.patch`.
- Student-confirmed retest: 13/13 JUnit passed; attach Surefire file with `bash scripts/collect_week6_evidence.sh`.
- PESSIMISTIC_WRITE booking lock was a separate improvement; verify against PostgreSQL later.

## Week 7 integration and reproducibility

- Setup: `docs/week-07/INSTALLATION_GUIDE.md`
- Architecture: `docs/week-07/ARCHITECTURE.md`
- Stage 5 worksheet: `docs/week-07/STAGE5_INTEGRATION_RECORD.md`
- Reproducibility results: `docs/week-07/REPRODUCIBILITY_RESULTS.csv` (R01–R07 filled from actual results)
- Java/Maven clean environment script: `bash scripts/week7_verify_clean_env.sh`
- Verified 30 Nov 2026: `python3 scripts/week7_integration_smoke.py` (14 PASS / 0 FAIL) on original checkout + Docker PostgreSQL.

- Verified 30 Nov 2026: `python3 scripts/week7_postgres_concurrency.py` (two simultaneous HTTP requests; [201,409] and one active booking).

## Week 7 verified results (30 Nov 2026)
- R01: Fresh GitHub clone at evidence commit `73e9360` — PASS (same Mac).
- R02: Maven clean verify from that checkout — BUILD SUCCESS (local Maven cache may have been used).
- R03–R05: PostgreSQL 16.16 healthy on Docker, Spring Boot started on 8080, HTTP smoke 14/14 — PASS_LOCAL (original checkout).
- R06: Automated JUnit on fresh checkout — 13/13 PASS (H2-backed tests).
- R07: Real PostgreSQL two-request booking collision — HTTP [201,409], one active appointment — PASS_LOCAL.
- Actual corrections: host port 5432 bind failure -> 5433:5432 remap and `.env.example` URL update; JWT secret <32 bytes -> new strong secret in ignored `.env`.
- Limitation: no independent peer or completely clean-machine, end-to-end startup from the fresh checkout. The final updated Week 7 report files were staged after evidence commit `73e9360` and require an additional Git push.
- Details: `docs/week-07/INSTALLATION_GUIDE.md`, `docs/week-07/REPRODUCIBILITY_RESULTS.csv`, `docs/week-07/STAGE5_INTEGRATION_RECORD.md`.
