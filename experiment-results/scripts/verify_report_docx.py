# -*- coding: utf-8 -*-
"""Cross-check the chapter-3 deliverables (report .md and V1.4 .docx) against the
authoritative synthesis (final/summary.json + final/*.csv).

Checks that every headline figure is present and that the superseded figures
(run-05, 17.37x, 87.07 us, 1511.90 us, 94.24 %) are gone.
"""
import json
import os
import sys

from docx import Document

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
SUMMARY = os.path.join(ROOT, "experiment-results", "final", "summary.json")
REPORT = os.path.join(ROOT, "BAO_CAO_LAM_RO_CHUONG_3.md")
DOCX = os.path.join(ROOT, "KHOA_LUAN_TOT_NGHIEP_V1.4_CAP_NHAT_CHUONG_3.docx")

summary = json.load(open(SUMMARY, encoding="utf-8"))

# Build the expected Vietnamese-formatted strings from the authoritative JSON.
ab = summary["ab"]
cov = summary["coverage"]
_a = ab["plan_a"]["per_call_us"]["mean"]
_b = ab["plan_b"]["per_call_us"]["mean"]
exp = {
    "A per-call (94,35)": f"{_a:.2f}".replace(".", ","),
    "ratio (18,43)": f"{_b / _a:.2f}".replace(".", ","),
    "improvement (94,57)": f"{(1 - _a / _b) * 100:.2f}".replace(".", ","),
    "surefire mean (39,667)": f"{summary['suite_surefire_mean_sec']:.3f}".replace(".", ","),
    "tests (524)": str(summary["totals"]["tests"]),
    "service12 (180)": str(summary["service12"]["tests"]),
    "mock (268)": str(summary["totals"]["mock"]),
    "nomock (256)": str(summary["totals"]["nomock"]),
    "svc line (97,85)": f"{cov['service12']['line_pct']:.2f}".replace(".", ","),
    "system line (93,44)": f"{cov['system']['line_pct']:.2f}".replace(".", ","),
}
expected_values = set(exp.values())
expected_extra = {"1.739,11", "run-06", "run-10"}

# Superseded figures. The clarity report deliberately quotes these old values to
# explain what changed, so only the final .docx must be free of them.
stale = ["run-05", "17,37", "87,07", "1.511,90", "94,24 %", "94,24%", "20,89", "94,38 %", "94,38%"]

report_text = open(REPORT, encoding="utf-8").read()
doc = Document(DOCX)
docx_text = "\n".join(p.text for p in doc.paragraphs)
for t in doc.tables:
    for row in t.rows:
        for c in row.cells:
            docx_text += "\n" + c.text

checks = 0
problems = []


def present(label, needle, hay):
    global checks
    checks += 1
    if needle not in hay:
        problems.append(f"MISSING {label}: {needle!r} not found")


for label, val in exp.items():
    present(f"report has {label}", val, report_text)
    present(f"docx has {label}", val, docx_text)

for val in expected_extra:
    present(f"report has {val}", val, report_text)
    present(f"docx has {val}", val, docx_text)

for s in stale:
    checks += 1
    if s in docx_text:
        problems.append(f"STALE in docx: {s!r}")

print(f"checks performed : {checks}")
print(f"problems         : {len(problems)}")
for p in problems:
    print("  ", p)
if problems:
    sys.exit(1)
print("ALL DOCX/REPORT CROSS-CHECKS PASSED")
