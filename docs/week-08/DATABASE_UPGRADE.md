# Local database upgrade — PostgreSQL 16

This project is a development MVP. Changing the data model introduces a `staff_members` table, a `reviews` table, and a nullable `staff_id` column on appointments. A startup runner backfills old appointments to each shop's default staff.

Before the first run of the upgraded Java application, use the **existing project folder** and the **running local Docker service** to create a private backup:

```bash
docker compose exec -T postgres sh -c 'pg_dump -U "$POSTGRES_USER" "$POSTGRES_DB"' > "$HOME/Desktop/kufi_db_before_week8.sql"
```

Never commit the dump, `.env`, JWT keys, or credentials. PostgreSQL data is stored in the pre-existing named Docker volume; the patch **does not** remove or recreate that volume. To update a local test database, export your existing `.env` variables and start Spring Boot. Hibernate `ddl-auto: update` will attempt additive changes; then `DefaultStaffMigration` maps legacy appointment records to the default staff resource.

Verify the upgrade using `docker compose ps` and the Week 8 test scripts. If DDL or backfill fails, stop the API and keep the backup. Do not reset the data volume or erase rows merely to make a test pass.

This is not a production migration strategy. Production requires versioned Flyway/Liquibase migrations, application release sequencing, constraints/indexes and restore drills.
