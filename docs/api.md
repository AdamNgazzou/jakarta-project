# REST API

Base URL: `http://localhost:8080/library/api`. JSON in, JSON out. Every response body is a DTO (`com.course.library.dto`), never a JPA entity.

The API uses the same service layer as the web pages, so the same rules and the same role checks apply to both.

- **Request collection:** `http/library.http` (IntelliJ HTTP Client). Select the `dev` environment, then *Run All*. Each request asserts its status code.
- **Real examples:** the responses below were captured from the running dev deployment, with demo data.

## Authentication

The API uses the same **session login** as the web pages.
1. `POST /api/session` with a username and password. The response carries a `JSESSIONID` cookie.
2. Send that cookie on later calls. The IntelliJ client and browsers do this automatically; with curl, use `-c jar -b jar`.

| Who | Can call |
|---|---|
| anyone | `GET /books…`, `POST /session` |
| `LIBRARIAN` or `ADMIN` | everything else |

- No session → **401**. Logged in with a role that is not allowed → **403**. The check lives in the service layer (`Authz`), not in the resource classes; see `docs/security.md`.
- **CSRF:** write endpoints only accept `Content-Type: application/json`, and a form post gets **415**. Cross-site HTML forms cannot send JSON, and the cookie is `SameSite=Lax`.

## Error body

Every error, ours or JAX-RS's own (unknown path, wrong method, wrong content type, bad JSON), has the same shape:

```json
{"status": 409, "error": "Conflict", "message": "Copy 3610-C1 is not available (it is on loan)"}
```

Validation errors add `fields`:

```json
{"status": 400, "error": "Bad Request", "message": "Please correct the highlighted fields",
 "fields": {"copyId": "copyId is required"}}
```

An unexpected failure, such as a database outage, returns `500` with only a reference number, for example `"Unexpected error (ref 5aa51a0e)"`. The details go to the server log under that reference, never to the client.

## Endpoints

| Method | Path | Auth | Success | Errors |
|---|---|---|---|---|
| GET | `/books?q=&category=` | public | 200 list | — |
| GET | `/books/{id}` | public | 200 | 404 |
| GET | `/books/{id}/copies` | public | 200 list | 404 |
| POST | `/session` | public | 200 user | 401 |
| DELETE | `/session` | — | 204 | — |
| POST | `/loans` | staff | 201 + `Location` | 400, 401, 403, 404, 409, 415 |
| GET | `/loans/{id}` | staff | 200 | 401, 403, 404 |
| PUT | `/loans/{id}/return` | staff | 200 | 401, 403, 404 |
| GET | `/loans/overdue` | staff | 200 list | 401, 403 |
| GET | `/members/{id}` | staff | 200 | 401, 403, 404 |
| GET | `/members/{id}/loans` | staff | 200 list | 401, 403, 404 |

A non-numeric `{id}` doesn't match any route, so it returns 404.

---

### GET /books?q={text}&category={categoryId}

Case-insensitive search on title **or** author. Both parameters are optional; without them, every book is returned. The copy counts ignore copies marked lost.

```
GET /api/books?q=patterns  ->  200
[{"author":"Erich Gamma et al.","availableCopies":4,"category":"Software Engineering","categoryId":1,
  "id":1,"isbn":"9780201633610","publicationYear":1994,"title":"Design Patterns","totalCopies":4}, ...]
```

### GET /books/{id}

```
GET /api/books/1       ->  200  {"id":1,"title":"Design Patterns", ... ,"availableCopies":4,"totalCopies":4}
GET /api/books/999999  ->  404  {"error":"Not Found","message":"Book 999999 does not exist","status":404}
```

### GET /books/{id}/copies

Each physical copy, with its status (`AVAILABLE`, `ON_LOAN` or `LOST`). `dueDate` is present only while the copy is on loan.

```
GET /api/books/1/copies  ->  200
[{"barcode":"3610-C1","bookId":1,"bookTitle":"Design Patterns","id":1,"status":"AVAILABLE"}, ...]
```

### POST /session · DELETE /session

```
POST /api/session  {"username":"librarian","password":"wrong"}
  ->  401  {"error":"Unauthorized","message":"Invalid username or password","status":401}

POST /api/session  {"username":"librarian","password":"librarian-test-pw"}
  ->  200  {"id":1,"role":"LIBRARIAN","username":"librarian"}       (+ Set-Cookie: JSESSIONID=...; HttpOnly; SameSite=Lax)

DELETE /api/session  ->  204      (later calls with the old cookie get 401)
```

