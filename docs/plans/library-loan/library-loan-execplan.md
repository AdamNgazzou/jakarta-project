# Library Loan Management — ExecPlan

**Status and delivery (2026-12-27):** U1–U9 built and verified (92 tests green; dev and PostgreSQL deployments pass the 37-check smoke test from a fresh clone). Open: Adem's review, filling in `AI_USAGE.md`, and the `final-submission` tag (left to Adem on purpose, see Outcomes).

## Purpose

Deliver Project 3 of `Project_Assignments_2026.pdf` (student: **Adem Ngazzou**) as a complete, running Jakarta EE 11 application. It replaces the department library's spreadsheet: librarians check copies out and back in, see overdue loans, and look up members; admins manage books, copies, members, users and loan periods; anyone can search the catalogue. It is done when every requirement R1–R12 and every line of Appendix C passes with evidence, the hard part (copies, transactional borrow, idempotent and concurrency-safe return) has tests that would fail without it, and the WAR runs on a clean WildFly against PostgreSQL from the README alone.

## Non-goals

- No Spring, Quarkus, React/Vue/Angular, Thymeleaf, Flyway/Liquibase, Lombok, MapStruct, RestAssured, Arquillian or testcontainers. The course doesn't teach them, and the brief forbids most of them.
- No payments, no email (overdue notices are an on-screen list), no microservices.
- Stretch goals (reservation queue, fines, CSV import) only after Appendix C is fully green.

## Owner decisions

- Stack (course-taught, from the chapters, labs and revision guide): JDK 21, Jakarta EE 11 (`jakarta.jakartaee-api:11.0.0`, provided), **WildFly 41** (the revision guide; satisfies "WildFly 36+"), Hibernate (bundled), H2 2.2.224, `org.mindrot:jbcrypt:0.4`, JUnit Jupiter 5.10.0, Mockito (`mockito-junit-jupiter` 5.11.0), Maven WAR, servlets + JSP + JSTL (`jakarta.tags.core` / `jakarta.tags.fmt`), JAX-RS, IntelliJ `.http` collection.
- Package root `com.course.library` with `model` (entities), `dto`, `repository`, `service`, `web` (servlets and filters), `rest` (resources), following the course's `com.course.catalog.*` shape.
- Roles: `LIBRARIAN` and `ADMIN` (role stored as a String on `User`, as in Lab 6). Catalogue search is public. Members are borrowers managed by staff, without a login (D1).

## Context

- Brief: `/mnt/c/Users/LENOVO/Downloads/Project_Assignments_2026.pdf` (R1–R12, rubric, viva, Appendix C).
- Course material: `/mnt/c/Users/LENOVO/Desktop/Work/jakarta/` (Ch1–6, Labs 1–6, Revision Guide). There is no Ch7/Lab7 PDF; the testing and deployment conventions come from the revision guide.
- Course patterns to follow: thin servlets with forward for GET and redirect after POST; JSPs under `WEB-INF/views` with `header.jsp`/`footer.jsp` includes; `@Stateless` services and repositories with `@Inject`; one `@Stateless` repository per entity with `@PersistenceContext(unitName=...)`; named-parameter JPQL only; `@Transactional` on service methods; `@GeneratedValue(strategy = IDENTITY)`; `@ManyToOne` owns the foreign key, `@OneToMany(mappedBy)`; DTO mapping in the service; `AuthService` with BCrypt; session attribute `user`; `AuthenticationFilter` with `getSession(false)`; REST guard via `@Context HttpServletRequest` (401/403); `SecurityHeadersFilter`; CSRF token in session plus hidden field; unit tests with `@ExtendWith(MockitoExtension.class)`; `*IT` tests on a RESOURCE_LOCAL `testPU` in `src/test/resources`; prod unit with `hbm2ddl.auto=validate` and `show_sql=false`.
- **Highest risk class:** transactional persistence under concurrency (borrow and return), followed by authorisation on two front doors.

### Solution shape

