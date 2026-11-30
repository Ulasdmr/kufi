# Week 9 — Final demo handoff (not Week 8 completed work)

- Confirm `git status -sb`, commit SHA, `.env` ignored and no credentials in tracked files.
- Start Docker PostgreSQL 16 via `docker compose up -d postgres` and confirm `healthy`.
- Export local `.env` and run `mvn spring-boot:run`; confirm localhost:8080.
- Re-run `mvn clean verify` and `scripts/week8_feature_smoke.py` **after** UI V2, record exact actual counts.
- Live customer demo: register → separate login → search → salon details → staff/slots → book → reschedule/cancel.
- Live owner demo: BARBER login → only own shops → create salon/services/staff → manage staff state.
- Capture genuine UI screenshots from running Mac browser if the instructor requires them; replace or supplement illustrative previews.
- Review constraints: no staff-specific shift calendars, attendance-confirmed reviews, production DB migrations, load/p95 proof, payment/notifications.
- Final report updates only after new evidence is collected. Rehearse explanations for pessimistic shop-row locking and staff-level overlap checks.
