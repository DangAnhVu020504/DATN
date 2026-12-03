"""Independent cross-check of the chapter-3 experiment numbers.

This script does NOT import build_synthesis_v2. It re-derives every published
figure straight from the raw artifacts (Surefire XML, Maven logs, JaCoCo CSVs,
A/B raw CSV) and diffs the result against:

  * experiment-results/final/summary.json
  * experiment-results/final/bang_tong_hop_thuc_nghiem.csv
  * experiment-results/final/bang_doi_chung_ab.csv
  * experiment-results/final/nhom_test.csv

Exit code 0 => every checked value matches. Non-zero => a mismatch is printed.
"""

import csv
import json
import re
import statistics
import sys
import xml.etree.ElementTree as ET
from collections import Counter, defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SUITE = ROOT / "experiment-results" / "raw" / "suite"
AB = ROOT / "experiment-results" / "raw" / "ab2"
FINAL = ROOT / "experiment-results" / "final"
INV = ROOT / "experiment-results" / "test-inventory.csv"

RUNS = ["06", "07", "08", "09", "10"]
SERVICE12 = {
    "AdminServiceImpl", "AuthServiceImpl", "CustomerServiceImpl", "DistanceServiceImpl",
    "DriverServiceImpl", "NotificationServiceImpl", "OrderServiceImpl", "PaymentServiceImpl",
    "PricingServiceImpl", "ReviewServiceImpl", "VoucherServiceImpl", "WalletServiceImpl",
}

problems = []
checks = 0


def check(label, actual, expected, tol=0.0):
    global checks
    checks += 1
    if expected is None:
        ok = actual is None
    elif isinstance(expected, float):
        ok = actual is not None and abs(float(actual) - expected) <= tol
    else:
        ok = actual == expected
    if not ok:
        problems.append(f"MISMATCH {label}: raw={actual!r} published={expected!r}")
    return ok


def read_any(path):
    raw = path.read_bytes()
    if raw.startswith((b"\xff\xfe", b"\xfe\xff")):
        return raw.decode("utf-16")
    return raw.decode("utf-8", errors="replace")


# ---------------------------------------------------------------- Surefire
def surefire_totals(directory: Path):
    """Return (totals, per_class_time).

    Surefire writes one XML per test class.  A test class that uses @Nested
    produces a parent XML (tests=0, time=<class total>) plus one XML per nested
    class folded into the same top-level class.  The parent's ``time`` already
    covers the whole class, so the per-class time is the parent time, falling
    back to the nested sum only when the parent time is 0.
    """
    totals = Counter()
    parent_time = defaultdict(float)
    nested_time = defaultdict(float)
    for xml_file in sorted(directory.glob("TEST-*.xml")):
        suite = ET.parse(xml_file).getroot()
        for key in ("tests", "failures", "errors", "skipped"):
            totals[key] += int(suite.attrib.get(key, 0))
        name = suite.attrib["name"]
        top = name.split("$")[0].split(".")[-1]
        if "$" in name:
            nested_time[top] += float(suite.attrib.get("time", 0.0))
        else:
            parent_time[top] += float(suite.attrib.get("time", 0.0))
    per_class = {}
    for top in set(parent_time) | set(nested_time):
        per_class[top] = parent_time[top] if parent_time[top] > 0 else nested_time[top]
    totals["time"] = round(sum(per_class.values()), 3)
    return totals, per_class


# ---------------------------------------------------------------- Maven log
def maven_seconds(log: Path):
    text = read_any(log)
    matches = re.findall(r"Total time:\s+(?:(\d+):)?([\d.]+)\s+(s|min)", text)
    minutes, value, unit = matches[-1]
    if minutes:
        return round(int(minutes) * 60.0 + float(value), 3)
    if unit == "min":
        return round(float(value) * 60.0, 3)
    return round(float(value), 3)


# ---------------------------------------------------------------- JaCoCo
def jacoco_rows(path: Path):
    return list(csv.DictReader(path.open(encoding="utf-8-sig")))


