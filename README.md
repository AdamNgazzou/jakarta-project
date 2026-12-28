# Library Loan Management

[![Build and test](https://github.com/AdamNgazzou/jakarta-project/actions/workflows/build.yml/badge.svg)](https://github.com/AdamNgazzou/jakarta-project/actions/workflows/build.yml)

Jakarta EE course project 2026, Project 3. Author: **Adem Ngazzou**.

**Ready-to-use files** are in the [`submission/`](submission/) folder:
- [`library.war`](submission/library.war): the application, ready to deploy on a WildFly server.
- [`README.pdf`](submission/README.pdf): this document as a PDF.

The same files are also attached to the [latest release](https://github.com/AdamNgazzou/jakarta-project/releases/latest).

---

## 1. What the application does

1. A university department library used to track its books in a spreadsheet; this web application replaces it.
2. **Visitors** can search the catalogue and see whether a copy of a book is on the shelf.
3. **Librarians** lend copies to members, take them back, register members and see which loans are late.
4. **Administrators** also manage the books, copies, categories, staff accounts and loan rules.
5. The application stays correct even when two librarians act on the same copy at the very same moment: a copy is never lent twice, and a return is never counted twice.

There are two ways to use it:
- **Web pages**, for people in a browser.
- **A REST API**, for programs. It sends and receives JSON data.

Both use the same business code underneath, so the same rules apply everywhere.

---

## 2. Who can do what

| Role | Needs an account? | What they can do |
|---|---|---|
| **Visitor** | No | Search books by title, author or category. See each copy and whether it is available. |
| **Librarian** | Yes | Everything a visitor can do, plus: register and find members, see a member's loan history, lend a copy, take a copy back, see late loans. |
| **Administrator** | Yes | Everything a librarian can do, plus: add and edit books, add copies, mark a copy as lost, create categories, deactivate members, create staff accounts, change the loan period and the loan limit. |

Members (the people who borrow books) do **not** log in. Librarians manage them. The project brief does not ask for a member login.

### Test accounts (development only)

These accounts exist only in the development setup. They are for testing and must never exist on a real server.

| Username | Password | Role |
|---|---|---|
| `librarian` | `librarian-test-pw` | Librarian |
| `admin` | `admin-test-pw` | Administrator |

The development setup also loads sample data:
- 4 categories, 8 books and 19 copies;
- 3 members, numbered `M-00001` to `M-00003`.

A copy's barcode is the last 4 digits of its book's ISBN plus `-C1`, `-C2`, and so on. For example, `3610-C1` is the first copy of *Design Patterns*.

---

## 3. The main idea: books, copies and loans

### A book is not a copy

The library can own **4 copies** of the same book. The application stores:
- the **book** (title, author, ISBN, category), once;
- each **copy** (its own barcode), with a status: **available**, **on loan** or **lost**;
- each **loan**: which copy, which member, the date it was lent, the date it is due back, and the date it was returned.

### Lending a copy safely

Lending happens in **3 steps**, inside one **transaction**: the database applies all 3 steps together, or none of them.

1. Check that the member may borrow: their account is active and they have fewer loans than the limit.
2. Mark the copy as **on loan**, but only if it is still **available**.
3. Create the loan, with its due date.

If step 3 fails, step 2 is cancelled too, so the copy never ends up "on loan" without a loan.

**The tricky case:** two librarians click *Lend* for the same copy at the same moment.
- A naive program first **reads** "available", then **writes** "on loan". Both librarians could read "available" before either writes, and the copy would be lent twice.
- This application never does "read, then write". Step 2 is **one single database command** that checks and changes at the same time:

  ```sql
  UPDATE Copy SET status = ON_LOAN  WHERE id = :id  AND status = AVAILABLE
  ```

- The database lets only one of the two commands change the row. The first librarian gets "1 row changed" and the loan is created. The second gets "0 rows changed" and sees the message **"this copy is not available"**.

### Returning a copy, even twice

A return closes the loan with one command:

```sql
UPDATE Loan SET returnedAt = now  WHERE id = :id  AND returnedAt IS NULL
```

- The first return changes 1 row: the loan is closed and the copy goes back on the shelf.
- A second return of the same loan (a double click, or a second librarian at the same moment) changes 0 rows. It is told **"already returned"** and nothing changes.

Doing the same action twice with the same result is called **idempotent**.

### How we know it works

Automated tests start **8 librarians at the same time** (8 threads), all lending the same copy:
- exactly **one** succeeds, and the other 7 are refused;
- the same test with 8 simultaneous returns closes the loan exactly **once**.

To prove the test really detects the problem, the safe command was temporarily replaced by the naive "read, then write" version. **All 8 lends then succeeded** and the test failed, as it should. On the real PostgreSQL database, 8 simultaneous requests also gave 1 success and 7 refusals.

---

## 4. Run the application on your computer (development)

### What you need

- **Docker**: Docker Desktop on Windows or Mac, or Docker on Linux.
- **git**

Java and Maven are **not** needed: the script `mvn-docker.sh` runs them inside Docker.

### Steps

```bash
# 1. Download the project
git clone https://github.com/AdamNgazzou/jakarta-project.git
cd jakarta-project

# 2. Build the application and run all 92 tests -> creates target/library.war
./mvn-docker.sh clean package          # (if Java 21 and Maven are installed: mvn clean package)

# 3. Start a fresh WildFly server with the application on it
docker compose -f deploy/docker-compose.yml --profile dev up --build -d

# 4. Wait about 30 seconds, then open in your browser:
#    http://localhost:8080/library/
```

To watch the server start: `docker logs -f library-wildfly-dev-1`. It is ready when the log shows `Deployed "library.war"`.

To stop it: `docker compose -f deploy/docker-compose.yml --profile dev down`. Add `-v` to also delete the test data.

**What this setup does:**
- It starts the official **WildFly 41** server image, with nothing else installed.
- It connects the application to an **H2** database, a small database stored in a single file.
- It loads the sample data and the two test accounts.

**Quick check:** `deploy/smoke-test.sh` clicks through the whole application automatically (logging in, lending, returning, the API) and reports **40 checks**.

### Without Docker (WildFly installed by hand, e.g. on Windows)

1. Install Java 21 and Maven, then download **WildFly 41.0.0.Final** from wildfly.org and unzip it into a folder **without spaces** in its path.
2. Create the database connection once:
   `<wildfly>/bin/jboss-cli.sh --file=deploy/wildfly-dev/configure.cli` (on Windows: `jboss-cli.bat`).
3. Build: `mvn clean package`. Then copy `target/library.war` into `<wildfly>/standalone/deployments/`.
   You can also use the ready-made [`submission/library.war`](submission/library.war).
4. Set the environment variable `LIBRARY_SEED_DEMO=true` (it loads the test data), then start `<wildfly>/bin/standalone.sh` (or `standalone.bat`).
5. Open http://localhost:8080/library/

---

## 5. Run it on a real server (production, with PostgreSQL)

In production the application uses a **PostgreSQL** database instead of H2.

```bash
# 1. Create your secrets file from the template, then edit the passwords in it
cp deploy/.env.example deploy/.env

# 2. Build the production version
./mvn-docker.sh clean package -Pprod

# 3. Start PostgreSQL and a fresh WildFly server
docker compose -f deploy/docker-compose.yml --profile prod up --build -d
```

**What is different from development:**

| | Development | Production |
|---|---|---|
| Database | H2 (one file) | PostgreSQL 16 |
| Database tables | created automatically | created once by `deploy/postgres/schema-postgresql.sql` |
| Can the app change the tables? | yes (`update`) | **no** (`validate`): it only checks the tables match, and refuses to start if they don't |
| Passwords | test values | read from environment variables in `deploy/.env`, which is **never** stored in git |
| Test accounts and sample data | yes | **no**. One administrator is created from `deploy/.env` on the first start. |

**After the first start:**
1. Log in as that administrator.
2. Create real staff accounts on the *Staff accounts* page.
3. Disable the first administrator account.

The full list of production checks, including database **backup and restore**, is in [`PRODUCTION_CHECKLIST.md`](PRODUCTION_CHECKLIST.md).

**Without Docker:**
1. Create the tables with `psql -f deploy/postgres/schema-postgresql.sql`.
2. Download the PostgreSQL driver `postgresql-42.7.15.jar` and change the path in `deploy/wildfly-prod/configure.cli` to point at it.
3. Run that script with `jboss-cli`.
4. Set the variables `DB_URL`, `DB_USER` and `DB_PASSWORD`.
5. Deploy the production WAR.

---

## 6. Tests

```bash
./mvn-docker.sh test          # or: mvn test
```

This runs **92 automatic tests** in about 40 seconds. No server or database needs to be running: the database tests use a temporary **in-memory H2 database**. The tests also run on GitHub after every change (the green **Build and test** badge at the top of this page).

| Test class | What it checks, in one sentence |
|---|---|
| `LoanConcurrencyIT` | When 2 or 8 librarians lend the same copy at the same moment, exactly one succeeds; when 8 return the same loan, it is closed exactly once. |
| `LoanTransactionIT` | If creating the loan fails, the copy goes back to "available"; plus double returns, the loan limit, deactivated members, lost copies and late dates, against a real database. |
| `BookRepositoryIT` | Catalogue search really works on a database: by title, author and category, with correct copy counts, and a search text can never act as an SQL command. |
| `LoanServiceTest` | The lending and return rules, step by step, without a database (the data layer is simulated with Mockito). |
| `AuthServiceTest` | Login accepts the right password and refuses wrong, unknown or disabled accounts; passwords are stored scrambled with BCrypt. |
| `CatalogServiceTest` | Only administrators can change the catalogue; bad input gives a clear message per field; a duplicate ISBN or barcode is refused. |
| `MemberServiceTest` | Members get numbers like `M-00042`; an email address can only be registered once; only administrators can deactivate a member. |
| `UserAdminServiceTest` | Staff passwords are only stored scrambled; a username can only be used once; an administrator cannot disable their own account. |
| `LoanApiTest` | The loans API answers with the right status codes (201, 400, 401, 403, 404, 409, 415) and never shows internal error details. |
| `BookApiTest` | The public books API returns the right data in JSON, and a clear 404 for an unknown book. |
| `SecurityFiltersTest` | A form sent without its security token is refused, and a librarian cannot open the administrator pages. |

---

## 7. The REST API (for programs)

Base address: `http://localhost:8080/library/api`. Data is sent and received as JSON.

| Method | Address | Who may call it | What it does |
|---|---|---|---|
| GET | `/books?q=…&category=…` | anyone | search books |
| GET | `/books/{id}` | anyone | one book |
| GET | `/books/{id}/copies` | anyone | the copies of a book and their status |
| POST / DELETE | `/session` | anyone | log in / log out |
| POST | `/loans` | staff | lend a copy (201 when created, 409 if the copy is not available) |
| GET | `/loans/{id}`, `/loans/overdue` | staff | one loan / all late loans |
| PUT | `/loans/{id}/return` | staff | return a copy (safe to repeat) |
| GET | `/members/{id}`, `/members/{id}/loans` | staff | a member / their loan history |

- **Details, with real example answers:** [`docs/api.md`](docs/api.md).
- **Ready-to-run requests:** [`http/library.http`](http/library.http), for IntelliJ's HTTP client.

**What the status codes mean:**

| Code | Meaning |
|---|---|
| 200 | OK |
| 201 | Created |
| 204 | Done, nothing to return |
| 400 | Your input is wrong |
| 401 | Please log in |
| 403 | You are not allowed |
| 404 | Not found |
| 409 | Conflicts with the current state (for example, the copy is already on loan) |
| 415 | Wrong data format |

---

## 8. How the code is organised

The code is split into **layers**. Each layer only talks to the one below it.

```
  Browser                         Program (API client)
     │                                    │
     ▼                                    ▼
  Web layer                        API layer
  (servlets + JSP pages)           (JAX-RS resources)        ← read the request, send the answer
     └────────────────┬───────────────────┘
                      ▼
            Service layer (EJB)      ← business rules, permission checks, transactions
                      ▼
            Repository layer         ← the ONLY place that talks to the database
                      ▼
            Database: H2 (development) or PostgreSQL (production)
```

Before reaching the web layer, each request passes through **filters**, in this order:
1. log the request;
2. add browser security headers;
3. turn errors into clear pages;
4. check the login for staff pages;
5. check the form security token.

### The main classes and why they have this "scope"

A **scope** says how long an object lives and who shares it.

| Class | Scope | Why |
|---|---|---|
| The 6 services (`LoanService`, `CatalogService`, `MemberService`, `AuthService`, `UserAdminService`, `PolicyService`) | `@Stateless` | They keep no memory between calls, so the server can reuse any instance for any request. Each method that changes data runs as one **transaction** (`@Transactional`). |
| The 7 repositories (`BookRepository`, `CopyRepository`, `LoanRepository`, …) | `@Stateless` | Same reason. They are the only classes that use the database (`EntityManager`), always with **named parameters**, never by gluing text together. |
| `CheckoutDesk` | `@SessionScoped` | A librarian chooses a member once, then lends several copies one after another. The chosen member must be remembered between those requests, for this librarian only. |
| `DemoDataSeeder` | `@Singleton @Startup` | Runs exactly once when the server starts, as a single instance, to create the sample data. |

Business errors ("not found", "already taken", "not available") are Java exceptions marked `@ApplicationException(rollback = true)`. They cancel the transaction **and** reach the web and API layers unchanged, so those layers can show the right message and status code.

### The data

There are **7 tables**: categories, books, copies, members, loans, the loan policy and staff users. They are linked like this:
- a **category** has many **books**;
- a **book** has many **copies**;
- a **copy** has many **loans** over time;
- a **member** has many **loans**.

The diagram is in [`docs/erd.md`](docs/erd.md), and the design reasoning is in [`docs/design-note.md`](docs/design-note.md).

---

## 9. Security, in short

- **Passwords:** stored only as **BCrypt** hashes, a one-way scramble. Even the database owner cannot read them.
- **Login:** gives a fresh session, so an old stolen session ID is useless. **Logout** destroys the session on the server.
- **Permissions:** checked **on the server, in the service layer**, for both the web pages and the API. Hiding a button is never the only protection.
- **Forms:** every form carries a secret **CSRF token**, so another website cannot submit forms in a librarian's name.
- **Escaping:** everything users type is escaped before display, so typed HTML or JavaScript is shown as plain text.
- **Errors:** users never see technical error details or stack traces.
- **Secrets:** no password is stored in the code or in git.

Where each check lives in the code: [`docs/security.md`](docs/security.md).

---

## 10. Known limitations

- **No HTTPS** in the provided setup. On a real server, put it behind HTTPS and switch on the `Secure` cookie option, as described in the checklist.
- **Members cannot log in** to see their own loans; the brief does not ask for it.
- **Not done** (optional "stretch" goals): fines, a reservation queue, importing the old spreadsheet. Late loans are shown on screen; no emails are sent.
- **Rare duplicate case:** if two administrators add a book with the same ISBN at the exact same instant, the database still refuses the duplicate, but that person sees a general error page instead of the friendly "already taken" message.
- **Nothing is deleted:** books, categories and members are never removed. Copies are marked "lost" and members "deactivated", so the loan history stays complete.
- **The "two librarians at once" test runs automatically on H2.** On PostgreSQL it was checked by hand (8 simultaneous requests: 1 success, 7 refusals).
- **One time zone:** dates use the server's time zone (`Africa/Tunis`), since the library has a single location.

---

## 11. Glossary

| Word | Meaning |
|---|---|
| **Jakarta EE** | The standard Java toolkit for business web applications. This project uses version 11. |
| **WildFly** | The server program that runs the application (version 41). |
| **WAR file** | The packaged application, a single file you put on the server (`library.war`). |
| **Maven** | The tool that compiles the code, runs the tests and builds the WAR. |
| **Docker** | Runs programs (the server, the database) in isolated "containers", so nothing has to be installed by hand. |
| **Servlet / JSP / JSTL** | Servlets receive the browser's requests; JSP pages produce the HTML; JSTL provides the tags used inside JSP pages instead of Java code. |
| **EJB** | A Java class managed by the server, which adds transactions and permission checks around it. |
| **JPA / Hibernate** | Turns Java objects into database rows and back. **JPQL** is its query language. |
| **H2 / PostgreSQL** | Two databases: H2 is tiny and used for development and tests; PostgreSQL is used in production. |
| **REST API / JSON** | A way for programs to use the application over HTTP; JSON is the text format of the data. |
| **Transaction** | A group of database changes applied all together, or not at all. |
| **Idempotent** | Doing it twice has the same result as doing it once (like returning a copy twice). |
| **DTO** | A small data object sent to the pages or the API, instead of the internal database object. |
| **BCrypt** | A slow, one-way way to scramble passwords, so they cannot be recovered. |
| **CSRF token** | A secret value in each form that proves the form came from this site. |
| **Smoke test** | A quick end-to-end check that the main features work on a running server. |

---

## 12. Where things are

```
submission/            library.war (ready to deploy) and README.pdf
docs/                  design note, data diagram (erd.md), API (api.md), security (security.md),
                       SQL log example (sql-log.md), plans/ (how the work was planned)
deploy/                Docker setup for development and production, database schema, smoke test
http/                  ready-to-run API requests (IntelliJ HTTP client)
src/main/java/com/course/library/
    model/             the database objects (entities)
    repository/        database access (the only place with queries)
    service/           business rules, permissions, transactions
    dto/               the data objects sent to pages and the API
    web/               servlets and filters (web pages)
    rest/              the REST API
src/main/webapp/       JSP pages, the spine shelf tag, the stylesheet
src/test/              the 92 automatic tests
PRODUCTION_CHECKLIST.md   production checks, with evidence
AI_USAGE.md               how AI was used in this project
PRODUCT.md                who the interface is for (used for the design)
```
