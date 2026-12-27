# SQL log with bound parameters

The dev server writes every SQL statement and its bound parameter values to `standalone/log/sql.log`. The loggers `org.hibernate.SQL` and `org.hibernate.orm.jdbc.bind` are configured in `deploy/wildfly-dev/configure.cli`.

To watch it live:

```bash
docker exec library-wildfly-dev-1 tail -f /opt/jboss/wildfly/standalone/log/sql.log
```

Every value reaches the database as a bound parameter (`?`); no query is built by concatenating strings. The excerpt below was captured from `deploy/smoke-test.sh` and covers one **borrow** at the checkout desk: the hard part as it actually runs.

```text
2026-12-27 16:05:49,460 TRACE [org.hibernate.orm.jdbc.bind] (default task-2) binding parameter (1:VARCHAR) <- [M-00004]
2026-12-27 16:05:49,480 DEBUG [org.hibernate.SQL] (default task-2) 
    select
        m1_0.id 
    from
        members m1_0 
    where
        m1_0.id=? 
    for
        update
2026-12-27 16:05:49,481 TRACE [org.hibernate.orm.jdbc.bind] (default task-2) binding parameter (1:BIGINT) <- [4]
2026-12-27 16:05:49,484 DEBUG [org.hibernate.SQL] (default task-2) 
    select
        lp1_0.id,
        lp1_0.loan_days,
        lp1_0.max_active_loans,
        lp1_0.version 
    from
        loan_policy lp1_0 
    order by
        lp1_0.id 
    fetch
        first ? rows only
2026-12-27 16:05:49,486 TRACE [org.hibernate.orm.jdbc.bind] (default task-2) binding parameter (1:INTEGER) <- [1]
2026-12-27 16:05:49,495 DEBUG [org.hibernate.SQL] (default task-2) 
    select
        count(l1_0.id) 
    from
        loans l1_0 
    where
        l1_0.member_id=? 
        and l1_0.returned_at is null
2026-12-27 16:05:49,496 TRACE [org.hibernate.orm.jdbc.bind] (default task-2) binding parameter (1:BIGINT) <- [4]
2026-12-27 16:05:49,548 DEBUG [org.hibernate.SQL] (default task-2) 
    update
        copies c1_0 
    set
        status=?,
        version=(c1_0.version+1) 
    where
        c1_0.id=? 
        and c1_0.status=?
2026-12-27 16:05:49,550 TRACE [org.hibernate.orm.jdbc.bind] (default task-2) binding parameter (1:ENUM) <- [ON_LOAN]
2026-12-27 16:05:49,551 TRACE [org.hibernate.orm.jdbc.bind] (default task-2) binding parameter (2:BIGINT) <- [20]
2026-12-27 16:05:49,551 TRACE [org.hibernate.orm.jdbc.bind] (default task-2) binding parameter (3:ENUM) <- [AVAILABLE]
2026-12-27 16:05:49,557 DEBUG [org.hibernate.SQL] (default task-2) 
    insert 
    into
        loans
        (borrowed_at, checked_out_by, copy_id, due_date, member_id, returned_at, returned_by, version, id) 
    values
        (?, ?, ?, ?, ?, ?, ?, ?, default)
2026-12-27 16:05:49,558 TRACE [org.hibernate.orm.jdbc.bind] (default task-2) binding parameter (1:TIMESTAMP) <- [2026-12-27T16:05:49.554576820]
2026-12-27 16:05:49,558 TRACE [org.hibernate.orm.jdbc.bind] (default task-2) binding parameter (2:VARCHAR) <- [librarian]
2026-12-27 16:05:49,558 TRACE [org.hibernate.orm.jdbc.bind] (default task-2) binding parameter (3:BIGINT) <- [20]
2026-12-27 16:05:49,559 TRACE [org.hibernate.orm.jdbc.bind] (default task-2) binding parameter (4:DATE) <- [2027-01-10]
2026-12-27 16:05:49,559 TRACE [org.hibernate.orm.jdbc.bind] (default task-2) binding parameter (5:BIGINT) <- [4]
2026-12-27 16:05:49,559 TRACE [org.hibernate.orm.jdbc.bind] (default task-2) binding parameter (6:TIMESTAMP) <- [null]
2026-12-27 16:05:49,559 TRACE [org.hibernate.orm.jdbc.bind] (default task-2) binding parameter (7:VARCHAR) <- [null]
2026-12-27 16:05:49,559 TRACE [org.hibernate.orm.jdbc.bind] (default task-2) binding parameter (8:BIGINT) <- [0]
2026-12-27 16:05:49,566 DEBUG [org.hibernate.SQL] (default task-2) 
    select
        l1_0.id,
        l1_0.borrowed_at,
```

How to read it:
1. `select ... for update` on `members` locks the member row until the transaction ends. Concurrent checkouts for the same member wait their turn, so the loan limit can't be exceeded.
2. `count(...) ... returned_at is null` counts the member's open loans, to check against the limit.
3. `update copies set status=? ... where id=? and status=?`, with the bound values `[ON_LOAN]`, `[20]`, `[AVAILABLE]`. This is the atomic claim. If another transaction claimed the copy first, it updates 0 rows and the service answers 409.
4. `insert into loans` creates the loan in the same transaction.

A catalogue search binds the user's text as a value, for example `binding parameter (3:VARCHAR) <- [%a%]`, never as SQL.
