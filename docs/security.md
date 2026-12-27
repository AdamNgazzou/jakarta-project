# Security note: where each check happens

## Principle

Every protected operation is checked **in the service layer**: `Authz.requireStaff(actor)` or `Authz.requireAdmin(actor)` is the first line of each protected service method.

Both front doors call the same services:
- servlets for the web pages;
- JAX-RS resources for the API.

So one rule covers both, and a forgotten filter mapping or a hidden button cannot open a hole. The filters and the JSP `<c:if>` checks are extra layers for a better user experience, not the guarantee.

Why explicit checks rather than `@RolesAllowed`: `@RolesAllowed` only works when the server knows the caller, which needs a WildFly security realm. This project uses the course's session login (Lab 6), so the server doesn't know the caller, and `@RolesAllowed` would silently do nothing. The explicit checks are visible, testable with Mockito, and behave the same in both doors.

## Checks, by layer

| What | Where | Protects against |
|---|---|---|
| Password hashing | `PasswordHasher` (jBCrypt, cost 12, random salt) | Stolen database revealing passwords |
| Login | `AuthService.authenticate`: BCrypt check; disabled accounts refused; an unknown user still runs one BCrypt check | Password guessing by timing, use of disabled accounts |
| Fresh session on login | `LoginServlet.doPost`, `SessionResource.login`: `old.invalidate()` then `getSession(true)` | Session fixation |
| Logout | `LogoutServlet` (POST + CSRF), `DELETE /api/session`: `session.invalidate()` | Reuse of a session after logout |
| Session contents | `SessionUser` record (id, username, role); the `User` entity and its hash never go in the session | Leaking the password hash |
| Who may do what | `Authz` called by `LoanService`, `MemberService`, `CatalogService` (admin writes), `UserAdminService`, `PolicyService` | Any request, web or API, doing more than its role allows |
| Staff pages | `AuthenticationFilter` on `/librarian/*` and `/admin/*`: anonymous → redirect to `/login`; non-admin on `/admin/*` → 403 | Reaching staff pages without logging in |
| API identity | Resources read the caller with `ApiSession.currentUser` (`getSession(false)`); the service decides 401 or 403 | API calls without a session or with the wrong role |
| CSRF (web) | `CsrfFilter`: 32-byte SecureRandom token per session, hidden `csrfToken` field on every POST form, constant-time comparison, 403 on mismatch | Another site submitting forms with the librarian's cookie |
| CSRF (API) | Write endpoints `@Consumes(application/json)` (a form post gets 415); cookie `SameSite=Lax` (`WEB-INF/undertow-handlers.conf`); no CORS headers sent | Cross-site requests to the API |
| Cookie flags | `web.xml` `<cookie-config>`: `HttpOnly`; `Secure` to be enabled behind HTTPS (see the checklist) | Script access to the session cookie |
| Output escaping | Every user-supplied value in JSPs goes through `<c:out>` or `fn:escapeXml`; no scriptlets | Stored or reflected XSS |
| Browser hardening | `SecurityHeadersFilter`: `Content-Security-Policy: default-src 'self'`, `X-Frame-Options: DENY`, `nosniff` | Injected scripts, clickjacking |
| SQL injection | Every query is JPQL with named parameters, in the repositories only; `BookRepositoryIT.searchTextIsAParameterNotSql` | SQL injection |
| Errors | `error.jsp` shows details only for 4xx and our own messages; `UnexpectedExceptionMapper` returns 500 with a reference number only | Stack traces and internals reaching users |
| Credentials | No password in the code or repository: production DB credentials come from the environment (`deploy/.env`, git-ignored); the production admin is created from environment variables on first start | Secrets in git |

## "Not found", "not yours", "already taken"

- **Not found:** `NotFoundException` → 404 page or JSON.
- **Not yours:** staff see all members by design, so this maps to the role rule: a librarian on an admin action gets 403 (`ForbiddenException`). An anonymous caller gets 401 or the login page.
- **Already taken:** duplicate ISBN, barcode, email or username, and a copy already on loan, all give `ConflictException` → 409. On forms, the message is shown next to the field.

## Tested by

- `SecurityFiltersTest`: CSRF missing, wrong or absent token; librarian blocked from `/admin/*`.
- `AuthServiceTest`: wrong password, unknown user, disabled account, BCrypt salt and cost.
- `LoanServiceTest.borrowRequiresALoggedInStaffMember`, and the role tests in `CatalogServiceTest`, `MemberServiceTest` and `UserAdminServiceTest`.
- `LoanApiTest`: 401, 403 and 415 through the real JAX-RS runtime.
- `deploy/smoke-test.sh`, run against the running server (dev and PostgreSQL): login without a CSRF token gives 403, the session id changes at login, the old session is rejected after logout, and a librarian on an admin page gets 403.
