# Design note — Library Loan Management

Author: Adem Ngazzou · Jakarta EE 2026 · Project 3

## Problem

The department library runs on a spreadsheet. Nobody knows which physical copy is where, who has what, or which loans are overdue. Librarians argue with borrowers because there is no record. The system replaces the spreadsheet with a loan tracker. It records every copy and every loan, and it makes the two operations that matter (checking a copy out and taking it back) safe, even when two librarians click at the same time.

## Users and roles

| Who | Login | Can do |
|---|---|---|
| Anyone (visitor) | no | Search the catalogue by title, author or category; see a book's copies and how many are available |
| Librarian (`LIBRARIAN`) | yes | Register and look up members, see a member's loan history, check a copy out, process a return, see overdue loans |
| Admin (`ADMIN`) | yes | Everything a librarian can do, plus manage books, copies, categories, members (deactivate), staff accounts, and the loan policy (loan period, max loans) |

Members (the borrowers) are records managed by staff, not accounts. The brief does not ask for a member login.

## User stories

1. As a visitor, I search "patterns" and see matching books with the number of available copies.
2. As a librarian, I register a new member and get a member number.
3. As a librarian, I check out copy `LIB-0007` to member `M-0003`. The due date is computed from the loan policy.
4. As a librarian, I process the return of a loan. If a colleague already returned it, I am told so and nothing breaks.
5. As a librarian, I open the dashboard and see every overdue loan, with the member and the number of days overdue.
6. As a librarian, I open a member and see their current and past loans.
7. As an admin, I add a book and three copies of it.
8. As an admin, I change the loan period from 14 to 21 days; new loans use the new period.
9. As an admin, I create a librarian account and deactivate a member who left.

## Data

See `docs/erd.md`. Seven entities:
- **Category** 1—* **Book**.
- **Book** 1—* **Copy**.
- **Copy** 1—* **Loan**.
- **Member** 1—* **Loan**.
- **LoanPolicy**: a single row.
- **User**: staff accounts.

A **Book** is a title. A **Copy** is the physical object with a barcode and a status (`AVAILABLE`, `ON_LOAN`, `LOST`). A **Loan** links one copy to one member. `returnedAt = null` means the loan is still open.

## The hard part: copies, borrow and return

**Borrow must be one transaction.** It has three steps:
1. Check the copy is available.
2. Create the loan.
3. Mark the copy on loan.

Doing the check in Java and then writing is not safe. Two librarians can both pass the check before either one writes. Instead, the check and the claim are a single SQL statement:

```sql
UPDATE Copy c SET c.status = ON_LOAN, c.version = c.version + 1
WHERE c.id = :id AND c.status = AVAILABLE
```

- If it updates 1 row, this transaction owns the copy and creates the loan.
- If it updates 0 rows, someone else got it first, and the service throws `CopyNotAvailableException` (HTTP 409).
- If anything fails after the update (for example, the loan insert), the whole transaction rolls back. The copy is never left `ON_LOAN` without a loan.

**Return must be idempotent.** It also uses one statement:

```sql
UPDATE Loan l SET l.returnedAt = :now
WHERE l.id = :id AND l.returnedAt IS NULL
```

- Only the request that updates 1 row closes the loan and puts the copy back to `AVAILABLE`.
- A second return, whether a double submit or a second librarian at the same moment, updates 0 rows. It is reported as "already returned" and changes nothing.

**Why this approach rather than the alternatives:**
- **Pessimistic lock** (`SELECT ... FOR UPDATE`): works too, but holds a row lock for the whole transaction, and its behaviour differs between H2 and PostgreSQL.
- **Optimistic locking alone** (`@Version` + retry): needs retry logic, and the retry has to re-check the status anyway.

The conditional update is atomic in one statement and needs no retry. Its cost is that the business rule ("only an available copy can be lent") lives partly in a query, so that query is kept in the repository and covered by tests. `@Version` stays on `Copy` and `Loan` as a second guard against lost updates from admin edits.

**Proof:** a test starts two threads that borrow the same copy at the same time. It asserts exactly one success, one `CopyNotAvailableException`, one loan row, and a copy that is `ON_LOAN`. A second test does the same for return. A third test makes the loan insert fail and asserts the copy is still `AVAILABLE`.

## Two risks

1. **H2 vs PostgreSQL concurrency behaviour.** Under contention, H2 may throw a lock-timeout or concurrent-update error instead of returning 0 rows. *Mitigation:* the repository translates those errors into the same domain exception, and the main flow is checked again on PostgreSQL before submission.
2. **Exceptions thrown from EJBs get wrapped.** A plain RuntimeException thrown from an `@Stateless` bean reaches the servlet as `EJBException`, which breaks the 404/409 mapping. *Mitigation:* the domain exceptions are annotated `@ApplicationException(rollback = true)`. They roll the transaction back and arrive unwrapped.
