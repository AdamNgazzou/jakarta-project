# Library Loan Management

Jakarta EE 11 course project, Project 3. Author: **Adem Ngazzou**.

## What it does

The department library used to track its books in a spreadsheet; this application replaces it.
- **Visitors** search the catalogue by title, author or category, and see how many copies of each book are on the shelf.
- **Librarians** register members, check physical copies out by barcode, process returns, and see every overdue loan on their dashboard.
- **Admins** also manage books, copies, categories, staff accounts and the loan policy (loan period, maximum open loans).

The hard part is that a *book* is a title while a *copy* is a physical object. Borrowing a copy is a single transaction, and returning one is idempotent. Both stay correct when two librarians act on the same copy at the same moment.

It has a server-rendered web interface (servlets, JSP, JSTL) and a JSON REST API (JAX-RS). Both run over the same EJB service layer, with JPA on H2 in development and PostgreSQL in production.

## Roles

| Role | Account | Can do |
|---|---|---|
| Visitor | none | Search the catalogue, see a book's copies and their status |
| Librarian (`LIBRARIAN`) | staff login | Register and look up members, see a member's loan history, check copies out, process returns, see overdue loans |
| Admin (`ADMIN`) | staff login | Everything a librarian can, plus: add and edit books, add copies, mark copies lost, create categories, deactivate members, create and disable staff accounts, change the loan policy |

Members (the borrowers) are records kept by staff; they don't log in. The brief doesn't ask for a member login.

## Default accounts (development only)

These are created only when `LIBRARY_SEED_DEMO=true`, which the dev setup does. They are **test credentials** and must never exist in production (see `PRODUCTION_CHECKLIST.md`).

| Username | Password | Role |
|---|---|---|
| `librarian` | `librarian-test-pw` | LIBRARIAN |
| `admin` | `admin-test-pw` | ADMIN |

The demo data also includes 4 categories, 8 books, 19 copies and 3 members (`M-00001` to `M-00003`). Copy barcodes are the last four digits of the ISBN plus `-C1`, `-C2` and so on (for example `3610-C1`, a copy of *Design Patterns*).

---

## Run it in development (H2)

You need **Docker** (Docker Desktop, or Docker in WSL/Linux) and **git**. A JDK and Maven are optional: `mvn-docker.sh` runs Maven inside a container (JDK 21, Maven 3.9).

```bash
git clone <repository-url> library && cd library

# 1. Build the WAR (runs all tests): produces target/library.war
./mvn-docker.sh clean package          # or, with JDK 21 + Maven installed: mvn clean package

# 2. Start a clean WildFly 41 with an H2 datasource, and deploy the WAR
docker compose -f deploy/docker-compose.yml --profile dev up --build -d

# 3. Wait for "Deployed library.war" in the log, then open http://localhost:8080/library/
docker logs -f library-wildfly-dev-1
```

