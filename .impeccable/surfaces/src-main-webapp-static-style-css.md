---
version: 1
slug: "src-main-webapp-static-style-css"
primary_target: "src/main/webapp/static/style.css"
related_targets: ["src/main/webapp/WEB-INF/views/librarian/checkout.jsp"]
---

# Surface brief: staff working screens (Library Loan Management)

Scope: the whole web UI shell, led by the librarian desk (dashboard, checkout, return), then members, admin and the public catalogue. Mode: Operate.
Audience and job: librarians at the lending desk check copies out and in by barcode, often with a borrower waiting. They must read the copy state at a glance.
Constraints: JSP + JSTL, one CSS file, CSP default-src 'self' (no external fonts or inline styles/scripts), light interface, plain CSS the student can explain.

## Direction contract
FORM: university library binding: buckram and bookcloth. seed:f19e8eb71888e28e (assigned)
THESIS: The working screens are a bound shelf. Copy state reads as spines standing on a shelf, or missing from it. The screens refuse the category default of a grey admin dashboard made of white cards and a blue accent.
OWN-WORLD:
- Shell: a deep bottle-green buckram rail; navigation labels stamped in brass small caps.
- Ground: a pale, green-tinted grey board. Not cream or parchment.
- Categories: four bookcloth colours (navy, oxblood, moss, ochre), which also act as the category series colours.
- Type: system sans for UI. Monospace tabular figures only for real data: barcodes, member numbers, dates.
- State: overdue carries a stamped label whose tone strengthens by days late.
STORY: The librarian lands on the dashboard (what's out, what's late), goes to the desk (member, then barcode, then lend), and sees the book's shelf update: the lent copy has become a gap stamped with its due date.
FIRST VIEWPORT: The rail is on the left. The work area has the desk's two steps side by side. Below them sits the spine shelf of the book just lent, then the "lent at this desk" table.
SIGNATURE: The spine shelf. Each copy is a spine of the book's category cloth, all on one baseline and one scale. Available copies stand. On loan leaves a recessed gap with a due-date stamp. Lost is struck through. Each spine links to its copy row.
RAISES:
- From the dark console: destructive actions are outline-style and set apart.
- From datamatics: codes in tabular columns.
- From the star atlas: a fixed severity ramp for overdue.
- From the folio: one scale and baseline for every state.
- From the ticket wallet: returned loans are stamped RETURNED, never removed.
- From the doujin catalogue: a spine and its row are the same address (anchor links).
