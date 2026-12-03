#!/usr/bin/env python3
"""Giai doan 7 - Kiem tra cheo so lieu exp50.

Doc lai summary.json + CSV trong experiment-results/exp50/ va doi chieu voi du lieu tho
(log Maven, XML Surefire, JaCoCo CSV). Moi muc la mot assert; in PASS/FAIL.
"""
from __future__ import annotations

import csv
import json
import re
import statistics
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(r"C:\Users\ANHVU\LEARNING\DATN\DATN-Project")
RAW = ROOT / "experiment-results" / "raw" / "exp50"
OUT = ROOT / "experiment-results" / "exp50"
summary = json.loads((OUT / "summary.json").read_text(encoding="utf-8"))

SERVICE12 = {
    "AdminServiceImpl", "AuthServiceImpl", "CustomerServiceImpl", "DistanceServiceImpl",
    "DriverServiceImpl", "NotificationServiceImpl", "OrderServiceImpl", "PaymentServiceImpl",
    "PricingServiceImpl", "ReviewServiceImpl", "VoucherServiceImpl", "WalletServiceImpl",
}

checks = []


def check(name, cond, detail=""):
    checks.append((name, bool(cond), detail))


MAVEN_RE = re.compile(r"Total time:\s+(?:(\d+):)?([\d.]+)\s+(s|min)")


def maven_sec(log):
    m = MAVEN_RE.findall(log.read_text(encoding="utf-8", errors="replace"))
    minutes, value, unit = m[-1]
    return round(int(minutes) * 60 + float(value), 3) if minutes else round(float(value), 3)


def surefire_tests(d):
    tests = fails = 0
    for f in d.glob("TEST-*.xml"):
        s = ET.parse(f).getroot()
        tests += int(s.attrib.get("tests", 0))
        fails += int(s.attrib.get("failures", 0)) + int(s.attrib.get("errors", 0))
    return tests, fails


def service12_line_pct(path):
    covered = missed = 0
    with path.open(encoding="utf-8-sig") as fh:
        for row in csv.DictReader(fh):
            if row["CLASS"] in SERVICE12:
                covered += int(row["LINE_COVERED"])
                missed += int(row["LINE_MISSED"])
    return round(covered * 100.0 / (covered + missed), 2) if covered + missed else None


# 1. 50 test case thiet ke moi nhom, cung so luot thuc thi (PR-03 co 4 bo du lieu), 0 loi
designed_per_group = summary["test_cases"]["designed_per_group"]
executions_per_group = summary["test_cases"]["executions_per_group"]
check("designed 50 per group", designed_per_group == 50, str(designed_per_group))
check("executions >= designed", executions_per_group >= designed_per_group, str(executions_per_group))
for r in range(1, 6):
    for g in ("mock", "nomock"):
        t, f = surefire_tests(RAW / g / f"run-{r:02d}-surefire")
        check(f"{g} run-{r}: {executions_per_group} luot, 0 fail",
              t == executions_per_group and f == 0, f"tests={t} fails={f}")

# 2. summary per_run matches raw maven time
for row in summary["per_run"]:
    log = RAW / "logs" / f"run-{row['run']:02d}-{row['group']}.log"
    check(f"maven total {row['group']} run-{row['run']}", abs(maven_sec(log) - row["maven_total_sec"]) < 0.01,
          f"{maven_sec(log)} vs {row['maven_total_sec']}")

# 3. group means are the mean of the 5 run values
for g, key in (("mock", "mock"), ("nomock", "nomock")):
    vals = [r["maven_total_sec"] for r in summary["per_run"] if r["group"] == g]
    check(f"{key} maven mean", abs(statistics.mean(vals) - summary["group"][key]["maven_total_sec"]["mean"]) < 0.001)
    vals = [r["surefire_sec"] for r in summary["per_run"] if r["group"] == g]
    check(f"{key} surefire mean", abs(statistics.mean(vals) - summary["group"][key]["surefire_sec"]["mean"]) < 0.001)

# 4. ratio consistency
m = summary["group"]["mock"]["maven_total_sec"]["mean"]
n = summary["group"]["nomock"]["maven_total_sec"]["mean"]
check("ratio maven", abs(round(n / m, 3) - summary["ratio"]["maven_nomock_over_mock"]) < 0.001,
      f"{round(n/m,3)} vs {summary['ratio']['maven_nomock_over_mock']}")

# 5. micro-bench locked figures
mb = summary["microbench"]
check("microbench ratio 18.43", abs(mb["ratio_b_over_a"] - 18.433) < 0.01, str(mb["ratio_b_over_a"]))
check("microbench improvement 94.57", abs(mb["improvement_a_vs_b_pct"] - 94.575) < 0.01, str(mb["improvement_a_vs_b_pct"]))
check("microbench A mean 94.347", abs(mb["plan_a"]["per_call_us"]["mean"] - 94.347) < 0.01)
check("microbench B mean 1739.105", abs(mb["plan_b"]["per_call_us"]["mean"] - 1739.105) < 0.01)

# 6. coverage CSV matches summary and raw JaCoCo CSV
rows = list(csv.DictReader((OUT / "coverage_summary.csv").open(encoding="utf-8-sig")))
check("coverage rows present", len(rows) == 6, str(len(rows)))
cov_lines = {(r["nhom"], r["pham_vi"]): float(r["line_pct"]) for r in rows}
for g in ("mock", "nomock"):
    raw_pct = service12_line_pct(RAW / "coverage" / f"jacoco-{g}-run-05.csv")
    check(f"{g} service12 line = raw jacoco",
          abs(cov_lines[(g, "service12")] - raw_pct) < 0.01,
          f"{cov_lines[(g, 'service12')]} vs {raw_pct}")
    check(f"{g} service12 line matches summary",
          abs(cov_lines[(g, "service12")] - summary["coverage"][g]["service12"]["line_pct"]) < 0.01)

# 7. inventory count = 100 rows (50 mock + 50 nomock) and code coverage 1..50
inv = list(csv.DictReader((OUT / "test_inventory.csv").open(encoding="utf-8-sig")))
n_mock = sum(1 for r in inv if r["nhom"] == "mock")
n_nomock = sum(1 for r in inv if r["nhom"] == "nomock")
check("inventory 50 mock", n_mock == 50, str(n_mock))
check("inventory 50 nomock", n_nomock == 50, str(n_nomock))
nomock_codes = [r["ma_catalog"] for r in inv if r["nhom"] == "nomock"]
check("inventory nomock 50 distinct codes", len(set(nomock_codes)) == 50, f"{len(set(nomock_codes))}")
check("inventory nomock timing present", all(r["surefire_s_tb"] != "N/A" for r in inv if r["nhom"] == "nomock"))

# 8. figures exist
for f in ("exp50_thoi_gian.png", "exp50_tung_luot.png", "exp50_coverage.png", "exp50_microbench.png"):
    check(f"figure {f}", (ROOT / "experiment-results" / "figures" / f).exists())

# 9. report files exist
check("report md", (ROOT / "BAO_CAO_CHUONG_3_50_MOCK_50_NOMOCK.md").exists())
check("report docx", (ROOT / "CHUONG_3_DONG_BO_50_MOCK_50_NOMOCK.docx").exists())

passed = sum(1 for _, ok, _ in checks if ok)
for name, ok, detail in checks:
    print(("PASS " if ok else "FAIL ") + name + (f"  [{detail}]" if detail and not ok else ""))
print(f"\n{passed}/{len(checks)} PASS")
sys.exit(0 if passed == len(checks) else 1)
