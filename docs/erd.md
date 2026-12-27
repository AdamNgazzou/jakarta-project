# Entity-relationship diagram

```mermaid
erDiagram
    CATEGORY ||--o{ BOOK : classifies
    BOOK ||--o{ COPY : "has copies"
    COPY ||--o{ LOAN : "is lent in"
    MEMBER ||--o{ LOAN : borrows

    CATEGORY {
        bigint id PK
        varchar name UK
    }
    BOOK {
        bigint id PK
        varchar title
        varchar author
        varchar isbn UK
        int publication_year
        bigint category_id FK
    }
    COPY {
        bigint id PK
        varchar barcode UK
        varchar status "AVAILABLE | ON_LOAN | LOST"
        bigint book_id FK
        bigint version
    }
    MEMBER {
        bigint id PK
        varchar member_no UK
        varchar full_name
        varchar email UK
        boolean active
        date registered_on
    }
    LOAN {
        bigint id PK
        bigint copy_id FK
        bigint member_id FK
        timestamp borrowed_at
        date due_date
        timestamp returned_at "null = open"
        varchar checked_out_by
        varchar returned_by
        bigint version
    }
    LOAN_POLICY {
        bigint id PK
        int loan_days
        int max_active_loans
        bigint version
    }
    USERS {
        bigint id PK
        varchar username UK
        varchar password_hash
        varchar role "LIBRARIAN | ADMIN"
        boolean enabled
    }
```

## Relationships

| Relationship | Owning side (FK) | Inverse side |
|---|---|---|
| Category 1—* Book | `Book.category` `@ManyToOne` → `category_id` | `Category.books` `@OneToMany(mappedBy = "category")` |
| Book 1—* Copy | `Copy.book` `@ManyToOne` → `book_id` | `Book.copies` `@OneToMany(mappedBy = "book")` |
| Copy 1—* Loan | `Loan.copy` `@ManyToOne` → `copy_id` | `Copy.loans` `@OneToMany(mappedBy = "copy")` |
| Member 1—* Loan | `Loan.member` `@ManyToOne` → `member_id` | `Member.loans` `@OneToMany(mappedBy = "member")` |

`LOAN_POLICY` holds one row that the admin edits. `USERS` holds staff accounts only and is not linked to `MEMBER`: members do not log in.

## Notes

- `COPY.status` and `LOAN.returned_at` are the two columns the hard part's conditional updates test. See `docs/design-note.md`.
- `version` columns support `@Version` optimistic locking on `Copy`, `Loan` and `LoanPolicy`.
- In PostgreSQL, a partial unique index `ux_loans_one_open_per_copy ON loans(copy_id) WHERE returned_at IS NULL` makes the database itself refuse a second open loan for the same copy (`deploy/postgres/schema-postgresql.sql`).
- Table `users`, not `user`: `user` is a reserved word in PostgreSQL and H2.