def pct(c, m):
    return round(c * 100.0 / (c + m), 2) if (c + m) else None


def jacoco_system(path: Path):
    rows = [r for r in jacoco_rows(path)
            if r["CLASS"] not in {"PaymentMockExperiment", "PaymentRealRepositoryExperiment"}]
    lc = sum(int(r["LINE_COVERED"]) for r in rows)
    lm = sum(int(r["LINE_MISSED"]) for r in rows)
    bc = sum(int(r["BRANCH_COVERED"]) for r in rows)
    bm = sum(int(r["BRANCH_MISSED"]) for r in rows)
    return {"line_pct": pct(lc, lm), "branch_pct": pct(bc, bm),
            "line": f"{lc}/{lc+lm}", "branch": f"{bc}/{bc+bm}"}


def jacoco_service12(path: Path):
    rows = [r for r in jacoco_rows(path)
            if r["PACKAGE"] == "com.speed.delivery.service.impl" and r["CLASS"] in SERVICE12]
    lc = sum(int(r["LINE_COVERED"]) for r in rows)
    lm = sum(int(r["LINE_MISSED"]) for r in rows)
    bc = sum(int(r["BRANCH_COVERED"]) for r in rows)
    bm = sum(int(r["BRANCH_MISSED"]) for r in rows)
    return {"line_pct": pct(lc, lm), "branch_pct": pct(bc, bm),
            "line": f"{lc}/{lc+lm}", "branch": f"{bc}/{bc+bm}"}


def jacoco_class(path: Path, cls: str):
    for r in jacoco_rows(path):
        if r["CLASS"] == cls:
            lc, lm = int(r["LINE_COVERED"]), int(r["LINE_MISSED"])
            bc, bm = int(r["BRANCH_COVERED"]), int(r["BRANCH_MISSED"])
            return {"line_pct": pct(lc, lm), "branch_pct": pct(bc, bm),
                    "line": f"{lc}/{lc+lm}", "branch": f"{bc}/{bc+bm}"}
    return {"line_pct": None, "branch_pct": None, "line": "N/A", "branch": "N/A"}