The smallest path consistent with the course. The course doesn't teach some things this project needs; each addition below is justified in the README for the viva:
- `@ApplicationException(rollback = true)` on a `LibraryException` hierarchy. Without it, a RuntimeException thrown from an EJB is wrapped in `EJBException`, and the web and REST layers can't map it to 404/409.
- Conditional JPQL `UPDATE ... WHERE` with a row-count check (the hard part), plus `@Version` on `Copy` and `Loan` as a second guard.
- `req.changeSessionId()` on login (R6 fixation), `<cookie-config><http-only>` in `web.xml`, error pages in `web.xml`, and an `ExceptionMapper` that returns a JSON error body.
- Bean Validation annotations on form/request DTOs, validated in the service.
- Authorisation as explicit role checks in the service via a `@SessionScoped CurrentUser` bean. `@RolesAllowed` would do nothing without a WildFly realm, which the course itself warns about.
- A `@Singleton @Startup DemoDataSeeder`, needed because BCrypt hashes must be computed at runtime. It only runs when the users table is empty **and** `LIBRARY_SEED_DEMO=true`.
- Maven profiles `dev` (default) and `prod` that select the `persistence.xml` resource directory. Both define unit `libraryPU`; dev points at `java:jboss/datasources/LibraryDS` (H2 file), prod at `java:jboss/datasources/LibraryProdDS` (PostgreSQL, `validate`).

## Interfaces and data shapes

**Entities (7), with 5 relationships:**
- `Category` 1—* `Book` (`@ManyToOne` on Book).
- `Book` 1—* `Copy`. Book fields: title, author, isbn (unique), year.
- `Copy` 1—* `Loan`. Copy fields: barcode (unique), status `AVAILABLE | ON_LOAN | LOST`, `@Version`.
- `Member` 1—* `Loan`. Member fields: memberNo (unique), name, email (unique), active.
- `Loan` fields: copy, member, borrowedAt, dueDate, returnedAt (null means open), returnedBy, `@Version`.
- `LoanPolicy`: loanDays, maxActiveLoans; edited by admins.
- `User` (table `users`): username (unique), passwordHash, role, enabled.

**Hard part.** All of this lives in `LoanService`, and each method is one `@Transactional` unit.
- `borrow(copyId, memberId)`:
  1. Validate the member is active and under `maxActiveLoans`.
  2. `copyRepository.markOnLoanIfAvailable(id)` runs `UPDATE Copy c SET c.status = ON_LOAN, c.version = c.version + 1 WHERE c.id = :id AND c.status = AVAILABLE`.
  3. If 0 rows were updated, throw `CopyNotAvailableException`, which maps to 409.
  4. Persist a `Loan` with `dueDate = today + loanDays`.
  5. Any exception rolls back both writes, so a copy is never ON_LOAN without a loan, and a loan never exists without its copy marked.
- `returnLoan(loanId)`:
  1. `UPDATE Loan l SET l.returnedAt = :now ... WHERE l.id = :id AND l.returnedAt IS NULL`.
  2. If 1 row was updated, set the copy back to AVAILABLE.
  3. If 0 rows were updated and the loan exists, it was already returned: return the existing loan with `alreadyReturned = true`. That is a 200, not an error.
  4. If the loan is missing, 404.
  This makes returns idempotent; two librarians returning the same loan at once produce one completed loan.
- Why conditional updates rather than check-then-set or a pessimistic lock: the test and the update are one atomic SQL statement, so no interleaving can pass the check twice. It behaves the same on H2 and PostgreSQL, and it needs no retry loop. The trade-off, that the rule moves into the query, gets explained in the README. If H2 raises a lock or concurrent-update error instead of returning 0 rows, the repository translates it into the same domain exception.

**Web routes** (servlets, PRG): `/catalog` (search: q, category) and `/catalog/book?id=` (public); `/login`; `/logout` (POST + CSRF); `/librarian/dashboard` (overdue + recent); `/librarian/checkout`; `/librarian/return`; `/librarian/members` (register, lookup); `/librarian/members/view?id=` (loan history); `/admin/books`; `/admin/copies`; `/admin/members`; `/admin/users`; `/admin/policy`.

**User-visible operations (≥8 across two roles):** search catalogue; view a book's copies and availability; register a member; look up a member and their loan history; check a copy out; return a copy; view overdue loans; manage books/copies; manage members (deactivate); manage users and roles; edit loan period.

**REST API** (`@ApplicationPath("/api")`, DTOs only, `ErrorDTO {status, error, message, fields}`):
- `GET /books?q=&category=` → 200
- `GET /books/{id}` → 200 / 404
- `GET /books/{id}/copies` → 200 / 404
- `POST /loans` with `{copyId, memberId}` → 201 + Location / 400 / 401 / 403 / 404 / 409
- `PUT /loans/{id}/return` → 200, idempotent / 401 / 404
- `GET /members/{id}/loans` → 200 / 401 / 404
- `GET /loans/overdue` → 200 / 401
- `POST /session` with `{username, password}` → 204 / 401
- `DELETE /session` → 204