A successful login always starts a **new** session (session fixation defence).

### POST /loans: borrow a copy

Body: `{"copyId": <id>, "memberId": <id>}`

It runs as one transaction:
1. Lock the member and check they are active and under the loan limit.
2. Claim the copy only if it is `AVAILABLE` (a single conditional UPDATE).
3. Create the loan, with `dueDate = today + loan period`.

If anything fails, nothing is kept.

```
(no session)                     ->  401  {"error":"Unauthorized","message":"Please log in","status":401}
{"memberId":1}                   ->  400  {"error":"Bad Request","fields":{"copyId":"copyId is required"},
                                           "message":"Please correct the highlighted fields","status":400}
{not json                        ->  400  {"error":"Bad Request","message":"The request body is not valid JSON for this endpoint","status":400}
{"copyId":1,"memberId":1}        ->  201  Location: http://localhost:8080/library/api/loans/1
   {"barcode":"3610-C1","bookId":1,"bookTitle":"Design Patterns","borrowedAt":"2026-12-27T16:02:42.451306",
    "checkedOutBy":"librarian","copyId":1,"daysOverdue":0,"dueDate":"2027-01-10","id":1,"memberId":1,
    "memberName":"Sara Ben Ali","memberNo":"M-00001","open":true}
{"copyId":1,"memberId":2}        ->  409  {"error":"Conflict","message":"Copy 3610-C1 is not available (it is on loan)","status":409}
```

Other refusals:
- **404:** unknown copy or member.
- **409:** the member is deactivated (`"... is deactivated and cannot borrow"`), or the member is at the limit (`"... already has 5 loans (limit 5)"`).

When two requests borrow the last copy at the same time, exactly one gets 201 and the other gets 409. Measured on the PostgreSQL deployment, 8 parallel requests gave 1 × 201 and 7 × 409.

### PUT /loans/{id}/return: return a copy (idempotent)

PUT because calling it twice leaves the same state. The first call closes the loan and puts the copy back on the shelf. Any later call, or a simultaneous one, changes nothing and returns `"alreadyReturned": true` with the original return time and librarian.

```
PUT /api/loans/1/return  ->  200
{"alreadyReturned":false,"loan":{"id":1, ... ,"open":false,"returnedAt":"2026-12-27T16:02:43.572925","returnedBy":"librarian"}}

PUT /api/loans/1/return  ->  200
{"alreadyReturned":true,"loan":{"id":1, ... ,"open":false,"returnedAt":"2026-12-27T16:02:43.572925","returnedBy":"librarian"}}

PUT /api/loans/999999/return  ->  404  {"error":"Not Found","message":"Loan 999999 does not exist","status":404}
```

### GET /loans/{id} · GET /loans/overdue

`overdue` returns the open loans whose due date is before today, oldest first, each with `daysOverdue`. A loan due today is not overdue.

```
GET /api/loans/overdue  ->  200  []
```

### GET /members/{id} · GET /members/{id}/loans

`loans` returns the full loan history, newest first, with both open and returned loans.

```
GET /api/members/1  ->  200
{"active":true,"email":"sara.benali@example.edu","fullName":"Sara Ben Ali","id":1,"memberNo":"M-00001",
 "openLoans":0,"registeredOn":"2026-12-27"}

GET /api/members/1/loans  ->  200  [{"id":1,"barcode":"3610-C1", ... ,"open":true}]
```

## The same calls with curl

```bash
B=http://localhost:8080/library/api
curl -s "$B/books?q=patterns"
curl -s -c jar -b jar -X POST -H 'Content-Type: application/json' \
     -d '{"username":"librarian","password":"librarian-test-pw"}' "$B/session"
curl -s -c jar -b jar -X POST -H 'Content-Type: application/json' -d '{"copyId":1,"memberId":1}' "$B/loans"
curl -s -c jar -b jar -X PUT "$B/loans/1/return"
curl -s -c jar -b jar -X PUT "$B/loans/1/return"      # alreadyReturned: true
curl -s -c jar -b jar -X DELETE "$B/session"
```