def main():
    summary = json.loads((FINAL / "summary.json").read_text(encoding="utf-8"))

    # 1) Suite runs --------------------------------------------------------
    run_totals = {}
    per_class_by_run = {}
    for tag in RUNS:
        totals, per_class = surefire_totals(SUITE / f"run-{tag}-surefire")
        run_totals[tag] = totals
        per_class_by_run[tag] = per_class
        pub = next(r for r in summary["suite_runs"] if r["run"] == tag)
        check(f"run-{tag}.tests", totals["tests"], pub["tests"])
        check(f"run-{tag}.failures", totals["failures"], pub["failures"])
        check(f"run-{tag}.errors", totals["errors"], pub["errors"])
        check(f"run-{tag}.skipped", totals["skipped"], pub["skipped"])
        check(f"run-{tag}.maven_sec", maven_seconds(SUITE / f"run-{tag}.log"), pub["maven_sec"], 0.01)
        check(f"run-{tag}.surefire_sec", round(totals["time"], 3), pub["surefire_sec"], 0.01)

    check("suite_run_count", len(RUNS), summary["suite_run_count"])
    mean_surefire = round(statistics.mean(round(run_totals[t]["time"], 3) for t in RUNS), 3)
    check("suite_surefire_mean_sec", mean_surefire, summary["suite_surefire_mean_sec"], 0.001)

    # 2) Inventory totals --------------------------------------------------
    inv = list(csv.DictReader(INV.open(encoding="utf-8-sig")))
    inv = [r for r in inv if "A/B Experiment" not in r["classification"]]
    total_tests = sum(int(r["executions"]) for r in inv)
    total_mock = sum(int(r["executions"]) for r in inv if r["uses_mock"].strip() == "Yes")
    check("totals.classes", len(inv), summary["totals"]["classes"])
    check("totals.tests", total_tests, summary["totals"]["tests"])
    check("totals.mock", total_mock, summary["totals"]["mock"])
    check("totals.nomock", total_tests - total_mock, summary["totals"]["nomock"])

    svc = [r for r in inv if r["test_class"].endswith("ServiceImplTest")]
    svc_tests = sum(int(r["executions"]) for r in svc)
    svc_mock = sum(int(r["executions"]) for r in svc if r["uses_mock"].strip() == "Yes")
    check("service12.classes", len({r["test_class"] for r in svc}), summary["service12"]["classes"])
    check("service12.tests", svc_tests, summary["service12"]["tests"])
    check("service12.mock", svc_mock, summary["service12"]["mock"])
    check("service12.nomock", svc_tests - svc_mock, summary["service12"]["nomock"])

    # 3) Group table -------------------------------------------------------
    class_to_group = {r["test_class"]: r["classification"] for r in inv}
    group_time = defaultdict(list)
    for tag in RUNS:
        simple = {k: v for k, v in per_class_by_run[tag].items()}
        sums = Counter()
        for cls, grp in class_to_group.items():
            sums[grp] += simple.get(cls, 0.0)
        for grp, total in sums.items():
            group_time[grp].append(total)
    for grp in summary["groups"]:
        times = group_time[grp["group"]]
        check(f"group[{grp['group']}].surefire_mean_sec",
              round(statistics.mean(times), 3), grp["surefire_mean_sec"], 0.001)
        check(f"group[{grp['group']}].surefire_run10_sec",
              round(times[-1], 3), grp["surefire_run10_sec"], 0.001)

    # 4) A/B ---------------------------------------------------------------
    pat = re.compile(
        r"AB_RESULT plan=(?P<plan>[AB]) run=(?P<run>\S+) warmup=(?P<warmup>\d+) "
        r"iterations=(?P<it>\d+) total_ns=(?P<ns>\d+) per_call_us=(?P<us>[\d.]+) "
        r"context_startup_ms=(?P<ctx>-?\d+)")
    rows = list(csv.DictReader((AB / "ab2-runs-raw.csv").open(encoding="utf-8-sig")))
    per_plan = {"A": [], "B": []}
    for row in rows:
        m = pat.search(row["ab_result"])
        assert m, row
        per_plan[m.group("plan")].append(float(m.group("us")))
    check("ab.plan_a.n", len(per_plan["A"]), summary["ab"]["plan_a"]["per_call_us"]["n"])
    check("ab.plan_b.n", len(per_plan["B"]), summary["ab"]["plan_b"]["per_call_us"]["n"])
    check("ab.plan_a.per_call_us.mean", round(statistics.mean(per_plan["A"]), 3),
          summary["ab"]["plan_a"]["per_call_us"]["mean"], 0.001)
    check("ab.plan_b.per_call_us.mean", round(statistics.mean(per_plan["B"]), 3),
          summary["ab"]["plan_b"]["per_call_us"]["mean"], 0.001)
    check("ab.plan_a.per_call_us.median", round(statistics.median(per_plan["A"]), 3),
          summary["ab"]["plan_a"]["per_call_us"]["median"], 0.001)
    check("ab.plan_b.per_call_us.median", round(statistics.median(per_plan["B"]), 3),
          summary["ab"]["plan_b"]["per_call_us"]["median"], 0.001)
    ratios = [b / a for a, b in zip(per_plan["A"], per_plan["B"])]
    check("ab.ratio_b_over_a.mean", round(statistics.mean(ratios), 3),
          summary["ab"]["ratio_b_over_a"]["mean"], 0.001)
    improvements = [(1 - a / b) * 100 for a, b in zip(per_plan["A"], per_plan["B"])]
    check("ab.improvement_pct.mean", round(statistics.mean(improvements), 3),
          summary["ab"]["improvement_pct"]["mean"], 0.001)
    a_mean = statistics.mean(per_plan["A"])
    b_mean = statistics.mean(per_plan["B"])
    check("ab.ratio_of_means", round(b_mean / a_mean, 3),
          summary["ab"]["ratio_of_means"], 0.001)
    check("ab.improvement_of_means_pct", round((1 - a_mean / b_mean) * 100, 3),
          summary["ab"]["improvement_of_means_pct"], 0.001)

    # 5) Coverage ----------------------------------------------------------
    cov_sys = jacoco_system(SUITE / "run-10-jacoco.csv")
    cov_svc = jacoco_service12(SUITE / "run-10-jacoco.csv")
    check("coverage.system.line_pct", cov_sys["line_pct"], summary["coverage"]["system"]["line_pct"], 0.001)
    check("coverage.system.branch_pct", cov_sys["branch_pct"], summary["coverage"]["system"]["branch_pct"], 0.001)
    check("coverage.system.line", cov_sys["line"], summary["coverage"]["system"]["line"])
    check("coverage.service12.line_pct", cov_svc["line_pct"], summary["coverage"]["service12"]["line_pct"], 0.001)
    check("coverage.service12.branch_pct", cov_svc["branch_pct"], summary["coverage"]["service12"]["branch_pct"], 0.001)
    for plan in ("A", "B"):
        c = jacoco_class(AB / f"cov-{plan}-clean-jacoco.csv", "PaymentServiceImpl")
        check(f"ab_coverage.{plan}.line_pct", c["line_pct"], summary["ab_coverage"][plan]["line_pct"], 0.001)
        check(f"ab_coverage.{plan}.branch_pct", c["branch_pct"], summary["ab_coverage"][plan]["branch_pct"], 0.001)
        check(f"ab_coverage.{plan}.line", c["line"], summary["ab_coverage"][plan]["line"])

    # 6) Final CSVs --------------------------------------------------------
    with (FINAL / "bang_tong_hop_thuc_nghiem.csv").open(encoding="utf-8-sig") as fh:
        rows = list(csv.DictReader(fh))
    row_all = next(r for r in rows if r["nhom"] == "Toan bo bo test mac dinh")
    check("csv.tong_hop.total.tong_test", int(row_all["tong_test"]), total_tests)
    check("csv.tong_hop.total.test_co_mock", int(row_all["test_co_mock"]), total_mock)
    check("csv.tong_hop.total.test_khong_mock", int(row_all["test_khong_mock"]), total_tests - total_mock)
    check("csv.tong_hop.total.surefire_trung_binh_s", float(row_all["surefire_trung_binh_s"]), mean_surefire, 0.001)
    check("csv.tong_hop.total.coverage_line_pct", float(row_all["coverage_line_pct"]), cov_sys["line_pct"], 0.001)

    with (FINAL / "bang_doi_chung_ab.csv").open(encoding="utf-8-sig") as fh:
        ab_csv = {r["chi_so"]: r for r in csv.DictReader(fh)}
    check("csv.ab.per_call_us.mean.a", float(ab_csv["per_call_us mean"]["plan_a"]),
          round(statistics.mean(per_plan["A"]), 3), 0.001)
    check("csv.ab.per_call_us.mean.b", float(ab_csv["per_call_us mean"]["plan_b"]),
          round(statistics.mean(per_plan["B"]), 3), 0.001)
    check("csv.ab.ratio", float(ab_csv["ratio B/A mean"]["plan_a"]),
          round(statistics.mean(ratios), 3), 0.001)
    check("csv.ab.ratio_of_means", float(ab_csv["ratio B/A of means"]["plan_a"]),
          round(b_mean / a_mean, 3), 0.001)
    check("csv.ab.improvement_of_means", float(ab_csv["improvement A vs B of means %"]["plan_a"]),
          round((1 - a_mean / b_mean) * 100, 3), 0.001)

    # ------------------------------------------------------------ report
    print(f"checks performed : {checks}")
    print(f"mismatches       : {len(problems)}")
    for p in problems:
        print(" ", p)
    if problems:
        return 1
    print("ALL CROSS-CHECKS PASSED")
    return 0


if __name__ == "__main__":
    sys.exit(main())
