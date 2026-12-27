# Product

<!-- impeccable:product-schema 1 -->

## Platform

web

## Users

- **Librarians** of a university department library, at the lending desk, on a laptop or desktop browser. They check physical copies out by barcode, take returns, register members and chase overdue loans, often with a borrower standing in front of them. This is the primary audience (confirmed by the owner).
- **Admins** (head librarian): manage books, copies, categories, staff accounts and the loan policy.
- **Visitors** (students, staff): search the public catalogue to see whether a copy is on the shelf.

Members (borrowers) do not log in.

## Product Purpose

It replaces the spreadsheet the library used: who has which physical copy, when it is due back, and what is overdue. Success means a checkout or return takes seconds and can never leave a copy in the wrong state, even when two librarians work at once.

## Positioning

A title is not a physical object. The system tracks each **copy** (barcode, status) and each **loan**. Borrowing is atomic and returning is idempotent, so a double click or two librarians at once never corrupt the record.

## Operating Context

- The lending desk works as select member → scan copy → lend; return means scanning or typing a barcode and confirming.
- The dashboard is the start of a librarian's day: copies on loan and overdue loans.
- Barcodes look like `3610-C1` and member numbers like `M-00001`.
- It is a school course project (Jakarta EE 2026, Project 3). It is assessed in a viva, where the author must explain the code.

## Capabilities and Constraints

- Server-rendered JSP + JSTL (no SPA framework, by course rule). Small vanilla JS is allowed but not needed.
- Content-Security-Policy `default-src 'self'`: no external fonts, CDNs, inline scripts or inline styles. Every asset is served from the WAR.
- One stylesheet: `src/main/webapp/static/style.css`. Plain CSS the author can explain.
- Roles: LIBRARIAN and ADMIN. The UI hides admin links from librarians, but authorisation is enforced server-side.
- Copy statuses are AVAILABLE, ON_LOAN and LOST. Loans are open, returned or overdue.

## Brand Commitments

None beyond the name "Department Library" / "Library Loan Management".

## Evidence on Hand

The demo data (`DemoDataSeeder`) has 8 real computer-science books, 19 copies and 3 synthetic members. There are no logos, photos or testimonials, and none may be invented.

## Product Principles

1. The desk flow comes first. The librarian's next action is always the most visible thing on the screen.
2. State is never ambiguous. Available, on loan, lost and overdue must read at a glance, and not only through colour.
3. Errors are calm and specific, shown next to the field they concern.
4. Simple enough to explain line by line in a viva.

## Accessibility & Inclusion

- Readable contrast (WCAG AA).
- Every control is reachable by keyboard and has a visible focus state.
- Status is shown by text as well as colour.
