# AI usage log

Course policy: `Pedagogy/07_AI_Use_Policy.md` and section 9 of the project brief.

## Summary

This project was built with an AI coding assistant, **Claude (Anthropic) running in Claude Code**, on 2026-12-27. I gave it the project brief and the course chapters, labs and revision guide, and asked for a plan and a complete working project using only what the course teaches. The assistant:
- wrote the plan, the design note, all the source code, the tests, the deployment scripts and the documentation;
- ran the build, the tests and the deployments.

I'm logging that use in full here, as the policy asks. My own review, changes and the understanding I'm responsible for in the viva are recorded in the last two columns, which **I fill in myself**.

> **Status:** the AI-generated work is complete. The "What I changed" and "What I learned" columns below are still to be completed by me (Adem) as I review each part. Until a row is filled, I have not yet reviewed that part.

## Log

| Date | Task | Prompt (summary) | What the AI gave | What I changed | What I learned |
|---|---|---|---|---|---|
| 2026-12-27 | Read the brief and course material, plan | "Read the assignment PDF, I'm Adem Ngazzou (Library Loan Management); use what the course teaches; make a goal and a plan" | Summary of the course conventions (WildFly, JSP/JSTL, EJB/CDI, JPA, JAX-RS, jBCrypt, JUnit/Mockito/H2); execution plan `docs/plans/library-loan/`; choice of WildFly over Payara (brief allows both; the course and revision guide use WildFly 41) | Decided: no member login (not in the brief); run on Docker | |
| 2026-12-27 | Design note, ER diagram | (same session) | `docs/design-note.md`, `docs/erd.md` | | |
| 2026-12-27 | Build configuration | (same session) | `pom.xml` (dev/prod profiles), `persistence.xml` ×3, `web.xml`, `beans.xml`, `mvn-docker.sh` | | |
| 2026-12-27 | Entities and repositories | (same session) | 7 entities, 7 repositories; conditional UPDATEs for borrow and return | | |
| 2026-12-27 | Services (the hard part) | (same session) | `LoanService` (transactional borrow, idempotent return), other services, `Authz`, exceptions with `@ApplicationException`, `CheckoutDesk`, `DemoDataSeeder` | | |
| 2026-12-27 | Web layer | (same session) | Servlets, 5 filters (CSRF, auth, errors, headers, logging), JSPs, CSS | | |
| 2026-12-27 | REST API | (same session) | Resources, DTOs, exception mappers, `http/library.http` | | |
| 2026-12-27 | Deployment | (same session) | Docker images for WildFly dev and prod, PostgreSQL schema, `smoke-test.sh` | | |
| 2026-12-27 | Tests | (same session) | 92 tests: concurrency, rollback, unit, REST, filters; mutation check of the hard part | | |
| 2026-12-27 | UI redesign "Bookcloth & spines" | "Make the design really better" (librarian desk first, designer chooses the direction) | `PRODUCT.md`, new `style.css`, rail layout in `header.jsp`, spine shelf tag `WEB-INF/tags/shelf.tag`, restyled JSPs, shelf data in `CheckoutServlet`/`ReturnServlet`; reviewed by Codex (PR #1) and fixed | Chose the direction (bookcloth & spines) from the options shown | |
| 2026-12-27 | Documentation | (same session) | README, `docs/api.md`, `docs/security.md`, `docs/sql-log.md`, this file's structure, `PRODUCTION_CHECKLIST.md` | | |

## Problems found while building (useful for the viva)

The assistant hit these problems during the build and fixed them. Each one is worth understanding:
1. **JSP EL could not read Java records.** WildFly's JSP engine doesn't register `RecordELResolver`, so `${book.title}` printed nothing. Fix: `ElConfigListener` registers it at startup.
2. **"Aliased fetch join" error.** WildFly runs Hibernate in strict JPA mode, which forbids `JOIN FETCH l.copy c`. Fix: an entity graph in `LoanRepository.withDetails`.
3. **Static method on an EJB** (warning WFLYEJB0131). Fix: BCrypt moved to the plain utility class `PasswordHasher`.
4. **Malformed JSON returned 500.** `LoanApiTest` caught it. Fix: `ProcessingExceptionMapper` → 400.
5. **`SameSite` in `web.xml` was ignored by WildFly.** Fix: `WEB-INF/undertow-handlers.conf`.
6. **Docker volume owned by root** prevented WildFly from starting. Fix: create the data directory in the image.

## Before the viva (from the brief: "If you cannot explain a line of code you submitted, remove it or learn it")

Parts to be able to explain without notes:
- [ ] `LoanService.borrow` and `returnLoan`, and the two conditional UPDATEs in `CopyRepository` and `LoanRepository`: why one statement is safe and "read then write" is not.
- [ ] What happens when two librarians borrow the last copy at the same moment, and when they return the same loan.
- [ ] Why `@ApplicationException(rollback = true)` is needed on `LibraryException`.
- [ ] Why each scope: `@Stateless` services, `@SessionScoped CheckoutDesk`, `@Singleton @Startup DemoDataSeeder`.
- [ ] Where authorisation happens on the REST path (`ApiSession` → service → `Authz` → `LibraryExceptionMapper`).
- [ ] CSRF: how `CsrfFilter` works, and why the JSON API is not covered by it.
- [ ] The dev and prod persistence units, `validate` vs `update`, and where the credentials come from.
- [ ] What `LoanConcurrencyIT` does, and how the mutation check proved it.
