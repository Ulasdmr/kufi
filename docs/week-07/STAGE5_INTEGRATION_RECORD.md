# Week 7 — Development Stage 5: Integration and Reproducibility

**Student:** Ulaş Demir (210513252)
**Date/tester:** 30 November 2026 / self-tested by student on macOS Apple Silicon MacBook Air
**Repo:** https://github.com/Ulasdmr/kufi
**Branch and evidence commit:** `week7-integration`, [`73e9360`](https://github.com/Ulasdmr/kufi/commit/73e9360)

| Required field | Verified outcome |
|---|---|
| Objective | Verify Kufi's integrated REST API on real PostgreSQL and reproduce a Git checkout, Maven build, and JUnit tests |
| Components | Spring Boot 3.5.5, JWT/auth, shops/services, appointments/cancellation, Hibernate/JPA, PostgreSQL 16.16 via Docker |
| Technical decision | Modular monolith with shop-row pessimistic locking to prevent overlapping bookings; Java target 17, Java runtime 24.0.2 |
| Environment | Maven 3.9.11; Docker Engine 29.10.1; Docker Compose v5.8.1; PostgreSQL host port 5433 -> container 5432; H2 for JUnit |
| R01 — Fresh clone | **PASS** — cloned pushed `week7-integration` to `~/Desktop/kufi-week7-clean-clone`, commit `73e9360`, clean Git status |
| R02 — Dependencies/build | **PASS** — `mvn --batch-mode --no-transfer-progress clean verify`: BUILD SUCCESS; existing local Maven cache may have been reused |
| R03 — Database | **PASS_LOCAL** — Docker PostgreSQL 16.16 healthy; `.env` excluded by Git |
| R04 — API startup | **PASS_LOCAL** — Hikari PostgreSQL connection, Tomcat port 8080, application started |
| R05 — Main workflow | **PASS_LOCAL** — 14/14 HTTP integration scenarios; `evidence/week-07/integration-smoke.log` |
| R06 — Automated tests | **PASS** — fresh-checkout JUnit 13/13; `evidence/week-07/clean-clone-junit-summary.txt` |
| R07 — Concurrent booking | **PASS_LOCAL** — competing HTTP statuses `[201, 409]`, exactly one visible active appointment; `evidence/week-07/postgres-concurrency.log` |
| Actual problem and correction 1 | Docker could not bind Mac host port 5432; use host port 5433 and update `DB_URL`/`.env.example`; retested: healthy |
| Actual problem and correction 2 | `JwtService` rejected secret <32 bytes; generated random 64-hex-character JWT secret in ignored `.env`; retested: Spring Boot started |
| GitHub evidence | Commit [`73e9360`](https://github.com/Ulasdmr/kufi/commit/73e9360) pushed successfully with configuration and PostgreSQL test logs; later report/clean-clone evidence needs next commit |
| Remaining limitations | Clean clone and Maven tests performed by same person on same Mac, not independent peer/machine; full Docker API startup not rerun from clean clone; production migrations, UI, CI result not verified |
| Week 8 handoff | Commit updated report and clean-clone evidence; consolidate report, demonstrate tested workflow, capture actual execution screenshots; seek peer reproduction if possible |

**Important distinction:** `mvn clean verify` on the fresh clone uses H2 in-memory tests; the PostgreSQL HTTP tests were run against the original checkout with the locally running Docker database. A fresh clone is not equivalent to a clean-machine or independent peer install.