Reads of member data need a logged-in user. The book endpoints are public.

## Plan of work

Each unit ends with a commit and leaves the app buildable. Every proof listed is required before the next unit starts.

1. **U1 Design note and repo.** `git init`; `.gitignore` (target/, .idea/, *.iml, *.mv.db, *.trace.db, .env); `docs/design-note.md` (problem, users, roles, stories, ER, hard part, two risks); `docs/erd.md` (Mermaid). *Proof:* files committed and the design note reviewed by Adem.
2. **U2 Walking skeleton.**
   - Build: `pom.xml` with dev/prod profiles, `beans.xml`, `web.xml` 6.1 (cookie-config, error pages), `persistence.xml` (dev).
   - Runtime: a `deploy/` folder holding `wildfly-dev.cli` (H2 datasource) and `docker-compose.yml` (WildFly 41 + PostgreSQL 16 for prod rehearsal).
   - Login works end to end: User entity, repository, `AuthService`, `DemoDataSeeder`, `LoginServlet` and `LogoutServlet`, `AuthenticationFilter`, `RequestLoggingFilter`.
   - One end-to-end flow: list and create Category.
   *Proof:*
   - `mvn clean package` is green.
   - The WAR is deployed to a WildFly not started by the IDE.
   - Logging in as librarian/admin works, and a wrong password shows a message.
   - `/admin/*` redirects to login when logged out.
3. **U3 Domain and catalogue.** Book, Copy, Member and LoanPolicy entities plus their repositories, services and DTOs. Catalogue search uses named parameters with `LOWER(...) LIKE :q`. Admin CRUD for books and copies; member register and lookup; validation with field-level errors; error pages. *Proof:* search by title, author and category works in the browser; duplicate ISBN, barcode and email show "already taken"; a bad id shows the 404 page with no stack trace.
4. **U4 Hard part.** `LoanService.borrow/returnLoan/overdue`, the conditional updates, `@ApplicationException`, and the checkout, return and dashboard screens. *Proof:*
   - `LoanServiceTest` (Mockito) passes.
   - `LoanTransactionIT` passes: when the loan insert fails, the copy stays AVAILABLE.
   - `LoanConcurrencyIT` passes, both cases:
     - Two threads borrow the same copy: exactly one succeeds and one gets `CopyNotAvailableException`; one loan exists and the copy is ON_LOAN.
     - Two threads return the same loan: one completed loan, the copy is AVAILABLE, and both calls succeed.
   - **Mutation check:** temporarily swap in check-then-set code, watch `LoanConcurrencyIT` fail, restore it, and record the result in Surprises.
5. **U5 Security hardening.**
   - `CsrfFilter` (session token from SecureRandom, hidden field on every POST form, 403 on mismatch).
   - `changeSessionId()` on login; POST logout that invalidates the session.
   - `SecurityHeadersFilter`.
   - `CurrentUser` session bean with role checks in services.
   - Role filter for `/admin/*`.
   *Proof:* a librarian hitting `/admin/*` gets 403; a POST without the token gets 403; JSESSIONID changes across login; `docs/security.md` lists every check.
6. **U6 REST API.** `RestApplication`, resources, DTOs, `ExceptionMapper`s, a `ApiAuth` session guard, `docs/api.md`, and `http/library.http`. *Proof:* `LoanResourceTest` and `BookResourceTest` (resources called directly with a mocked service and request) assert 200/201/400/401/403/404/409; the `.http` collection runs against the deployed app; `docs/api.md` matches the real responses.
7. **U7 Tests complete.** `AuthServiceTest`, `MemberServiceTest`, `BookRepositoryIT`, and validation tests for bad input. Surefire includes `**/*IT.java`, so `mvn test` runs everything. *Proof:* `mvn clean test` is green; a one-sentence description of each test class is in the README.
8. **U8 Production.**
   - Prod profile: `persistence.xml` with `validate`.
   - `deploy/schema-postgresql.sql`.
   - `deploy/wildfly-prod.cli` (PostgreSQL driver module + `LibraryProdDS` from env vars `DB_URL`/`DB_USER`/`DB_PASSWORD`).
   - Run `mvn clean package -Pprod`, deploy to a clean WildFly 41 against PostgreSQL 16, and exercise the main flow.
   *Proof:* the server log shows the deploy with no ERROR; the checkout and return flow works on PostgreSQL; `PRODUCTION_CHECKLIST.md` has every box ticked with its evidence.