What happens:
- `deploy/wildfly-dev/Dockerfile` starts from the official `quay.io/wildfly/wildfly:41.0.0.Final-jdk21` image.
- It runs `deploy/wildfly-dev/configure.cli`, which adds the datasource `java:jboss/datasources/LibraryDS` (an H2 file in the server's data directory) and the SQL log.
- The WAR is mounted into `standalone/deployments` and auto-deployed.
- On first start, `DemoDataSeeder` loads the demo data.

Optional checks:
- `deploy/smoke-test.sh` drives the whole main flow over HTTP (40 checks).
- `docker exec library-wildfly-dev-1 tail -f /opt/jboss/wildfly/standalone/log/sql.log` shows the SQL with bound parameters (`docs/sql-log.md`).

Commands:
- **After a rebuild:** `docker compose -f deploy/docker-compose.yml --profile dev restart`
- **Stop:** `docker compose -f deploy/docker-compose.yml --profile dev down`. Add `-v` to also delete the H2 data.

**Configuration (dev):** `src/main/resources-dev/META-INF/persistence.xml` defines unit `libraryPU` on `LibraryDS` with `hibernate.hbm2ddl.auto=update` and `show_sql=true`. Maven's default `dev` profile selects it.

### Without Docker (plain WildFly zip, e.g. on Windows)

1. Install JDK 21 and Maven, and download **WildFly 41.0.0.Final** from wildfly.org. Unzip it to a path without spaces.
2. Configure the datasource once:
   `<wildfly>/bin/jboss-cli.sh --file=deploy/wildfly-dev/configure.cli` (use `jboss-cli.bat` on Windows).
3. Build and deploy: `mvn clean package`, then copy `target/library.war` to `<wildfly>/standalone/deployments/`.
4. Set `LIBRARY_SEED_DEMO=true` in the environment and start the server with `<wildfly>/bin/standalone.sh` (or `standalone.bat`).
5. Open http://localhost:8080/library/

## Run it in production (PostgreSQL)

```bash
# 1. Secrets: copy the template and choose real passwords (deploy/.env is git-ignored)
cp deploy/.env.example deploy/.env
#    edit POSTGRES_PASSWORD, LIBRARY_ADMIN_USERNAME, LIBRARY_ADMIN_PASSWORD

# 2. Build with the production profile
./mvn-docker.sh clean package -Pprod

# 3. Start PostgreSQL 16 + a clean WildFly 41 configured for PostgreSQL
docker compose -f deploy/docker-compose.yml --profile prod up --build -d
docker logs -f library-wildfly-prod-1        # wait for: Deployed "library.war"
```

What happens:
- **PostgreSQL** starts empty and runs `deploy/postgres/schema-postgresql.sql` once, which creates the tables, constraints and indexes.
- **WildFly** (`deploy/wildfly-prod/`) gets the PostgreSQL JDBC driver as a module. It also gets the datasource `java:jboss/datasources/LibraryProdDS`, whose URL, user and password are `${env.DB_URL}`, `${env.DB_USER}` and `${env.DB_PASSWORD}`, read from the environment when the server starts. No credential is in the image or in git.
- **Configuration (prod):** `src/main/resources-prod/META-INF/persistence.xml` (unit `libraryPU`) uses `hibernate.hbm2ddl.auto=validate`. Hibernate checks that the schema matches the entities and refuses to start if it doesn't; it never changes the schema. `show_sql=false`.
- **First admin:** on an empty `users` table, the app creates one admin from `LIBRARY_ADMIN_USERNAME` and `LIBRARY_ADMIN_PASSWORD`.

After the first start:
1. Log in as that admin at http://localhost:8080/library/login.
2. Create named staff accounts under *Staff*.
3. Disable the bootstrap account, remove the two variables from `deploy/.env`, and restart.

No demo data and no test accounts are created in production.

To check a deployment end to end, run the smoke test with its accounts:

```bash
deploy/smoke-test.sh http://localhost:8080/library <librarian> <password> <admin> <password>
```

**Backup and restore** are covered in `PRODUCTION_CHECKLIST.md`.

**Without Docker:**
1. Create the database and apply `deploy/postgres/schema-postgresql.sql` with `psql`.
2. Download `postgresql-42.7.15.jar` and change the `--resources=` path in `deploy/wildfly-prod/configure.cli` to point at it.
3. Run that script with `jboss-cli`.
4. Export `DB_URL`, `DB_USER` and `DB_PASSWORD`.
5. Deploy the `-Pprod` WAR as in development.

## Run the tests

```bash
./mvn-docker.sh test          # or: mvn test
```

This runs 92 tests in about 40 seconds. No server or external database is needed: integration tests use an in-memory H2 (`src/test/resources/META-INF/persistence.xml`, unit `testPU`, RESOURCE_LOCAL). Surefire runs both `*Test` and `*IT` classes, and the reports land in `target/surefire-reports/`.

| Test class | What it protects |
|---|---|
| `LoanConcurrencyIT` | **The hard part under concurrency.** 2 threads (repeated 20 times) and then 8 threads borrow the same copy for different members: exactly one wins and the rest get `CopyNotAvailableException`. 8 threads return the same loan: it is closed exactly once and the copy is AVAILABLE. |
| `LoanTransactionIT` | Borrow is one transaction: when the loan insert fails, the copy claim is rolled back. Also covers sequential double return, re-borrowing a returned copy, the loan limit, deactivated members, lost copies, unknown ids, and overdue dates (due today is not overdue). |
| `BookRepositoryIT` | The catalogue JPQL against a real database: case-insensitive title and author search, category filter, copy counts that ignore lost copies, and search text treated as a parameter rather than SQL. |
| `LoanServiceTest` | Borrow and return rules with mocked repositories: the claim happens before the loan insert, a conflict creates no loan, a refused member never touches the copy, 401/403, validation, idempotent return. |
| `AuthServiceTest` | Login: correct, wrong and unknown credentials, disabled accounts, blank input, and BCrypt with a random salt and cost 12. |
| `CatalogServiceTest` | Admin-only catalogue changes, field-level validation messages, duplicate ISBN and barcode → 409, a copy on loan can't be marked lost. |
| `MemberServiceTest` | Member numbers built from the id, email normalisation, duplicate email → 409, invalid email, admin-only deactivation. |
| `UserAdminServiceTest` | Only a BCrypt hash is stored, a taken username → 409, password and role rules, an admin can't disable their own account. |
| `LoanApiTest` | The loans and members API through a real JAX-RS runtime (RESTEasy in-memory) with JSON-B and our exception mappers: 201 + Location, 400, 401, 403, 404, 409, 415, malformed JSON → 400, 500 without details, idempotent PUT. |
| `BookApiTest` | The public catalogue API: query parameters, JSON shape, 404 body. |
| `SecurityFiltersTest` | CSRF filter (missing, wrong or sessionless token → 403; matching token passes) and the login/role filter (anonymous → login, librarian on `/admin/*` → 403). |

**Mutation check of the hard part.** The concurrency test was confirmed to fail when the protection is removed:
- Replacing the conditional `UPDATE ... WHERE status = AVAILABLE` with "read the status, then write" made all 8 concurrent borrows succeed, and 20 of the 21 borrow tests failed.
- Removing `WHERE returnedAt IS NULL` made all 8 concurrent returns "succeed".

## API summary

Base URL `http://localhost:8080/library/api`, JSON with DTOs. The full contract with real responses is in **`docs/api.md`**, and a runnable request collection is in **`http/library.http`** (IntelliJ HTTP Client, environment `dev`).

| Method | Path | Who |
|---|---|---|
| GET | `/books?q=&category=` | public |
| GET | `/books/{id}` | public |
| GET | `/books/{id}/copies` | public |
| POST / DELETE | `/session` | log in / log out |
| POST | `/loans` | staff (201, 400, 401, 403, 404, 409) |
| GET | `/loans/{id}`, `/loans/overdue` | staff |
| PUT | `/loans/{id}/return` | staff (idempotent) |
| GET | `/members/{id}`, `/members/{id}/loans` | staff |

---

## Design

### Request path

```
Browser ──HTTP──▶ WildFly (Undertow)
                    │  filters, in web.xml order:
                    │  RequestLogging → SecurityHeaders → ErrorHandling
                    │    → Authentication (/librarian/*, /admin/*) → Csrf
                    ▼
         ┌──────────────────────────┐        ┌────────────────────────────┐
         │ Servlet (web/*Servlet)   │        │ JAX-RS resource (rest/*)   │   ← HTTP translation only
         │  forward → JSP (WEB-INF) │        │  DTO ⇄ JSON (JSON-B)       │
         │  redirect after POST     │        │  ExceptionMappers → JSON   │
         └────────────┬─────────────┘        └──────────────┬─────────────┘
                      └──────────────┬──────────────────────┘
                                     ▼
                     Service EJB (service/*Service)            ← business rules, Authz role checks,
                     @Stateless, @Transactional methods          validation, DTO mapping, transactions
                                     ▼
                     Repository EJB (repository/*Repository)   ← the ONLY place with EntityManager / JPQL
                                     ▼
                     JPA (Hibernate) ─▶ datasource LibraryDS (H2) | LibraryProdDS (PostgreSQL)
```

### Classes and scopes

| Class(es) | Kind / scope | Why this scope |
|---|---|---|
| `CatalogService`, `LoanService`, `MemberService`, `PolicyService`, `UserAdminService`, `AuthService` | `@Stateless` EJB | They hold no per-user state between calls, so any pooled instance can serve any request. Container-managed transactions: each public method is one transaction, marked `@Transactional` on the write methods. |
| `BookRepository`, `CopyRepository`, `LoanRepository`, `MemberRepository`, `CategoryRepository`, `LoanPolicyRepository`, `UserRepository` | `@Stateless` EJB with `@PersistenceContext(unitName = "libraryPU")` | Stateless data access; they join the caller's transaction (REQUIRED). This is the only code that touches `EntityManager`. |
| `CheckoutDesk` | `@SessionScoped` CDI bean (Serializable) | A librarian selects a member once and then lends several copies, each scan being a separate request. The selected member and the "lent at this desk" list must survive between requests and belong to this librarian only. Request scope would forget the member; application scope would share one desk between all librarians. |
| `DemoDataSeeder` | `@Singleton @Startup` EJB | Must run exactly once per start, before the first request, as a single instance so two seeders can't race. It is code rather than `import.sql` because passwords are BCrypt-hashed at runtime. |
| Servlets (`web/*Servlet`), filters, JAX-RS resources | container-managed | Thin HTTP adapters. Services are injected with `@Inject`. |
| `LibraryException` and subclasses | `@ApplicationException(rollback = true)` | A business error rolls the transaction back **and** reaches the caller unwrapped, not as `EJBException`, so the web and API layers can map it to 400/401/403/404/409. |

Transactions are declared on service methods, never on servlets or repositories. `LoanService.borrow` and `LoanService.returnLoan` are the central `@Transactional` methods.

### Data model

There are 7 entities: `Category`, `Book`, `Copy`, `Member`, `Loan`, `LoanPolicy` and `User`. There are four one-to-many relationships, each mapped as `@ManyToOne` (owning side) plus `@OneToMany(mappedBy)`: Category–Book, Book–Copy, Copy–Loan and Member–Loan. See `docs/erd.md`; the reasoning is in `docs/design-note.md`.

### The hard part: copies, borrow and return

**Borrow** (`LoanService.borrow`) is one transaction:

1. `SELECT ... FOR UPDATE` on the member, then check they are active and under the loan limit. The row lock serialises two checkouts for the same member.
2. Claim the copy: `UPDATE Copy SET status = ON_LOAN WHERE id = :id AND status = AVAILABLE` (`CopyRepository.markOnLoanIfAvailable`).
   - 1 row updated: this transaction owns the copy.
   - 0 rows updated: someone else got it first → `CopyNotAvailableException` → 409.
3. Insert the loan. If this fails, the whole transaction rolls back and the copy is AVAILABLE again.

**Return** (`LoanService.returnLoan`) runs `UPDATE Loan SET returnedAt = :now WHERE id = :id AND returnedAt IS NULL`.
- Only the call that updates 1 row puts the copy back on the shelf.
- A double submit or a second librarian updates 0 rows and gets `alreadyReturned = true`. Nothing changes.

**Why a conditional UPDATE?** The availability test and the write are one SQL statement, so no interleaving can pass the test twice: the database serialises the two UPDATEs on the row, and the second one no longer matches. It behaves the same on H2 and PostgreSQL, needs no retry loop, and holds the row lock only for the rest of a short transaction.

**Alternatives considered:**
- **Pessimistic lock** (`SELECT ... FOR UPDATE` on the copy, then check in Java): correct too, but more code and more lock time.
- **Optimistic locking alone** (`@Version` plus a retry): needs retry logic, and the retry would re-check the status anyway.

**Trade-off:** part of the business rule ("only an available copy can be lent") lives in a query, which is easier to miss when reading the Java. That is why it sits in a single repository method with a comment, and why the tests and the mutation check guard it.

**Defence in depth:**
- `@Version` on `Copy`, `Loan` and `LoanPolicy` protects against lost updates from ordinary entity edits.
- In PostgreSQL, a partial unique index lets the database itself reject a second open loan for the same copy.

## Known limitations

- **No HTTPS** in the provided Docker setup. Behind a TLS reverse proxy, set `<secure>true</secure>` in `web.xml` (see the checklist).
- **Members don't log in**, by design for this brief. There is no self-service view of one's own loans.
- **No fines, no reservation queue, no CSV import of the old spreadsheet.** These stretch goals were not done. Overdue notices are an on-screen list, not emails.
- **Rare duplicate race.** Duplicates (ISBN, barcode, email, username) are checked before insert. If two admins insert the same ISBN at the very same moment, the database's unique constraint stops the second one, but that request gets a generic 500 error page rather than the friendly 409 message. No duplicate can be stored.
- **No delete for books, categories or members.** Copies can be marked lost and members deactivated instead, which keeps loan history intact.
- **Concurrency is tested automatically on H2 only.** On PostgreSQL it was verified by hand: 8 parallel API borrows of one copy gave 1 × 201 and 7 × 409, with one open loan in the database.
- **Time zone.** All dates and times use the server's time zone (set to `Africa/Tunis` in `docker-compose.yml`). The library has one location, so local time is sufficient; it is not converted per user.
- **The API uses the same session cookie as the web pages**, so there are no API tokens. This suits a browser client on the same site.

## Repository layout

```
docs/                  design-note.md, erd.md, api.md, security.md, sql-log.md, plans/ (execution plan)
deploy/                docker-compose.yml, wildfly-dev/, wildfly-prod/, postgres/schema-postgresql.sql,
                       .env.example, smoke-test.sh
http/                  library.http + http-client.env.json (IntelliJ HTTP Client)
src/main/java/com/course/library/
    model/             JPA entities
    repository/        @Stateless repositories (EntityManager, JPQL)
    service/           @Stateless services, CheckoutDesk, DemoDataSeeder, exceptions, Authz
    dto/               records for the views and the API, validated forms
    web/               servlets, filters, helpers
    rest/              JAX-RS application, resources, exception mappers
src/main/resources-dev|prod/META-INF/persistence.xml
src/main/webapp/       WEB-INF/views/*.jsp, WEB-INF/tags/shelf.tag (the spine shelf), web.xml, beans.xml,
                       static/style.css (the whole visual system, plain CSS)
src/test/              unit, integration (*IT) and REST tests; testPU persistence.xml
PRODUCTION_CHECKLIST.md · AI_USAGE.md · PRODUCT.md (who the UI is for, used for the redesign)
```
