# Kufi — Week 7 clean install and reproduction guide

## Prerequisites
- JDK >=17 (source target 17), Maven >=3.9, Git, Python 3 for optional HTTP smoke, and PostgreSQL 16 or Docker Compose.
- Actually observed on 30 Nov 2026: Java 24.0.2, Maven 3.9.11, Spring Boot 3.5.5, Docker Engine 29.10.1, Docker Compose v5.8.1, PostgreSQL 16.16 and H2 2.3.232. Fresh checkout Maven verification ran on the same Mac, not an independent machine.

## 1. Clone the verified pushed Week 7 branch
```bash
git clone --branch week7-integration https://github.com/Ulasdmr/kufi kufi-clean-week7
cd kufi-clean-week7
git rev-parse HEAD
java -version
mvn -version
```

## 2. Run local JUnit (no PostgreSQL needed)
```bash
bash week6-pure-java/run-smoke.sh
mvn --batch-mode --no-transfer-progress clean verify
bash scripts/collect_week6_evidence.sh
```
Observed from a fresh Git checkout at commit `73e9360` on 30 Nov 2026: `mvn clean verify` BUILD SUCCESS and **13/13 JUnit PASS** (H2). Existing local Maven cache may have been used. The Java-only smoke checks are separate.

## 3. Configure and start PostgreSQL (verified Mac host port 5433)
```bash
cp .env.example .env
# Edit .env with unique LOCAL DB_PASSWORD and JWT_SECRET at least 32 bytes.
# Do not commit or share secrets.
docker compose --env-file .env up -d
docker compose --env-file .env ps
```
Confirmed on macOS: `docker-compose.yml` maps host `5433` to container `5432`, and `.env.example` uses `DB_URL=jdbc:postgresql://localhost:5433/kufi_db`. If port 5433 is unavailable on a different machine, change both values consistently. If Docker is unavailable, use PostgreSQL 16 with matching database/user details and update `.env`.

## 4. Start the API in a SECOND terminal
```bash
set -a
source .env
set +a
mvn spring-boot:run
```
Expected base URL is `http://localhost:8080`. Change `PORT` and smoke URL if port occupied.

## 5. Test integration in a THIRD terminal
```bash
python3 scripts/week7_integration_smoke.py --base-url http://localhost:8080
```
The script uses fresh, random test accounts, tests shop/service creation, search, booking/conflict, unauthorized cancel, successful cancel, rebook and customer schedule. **Observed on 30 Nov 2026 against original checkout + PostgreSQL 16.16: 14 PASS / 0 FAIL.** Evidence: `evidence/week-07/integration-smoke.log`.

## 6. Complete proof
- Fill actual values (not guesses) in `REPRODUCIBILITY_RESULTS.csv` for R01–R07.
- Record tester, date, OS, dependency versions, Git hash and error/correction/retest where relevant.
- Have a peer follow instructions, or state self-tested if no peer is available.
- For real PostgreSQL concurrency, create two truly simultaneous requests separately; H2 test is not proof.

## Troubleshooting
| Error | Likely check |
|---|---|
| no pom.xml | Wrong directory; cd into repo root |
| connection refused 8080 | API server not running |
| 5433 port in use | Host port mapping occupied; select an available host port and update both Compose and DB_URL |
| failed DB password | Recheck .env, Compose and roles |
| JWT secret missing | Source .env before Maven start |
| 401/403 on protected requests | Check JWT and user role |
| JUnit passes; PostgreSQL fails | H2 and PostgreSQL are different environments |

## 7. Extra Week 7 PostgreSQL concurrency check (R07)

Only after confirming the server is connected to **PostgreSQL 16**, run:

```bash
python3 scripts/week7_postgres_concurrency.py --base-url http://localhost:8080
```

The script creates a synthetic shop and two customers, launches two simultaneous HTTP POST bookings for the same slot, then checks both customers' active appointments. **Observed on 30 Nov 2026: HTTP [201, 409], exactly one active booking; R07 PASS.** Evidence: `evidence/week-07/postgres-concurrency.log`. This is a minimal two-request check, not a load benchmark.

## Week 7 reproducibility scope and actual fixes
- **Clean checkout:** `week7-integration`, commit `73e9360`, cloned into a separate folder on the same Mac; `mvn clean verify` BUILD SUCCESS and 13/13 JUnit PASS. This does not establish independent machine or peer reproducibility.
- **Live database/API:** tested separately from the original working directory: Docker PostgreSQL 16.16 healthy, Spring Boot connected on 8080, 14/14 HTTP PASS, PostgreSQL concurrency R07 PASS.
- **Correction 1:** Docker failed binding host 5432. Updated host mapping to `5433:5432` and matching DB_URL; restarted healthy.
- **Correction 2:** short JWT_SECRET stopped Spring Boot. Generated a unique random 64-hex-character secret in ignored `.env`; restarted successfully.
- **Security:** never paste or submit `.env`, real DB passwords, JWT tokens or SSH private keys.
