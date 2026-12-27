# Production checklist

Production rehearsal on **2026-12-27**: the `-Pprod` WAR deployed to a clean WildFly 41.0.0.Final container, against PostgreSQL 16 (`docker compose --profile prod`).

- [x] **Credentials are read from the environment or the server, not from source.**
  - `LibraryProdDS` uses `${env.DB_URL}`, `${env.DB_USER}` and `${env.DB_PASSWORD}` (`deploy/wildfly-prod/configure.cli`).
  - Values come from `deploy/.env`, which `.gitignore` excludes; `deploy/.env.example` holds placeholders only.
  - The bootstrap admin also comes from the environment.
  - `git grep -i password` finds only placeholders, test-only credentials and code.
- [x] **The production persistence unit uses PostgreSQL, not H2.** `src/main/resources-prod/META-INF/persistence.xml` points at `java:jboss/datasources/LibraryProdDS`. At startup the log showed `Database driver: PostgreSQL JDBC Driver`, `Database version: 16.16`.
- [x] **`hbm2ddl.auto` is `validate`.**
  - The schema is created by `deploy/postgres/schema-postgresql.sql`.
  - Hibernate validated it at deploy time with no errors.
  - `show_sql` is `false`.
- [x] **The WAR was deployed to a clean server and the main flow was exercised.**
  - The server log showed `WFLYSRV0010: Deployed "library.war"` and **0 ERROR lines**.
  - `deploy/smoke-test.sh` against production passed **37/37**: login with CSRF, register a member, check out, a second checkout of the same copy refused (409), return, return again (harmless), copy available again, API 201/409/400/415/401/404, logout.
  - Extra check: 8 parallel `POST /api/loans` for one copy gave 1 × 201 and 7 × 409. PostgreSQL then showed the copy `ON_LOAN` with exactly 1 open loan.
- [x] **Session cookies are `HttpOnly`; `Secure` is set when served over HTTPS.**
  - Observed: `Set-Cookie: JSESSIONID=...; path=/library; HttpOnly; SameSite=Lax`.
  - The Docker setup serves plain HTTP on localhost, so `<secure>` is `false`.
  - **Before exposing the app**, put it behind HTTPS (TLS reverse proxy or a WildFly HTTPS listener) and set `<secure>true</secure>` in `src/main/webapp/WEB-INF/web.xml`.
- [x] **Logout invalidates the session on the server.**
  - `LogoutServlet` and `DELETE /api/session` call `session.invalidate()`.
  - The smoke test confirms that the old cookie is rejected afterwards (redirect to login).
- [x] **BCrypt cost is at least 10.** `PasswordHasher.COST = 12`; stored hashes start with `$2a$12$` (`AuthServiceTest`).
- [x] **Error pages do not expose stack traces.**
  - Web: `web.xml` sends 400/403/404/405/409/500 and any `Throwable` to `error.jsp`, which shows no detail for 5xx.
  - API: `UnexpectedExceptionMapper` returns 500 with only a reference id.
  - Checked by the smoke test ("no stack trace on 404 page") and by `LoanApiTest.unexpectedErrorReturns500WithoutDetails`.
- [x] **Default test accounts are documented and disabled or changed for production.**
  - `librarian`/`librarian-test-pw` and `admin`/`admin-test-pw` are created only when `LIBRARY_SEED_DEMO=true`; the prod compose service does not set it.
  - The production database starts with one bootstrap admin taken from `deploy/.env`.
  - After the first login, create named accounts, disable the bootstrap admin, and remove `LIBRARY_ADMIN_*` from `deploy/.env`.
- [x] **The database backup and restore steps are written down** (below). Tested on 2026-12-27: dump, restore into a scratch database, same row counts (3 loans), scratch database dropped.

## Backup and restore (PostgreSQL)

Run these from the repository root after `set -a; . deploy/.env; set +a`.

```bash
# Backup (custom format, compressed) to the host
docker exec library-postgres-1 pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Fc -f /tmp/library.dump
docker cp library-postgres-1:/tmp/library.dump ./library-$(date +%F).dump

# Restore into an EMPTY database (stop the app first so nobody writes during the restore)
docker compose -f deploy/docker-compose.yml --profile prod stop wildfly-prod
docker cp ./library-YYYY-MM-DD.dump library-postgres-1:/tmp/library.dump
docker exec library-postgres-1 dropdb   -U "$POSTGRES_USER" "$POSTGRES_DB"
docker exec library-postgres-1 createdb -U "$POSTGRES_USER" "$POSTGRES_DB"
docker exec library-postgres-1 pg_restore -U "$POSTGRES_USER" -d "$POSTGRES_DB" /tmp/library.dump
docker compose -f deploy/docker-compose.yml --profile prod start wildfly-prod
```

Keep dumps off the database host. A dump contains members' names and emails, so store it as personal data.

## Deploying a new version

1. `./mvn-docker.sh clean package -Pprod`. The tests must pass.
2. If an entity changed, write and review the matching SQL change and apply it with `psql` **before** deploying. `validate` will refuse a mismatched schema; never switch to `update`.
3. `docker compose -f deploy/docker-compose.yml --profile prod restart wildfly-prod`. Check that the log shows `Deployed "library.war"` and no `ERROR`.
4. Run `deploy/smoke-test.sh <url> <librarian> <pw> <admin> <pw>`.
