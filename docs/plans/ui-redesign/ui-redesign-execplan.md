# UI redesign: "Bookcloth & spines". ExecPlan

**Status and delivery (2026-12-27):** Done. Merged into `main` via PR #1 after one review round (7 findings fixed). Adem approved the merge.

## Purpose

The web UI works but looks like a generic grey admin page. The owner (Adem) asked to "really make the design better", with the **librarian desk** as the priority, and let the designer choose the direction. The chosen direction is *Bookcloth & spines*; its contract is in `.impeccable/surfaces/src-main-webapp-static-style-css.md`.

**Done when:**
- every page uses the new shell;
- the desk screens show copy state as a spine shelf;
- all behaviour is unchanged: 92 tests and the 37-check smoke test still pass, with no EL warnings;
- desktop and mobile screenshots have been reviewed.

## Non-goals

- No change to services, repositories, the REST API or security.
- No JavaScript framework, no external fonts or CDNs (CSP `default-src 'self'`), no dark mode.
- No new features. The only view-model addition is the shelf data on the checkout and return pages, read through the existing `CatalogService.copiesOf`.

## Context

- **Product truth:** `PRODUCT.md`.
- **Views:** `src/main/webapp/WEB-INF/views/**`. The stylesheet is `src/main/webapp/static/style.css`.
- **Servlets touched (view data only):** `CheckoutServlet`, `ReturnServlet`.
- **Course rules:** no scriptlets, JSTL/EL only; output escaped with `c:out` / `fn:escapeXml`; CSRF hidden field on every POST form; PRG unchanged.
- **Highest risk class:** low. View layer only, but every POST form must keep its CSRF field, and every user value must stay escaped.

### Solution shape

- **Shell:** `header.jsp` becomes a left rail, with brand, role-aware navigation and the user block with logout. `footer.jsp` closes the layout.
- **The spine shelf:** a reusable JSP **tag file**, `WEB-INF/tags/shelf.tag`. It is standard JSP, needs no new Java class, and is easy to explain. It is used on the book page, admin book edit, checkout and return.
- **Category colours:** a deterministic CSS class derived from the category id (`cloth-${id mod 4}`), so the same category always wears the same cloth.
- **Overdue severity:** fixed classes `late-1` (1–7 days), `late-2` (8–21), `late-3` (more than 21), computed in EL.
- **Icons:** none needed. Remove the unicode arrows from links.

## Plan of work

1. **U1 Tokens and shell.** Rewrite `style.css` (tokens, rail, ground, type, tables, forms, buttons, states, focus, selection, scrollbars); rewrite `header.jsp` and `footer.jsp`. *Proof:* all pages render with no EL warnings.
2. **U2 Spine shelf.** Add `shelf.tag`. Use it on `book.jsp` and `admin/book-edit.jsp`; add the shelf to checkout (last lent book) and return (the looked-up loan's book). *Proof:* the shelf shows AVAILABLE, ON_LOAN with a due stamp, and LOST.
3. **U3 Desk and dashboard.** Restructure `dashboard.jsp`, `checkout.jsp` and `return.jsp` around the desk flow; add the overdue severity stamps. *Proof:* screenshots.
4. **U4 Remaining pages.** Catalogue, book, login, error, members, member, admin books, categories, users, policy. Destructive actions isolated in outline style.
5. **U5 Verify.** Run `mvn clean package` (92 tests), deploy dev, run `smoke-test.sh` (37), crawl for EL warnings, take desktop and mobile Playwright screenshots, run the impeccable detector, then fix and recapture once.

## Testing strategy checkpoint

- **Touched surfaces:** JSP views, CSS, one tag file, view data in two servlets.
- **Risk class:** low (presentation). The security-relevant invariants are CSRF fields, output escaping and admin-only controls.
- **Required validation:**
  - `mvn clean package` stays green, with 92 tests.
  - `deploy/smoke-test.sh` passes 37/37. It drives every form, so it proves the CSRF fields are still present.
  - The page crawl shows no `PropertyNotFound` or `jasper` warnings.
  - A grep finds no unescaped `${...}` user text in template text.
  - Screenshots at 1440 and 390 wide.
- **Deferred validation:** no automated visual-regression test. The screenshots are reviewed by hand; a pixel-diff harness would be new machinery this school project doesn't need.
- **Release smoke required:** dev deploy plus the smoke test. The prod rehearsal is not repeated, because nothing in configuration or persistence changes.

## Progress

- [x] U1 · [x] U2 · [x] U3 · [x] U4 · [x] U5

**Resume here:** branch `feat/ui-bookcloth`.
- Last proof: `mvn clean package` → 92 tests green.
- Dev deploy: smoke test 40/40 (3 new shelf checks); crawl with no EL warnings; detector findings: none.
- Live XSS check: a book titled `<script>` is escaped on 4 pages.
- Waits on: Adem's look in the browser.
- Next: apply the feedback, mark the PR ready, merge.
- Don't rerun: the Playwright screenshots. They crash the 6 GB WSL machine.

## Review receipt (PR #1, round 1, head a4c0788)

Reviewers: Claude (session) and Codex (gpt-6.2-sol, high), covering all 25 files. No GitHub comments.

Accepted and fixed (all Recommended / Fix now):
1. Dead spine links on the desk pages. Fix: `rowsHere` attribute, otherwise link to the book page row.
2. Barcode overflow. Fix: clipped with an ellipsis; the full barcode stays in `title`, the aria-label and the table.
3. Focus ring hidden on gaps, and ochre at 4.07:1. Fix: focus rule; ochre changed to #865a10 (5.2:1).
4. Member numbers dropped from two tables. Fix: restored.
5. `role=listitem` on links. Fix: removed; the container is `role=group`.
6. The smoke test didn't check the shelf. Fix: 3 checks added (37 → 40).
7. Docs. Fix: AI_USAGE row and README layout.

Rejected: none. Codex's "Blocker" on (1) was downgraded to Recommended: a dead link, not a correctness or security fault.

## Decision log

- 2026-12-27: The direction *Bookcloth & spines* was assigned by the impeccable concept seed (seed:f19e8eb71888e28e) and confirmed by Adem.
- 2026-12-27: The shelf is a JSP tag file rather than a Java custom tag: no Java needed, and it is course-level JSP.

## Surprises and discoveries

- The WSL machine (5.7 GB) crashed three times when a heavy process ran next to WildFly: the Maven build, an image pull, then headless Chromium. Fix: Maven capped at `-Xmx768m` in a 2 GB container; WildFly containers given `mem_limit: 1536m`. Screenshots are dropped in favour of a manual browser review.
- The design detector flagged a thick border on the rounded shelf. The shelf board is now a background band.
- After a forward, the current-page highlight must read `jakarta.servlet.forward.request_uri`, because `requestURI` is the JSP path.

## Outcomes and retrospective

**Shipped:**
- The "Bookcloth & spines" visual system: buckram rail, spine shelf tag, stamps, desk layouts.
- Every page restyled.
- Shelf checks added to the smoke test.
- Memory caps for the 6 GB machine.

**Not done:**
- Automated screenshots. Headless Chromium next to WildFly crashed the machine.

**Follow-up for Adem:**
- Look through the pages in a browser.
- Fill in the personal columns of the redesign row in `AI_USAGE.md`.
