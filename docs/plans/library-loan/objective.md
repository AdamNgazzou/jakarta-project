Deliver Adem Ngazzou's Jakarta EE 11 "Library Loan Management" project (Project 3, Project_Assignments_2026.pdf) as a complete, running, submittable app: WAR on a clean WildFly 41 against PostgreSQL, built only with the stack the course teaches.

Authorized target of change:
- /home/lenovo/projet-jakarta (new repo): code, tests, deploy scripts, docs.

Source-of-truth context:
- docs/plans/library-loan/library-loan-execplan.md (units U1-U9, design, hard part, test checkpoint)
- Brief: /mnt/c/Users/LENOVO/Downloads/Project_Assignments_2026.pdf (R1-R12, Appendix C)
- Course: /mnt/c/Users/LENOVO/Desktop/Work/jakarta/ (Ch1-6, Labs 1-6, Revision Guide)

Workspace:
- Current directory, git init in U1; one commit per unit with meaningful messages.

Required workflow skills:
- $execution-planning to keep the ExecPlan's Progress, Resume here, Surprises and Decision log true
- $testing-strategy checkpoint (as adapted in the ExecPlan) before U4 and before U8

Where the work stops:
- At a local tag final-submission. No push, no LMS upload, no remote repo.
- Pause for: installing software system-wide, anything outside the workspace.

Scope:
- 7 entities, JSP web UI (2 roles), JSON API over the same services, security, validation, tests, dev (H2) and prod (PostgreSQL) profiles, README, docs/api.md, docs/erd.md, docs/security.md, PRODUCTION_CHECKLIST.md, AI_USAGE.md.

Out of scope:
- Spring/Quarkus/SPA frameworks, libraries the course doesn't use, stretch goals before Appendix C is green.

Done when:
- mvn clean package and mvn test pass from a clean clone.
- Borrow is one transaction (a failure leaves the copy AVAILABLE); return is idempotent; two-thread borrow/return tests pass and fail when the guard is removed.
- Web and REST paths enforce 401/403 server-side; CSRF on every POST form; no stack traces shown.
- The prod WAR deploys to a clean WildFly + PostgreSQL with a clean log; main flow exercised; .http collection matches docs/api.md.
- Every Appendix C line ticked with evidence in the ExecPlan.

Avoid:
- Check-then-insert borrow logic; EntityManager outside repositories; string-built queries; hbm2ddl=update in prod; credentials in git; code Adem can't explain in the viva.

Do not mark complete until the ExecPlan's units and Appendix C are reconciled with evidence.
