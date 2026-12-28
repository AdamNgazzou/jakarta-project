"""Renders README.md into a printable PDF (cover page + styled body).
Usage: python build.py README.md README.pdf [cover subtitle]
Needs: pip install -r requirements.txt  (markdown, weasyprint, mdx_truly_sane_lists)
"""
import datetime
import re
import sys

import markdown
from weasyprint import HTML

src, out = sys.argv[1], sys.argv[2]
subtitle = sys.argv[3] if len(sys.argv) > 3 else (
    "Copies, loans and returns that stay correct when two librarians act at the same moment. "
    "Jakarta EE 11 · WildFly 41 · JSP/JSTL · EJB/CDI · JPA · JAX-RS · PostgreSQL")

md = open(src, encoding="utf-8").read()
title_line, body_md = md.split("\n", 1)
title = title_line.lstrip("# ").strip()

# Status badges are for the GitHub page only.
lines = [l for l in body_md.split("\n") if not l.startswith("[![")]

# GitHub renders a list that directly follows a paragraph; Python-Markdown needs a blank line first.
fixed, in_code = [], False
item = re.compile(r"^\s*([-*]|\d+\.)\s")
for line in lines:
    if line.startswith("```"):
        in_code = not in_code
    prev = fixed[-1] if fixed else ""
    if not in_code and item.match(line) and prev.strip() and not item.match(prev) and not prev.startswith("|"):
        fixed.append("")
    fixed.append(line)

body = markdown.markdown("\n".join(fixed), extensions=["tables", "fenced_code", "toc", "mdx_truly_sane_lists"],
                         extension_configs={"mdx_truly_sane_lists": {"nested_indent": 2, "truly_sane": True}})

CSS = """
@page {
  size: A4; margin: 20mm 18mm 20mm 18mm;
  @bottom-left  { content: "Library Loan Management · Adem Ngazzou · Jakarta EE 2026"; font: 7.5pt 'DejaVu Sans'; color: #6b7a72; }
  @bottom-right { content: counter(page) " / " counter(pages); font: 7.5pt 'DejaVu Sans'; color: #6b7a72; }
}
@page :first { margin: 0; @bottom-left { content: none; } @bottom-right { content: none; } }
html { font: 9.8pt/1.55 'DejaVu Sans', sans-serif; color: #16211c; }
.cover { height: 297mm; box-sizing: border-box; padding: 34mm 22mm 24mm; background: #1d3b31; color: #e4ece7;
         page-break-after: always; position: relative; }
.cover .rule { border-top: 1px solid #d1ab55; opacity: .7; width: 62mm; margin: 0 0 8mm; }
.cover .lib { color: #d1ab55; font-weight: bold; font-size: 10pt; letter-spacing: .22em; text-transform: uppercase; }
.cover h1 { font-size: 30pt; line-height: 1.12; margin: 6mm 0 5mm; color: #fff; font-weight: bold; }
.cover .sub { font-size: 12pt; color: #a9bfb3; max-width: 140mm; }
.cover .shelf { position: absolute; left: 22mm; right: 22mm; bottom: 58mm; height: 44mm; border-bottom: 3mm solid #6f5d45; }
.cover .spine { position: absolute; bottom: 0; width: 9mm; border-radius: 1mm 1mm 0 0; }
.cover .gap { position: absolute; bottom: 0; width: 9mm; height: 40mm; border: .4mm dashed #a9bfb3; border-bottom: 0; box-sizing: border-box; }
.cover .meta { position: absolute; left: 22mm; bottom: 22mm; font-size: 9.5pt; color: #a9bfb3; line-height: 1.7; }
.cover .meta b { color: #e4ece7; }
h2 { font-size: 15pt; color: #1d3b31; margin: 9mm 0 3mm; padding-bottom: 1.5mm; border-bottom: .5mm solid #d1ab55; page-break-after: avoid; }
h3 { font-size: 11.5pt; color: #1d3b31; margin: 6mm 0 2mm; page-break-after: avoid; }
p, li { orphans: 3; widows: 3; }
li { margin-bottom: .8mm; }
a { color: #28503f; text-decoration: none; }
code { font: 8.4pt 'DejaVu Sans Mono', monospace; background: #edf1ee; padding: .2mm 1mm; border-radius: .6mm; }
pre { background: #f3f6f4; border: .3mm solid #d2dbd5; border-radius: 1.2mm; padding: 3mm 3.5mm; font-size: 7.4pt;
      line-height: 1.4; white-space: pre; overflow: hidden; page-break-inside: avoid; }
pre code { background: none; padding: 0; font-size: 7.4pt; }
table { width: 100%; border-collapse: collapse; margin: 3mm 0 4mm; font-size: 8.5pt; table-layout: fixed; }
th { background: #1d3b31; color: #e4ece7; text-align: left; font-weight: bold; padding: 1.6mm 2.2mm; }
td { padding: 1.5mm 2.2mm; border-bottom: .3mm solid #d2dbd5; vertical-align: top; overflow-wrap: break-word; }
td code { overflow-wrap: anywhere; word-break: break-word; }
tr { page-break-inside: avoid; }
tbody tr:nth-child(even) td { background: #f5f8f6; }
hr { border: 0; border-top: .3mm solid #d2dbd5; margin: 7mm 0; }
strong { color: #10201a; }
"""

# The cover's shelf: spines in the four category cloth colours, two gaps for copies on loan.
cloths = ["#25365c", "#6d2430", "#3d5a2a", "#865a10"]
pattern = [0, 0, 1, 0, 2, 2, None, 3, 1, 1, 0, None, 2, 3, 3, 0, 1, 2]
spines = []
for i, c in enumerate(pattern):
    left = f"{i * 9.6:.1f}mm"
    if c is None:
        spines.append(f'<div class="gap" style="left:{left}"></div>')
    else:
        spines.append(f'<div class="spine" style="left:{left};height:{40 - (i * 7 % 9)}mm;background:{cloths[c]}"></div>')

today = datetime.date.today().strftime("%d %B %Y")
html = f"""<!doctype html><html><head><meta charset="utf-8"><style>{CSS}</style></head><body>
<section class="cover">
  <div class="rule"></div>
  <div class="lib">Department Library</div>
  <h1>{title}</h1>
  <div class="sub">{subtitle}</div>
  <div class="shelf">{''.join(spines)}</div>
  <div class="meta"><b>Adem Ngazzou</b><br>Enterprise Java (Jakarta EE) · Individual project 3<br>
  Repository: github.com/AdamNgazzou/jakarta-project<br>{today}</div>
</section>
{body}
</body></html>"""
HTML(string=html, base_url=".").write_pdf(out)
print("written", out)