9. **U9 Docs and closeout.** README (all required sections, both run modes, default accounts, known limitations, scope choices for each bean, the hard-part trade-off, a request-path diagram), `AI_USAGE.md`, the Appendix C pass, and the tag `final-submission`. *Proof:* every Appendix C line is ticked; a fresh clone builds and runs from the README alone.

## Testing strategy checkpoint

- **Touched surfaces:**
  - Persistence and data model (7 entities, conditional updates).
  - Transactions and concurrency (borrow, return).
  - Auth (BCrypt, session, roles, CSRF) on both the web and REST paths.
  - REST contract.
  - Production config.
- **Risk class:** high (concurrency plus security-critical auth).
- **Required validation:**
  - Mockito unit tests for each service.
  - H2 `*IT` for the repository queries, borrow rollback, and the two-thread borrow and return.
  - Direct resource tests for every status code.
  - The `.http` collection against the deployed WAR.
  - A manual deploy on PostgreSQL.
  - The mutation check proving the concurrency test bites.
- **Deferred validation:** running the concurrency test against PostgreSQL is optional and manual (H2 is the automated gate); no automated in-container HTTP test, since the course has no Arquillian.
- **Release smoke required:** yes. `mvn clean package -Pprod`, deploy to a clean WildFly with PostgreSQL, then log in, check out, return twice, see the copy AVAILABLE, and confirm the log is clean.

## Idempotence and recovery

- The `deploy/*.cli` scripts use `if (outcome != success) of ...:read-resource` guards so they can be re-run.
- The seeder does nothing once users exist.
- To reset dev data, delete the H2 file (`~/library-dev.mv.db`).
- `docker compose down -v` gives a clean prod rehearsal.

## Open decisions

- None open. D1 and D2 were answered on 2026-12-27 (see Decision log).

## Progress

- [x] U1 · [x] U2 · [x] U3 · [x] U4 · [x] U5 · [x] U6 · [x] U7 · [x] U8 · [x] U9 (docs done; tag left to Adem)

**Resume here:** branch `main`, last commit "Add request collection, SQL bind log, time zone and documentation".
- Last proof: `./mvn-docker.sh clean package` → 92 tests, BUILD SUCCESS.
- A fresh clone in /tmp ran dev and prod: smoke test 37/37 on both, 0 ERROR lines in the server log.
- Waits on: Adem's review and filling in AI_USAGE.md.
- Next: tag `final-submission`.
- Don't rerun: the prod rehearsal unless the code changes.

### Appendix C pass (2026-12-27)
- [x] `mvn clean package` succeeds from a clean checkout. Proof: a fresh `git clone` in /tmp, 92 tests, WAR built.
- [x] The WAR deploys to a clean server and the main flow works. Proof: a clean WildFly 41 container, then `smoke-test.sh` 37/37.
- [x] The production profile runs against PostgreSQL. Proof: `-Pprod` WAR, PostgreSQL 16, `validate` passed, smoke test 37/37.
- [x] `hbm2ddl.auto` is not `update` in prod. It is `validate`.
- [x] 7 entities and 4 relationships (each one-to-many with its many-to-one inverse) are mapped.
- [x] Every query uses named parameters. Proof: grep of the repositories, `docs/sql-log.md`, `BookRepositoryIT` injection test.
- [x] Login, logout and both roles work. Proof: smoke test and `SecurityFiltersTest`.
- [x] Every protected operation is checked on the server, web and API. Proof: `Authz` in the services, 401/403 in `LoanApiTest` and the smoke test.
- [x] CSRF protection is on every state-changing form: `CsrfFilter` checks every non-API POST. The API is JSON-only (415).
- [x] Bad input produces a controlled message. Proof: 400 page and JSON, field errors, no stack trace (smoke test, `LoanApiTest`).
- [x] The hard part has a test that fails if the implementation is removed. Proof: the mutation checks (see Surprises).
- [x] `mvn test` passes.
- [x] `docs/api.md` matches the actual responses: they were captured from the running server, and the `.http` sequence was replayed with curl with the same statuses.
- [x] `PRODUCTION_CHECKLIST.md` is complete, with evidence.
- [~] `AI_USAGE.md` exists. Adem still has to fill in the "What I changed" and "What I learned" columns.
- [x] The README lets a classmate run the project: the fresh-clone run followed only the README commands.
- [x] No credentials, `target/` or IDE files are committed. Proof: `.gitignore`, `deploy/.env` ignored, password grep.
- [ ] Final commit tagged `final-submission`. Left to Adem.

## Surprises and discoveries

- The course PDFs show no pom.xml, no PostgreSQL setup, no CLI deploy, no session-fixation fix and no error pages; those are filled with standard Jakarta EE 11 and recorded above.
- Lab 4 uses persistence `version="3.1"`; the revision guide uses 3.2, which is correct for EE 11, so use 3.2.
- `import.sql` doesn't run under `hbm2ddl=update`; seeding uses the `@Singleton @Startup` bean instead.
- **Mutation check (U4):**
  - With the conditional claim replaced by "read status, then UPDATE", 8 of 8 concurrent borrows of one copy succeeded and 20 of the 21 borrow tests failed.
  - Without `returnedAt IS NULL`, 8 of 8 concurrent returns "succeeded" and the return test failed.
  - Both checks were run on 2026-12-27, and the real code was restored afterwards.
- WildFly's JSP engine doesn't resolve record components in EL. Fix: `ElConfigListener` registers `RecordELResolver`.
- WildFly runs Hibernate in strict JPA compliance, so aliased `JOIN FETCH` is rejected. Fix: an entity graph in `LoanRepository`.
- `SameSite` in `web.xml` `<cookie-config>` is ignored by Undertow. Fix: `WEB-INF/undertow-handlers.conf`.
- Malformed JSON came back as 500, caught by `LoanApiTest`. Fix: `ProcessingExceptionMapper` → 400.
- H2 under contention: the losing UPDATE waits for the row lock, then matches 0 rows, so no special exception translation was needed. The first run took 62 s once; later runs take about 4 s. The test PU uses `LOCK_TIMEOUT=5000`.
- On PostgreSQL, 8 parallel `POST /api/loans` for one copy gave 1 × 201 and 7 × 409.
- The user's shared `~/.m2` has root-owned folders from other projects, so `mvn-docker.sh` uses its own cache (`~/.cache/library-m2`).

## Decision log

- 2026-12-27: Conditional-update approach for borrow and return, chosen over a pessimistic lock or a retry (reasons above).
- 2026-12-27: Explicit service-layer role checks instead of `@RolesAllowed`, because the course has no realm configuration.
- 2026-12-27: Surefire runs `*IT` so that `mvn test` covers the H2 integration tests (R8).

- 2026-12-27 D1: No member login. The brief only names a librarian dashboard and an admin role, and R6 needs two roles. Adem: "member login if it's requested" — it isn't.
- 2026-12-27 D2: WildFly 41 + PostgreSQL 16 run in Docker under WSL; the Maven build also runs in Docker (WSL has no JDK). WildFly over Payara: the brief allows "WildFly 36+ or Payara 7+"; the course uses WildFly in every example (Ch1, the `java:jboss/datasources/...` JNDI names, jboss-cli on port 9990); the revision guide pins WildFly 41.0.0.Final; and the Payara version Ch1 mentions (6.x) is Jakarta EE 10, which doesn't meet "Payara 7+".

## Outcomes and retrospective

**Shipped:**
- All units, U1 to U9.
- 7 entities, 16 servlets, 5 filters, 4 JAX-RS resources and 4 exception mappers.
- 92 tests: 22 concurrency, 9 transaction, 5 repository, 33 service unit, 15 REST, 8 filter.
- Docker dev and prod deployments, a curl smoke test, an IntelliJ HTTP collection.
- Every document R12 requires, plus `docs/sql-log.md`.

**Not done:**
- The stretch goals: reservation queue, fines, CSV import.
- HTTPS. Documented as a limitation, with the `Secure` cookie step in the checklist.

**Left to Adem on purpose:**
1. Review the code until every line can be explained in the viva (checklist at the bottom of `AI_USAGE.md`).
2. Fill in the two personal columns of `AI_USAGE.md`.
3. Tag `final-submission` on the commit that is actually submitted.
4. Export the README to PDF for the LMS.

The tag was not created now because the brief asks for it on the *final* commit, and the AI usage log must be completed first. The brief also expects a commit history spread across the project window; that part is Adem's to manage.
