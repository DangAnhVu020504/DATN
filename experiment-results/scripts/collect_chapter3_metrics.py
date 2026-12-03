#!/usr/bin/env python3
"""Giai doan 5 - Phan tich so lieu thuc nghiem 50 Mock vs 50 No-Mock.

Doc du lieu tho tu:
  experiment-results/raw/exp50/            (5 luot chay xen ke + 1 luot gop)
  experiment-results/raw/ab2/ab2-runs-raw.csv  (micro-benchmark processPayment)

Xuat ra:
  experiment-results/exp50/summary.json
  experiment-results/exp50/metrics_summary.csv
  experiment-results/exp50/coverage_summary.csv
  experiment-results/exp50/per_run.csv
  experiment-results/exp50/test_inventory.csv
"""
from __future__ import annotations

import csv
import json
import re
import statistics
import xml.etree.ElementTree as ET
from collections import defaultdict
from pathlib import Path

ROOT = Path(r"C:\Users\ANHVU\LEARNING\DATN\DATN-Project")
RAW = ROOT / "experiment-results" / "raw" / "exp50"
AB_RAW = ROOT / "experiment-results" / "raw" / "ab2" / "ab2-runs-raw.csv"
OUT = ROOT / "experiment-results" / "exp50"
OUT.mkdir(parents=True, exist_ok=True)

GROUPS = ("mock", "nomock")
RUNS = [f"{i:02d}" for i in range(1, 6)]

MAVEN_TIME_RE = re.compile(r"Total time:\s+(?:(\d+):)?([\d.]+)\s+(s|min)")
STARTED_RE = re.compile(r"Started\s+\S+\s+in\s+([\d.,]+)\s+seconds")
WALL_RE = re.compile(r"WALL_SEC=([\d.]+)")


def read_text(path: Path) -> str:
    raw = path.read_bytes()
    if raw.startswith(b"\xff\xfe") or raw.startswith(b"\xfe\xff"):
        return raw.decode("utf-16")
    return raw.decode("utf-8", errors="replace")


def parse_maven_seconds(log: Path) -> float:
    m = MAVEN_TIME_RE.findall(read_text(log))
    if not m:
        return 0.0
    minutes, value, unit = m[-1]
    if minutes:
        return round(int(minutes) * 60.0 + float(value), 3)
    if unit == "min":
        return round(float(value) * 60.0, 3)
    return round(float(value), 3)


def parse_wall(log: Path) -> float:
    m = WALL_RE.search(read_text(log))
    return round(float(m.group(1)), 3) if m else 0.0


def parse_started(log: Path) -> float | None:
    m = STARTED_RE.search(read_text(log))
    return round(float(m.group(1).replace(",", ".")), 3) if m else None


def surefire(directory: Path):
    tests = failures = errors = skipped = 0
    per_class = defaultdict(lambda: {"time": 0.0, "nested_time": 0.0})
    per_test = {}
    for xml_file in directory.glob("TEST-*.xml"):
        suite = ET.parse(xml_file).getroot()
        name = suite.attrib["name"]
        top = name.split("$")[0].split(".")[-1]
        tests += int(suite.attrib.get("tests", 0))
        failures += int(suite.attrib.get("failures", 0))
        errors += int(suite.attrib.get("errors", 0))
        skipped += int(suite.attrib.get("skipped", 0))
        t = float(suite.attrib.get("time", 0.0))
        if "$" in name:
            per_class[top]["nested_time"] += t
        else:
            per_class[top]["time"] += t
        for tc in suite.iter("testcase"):
            cn = tc.attrib.get("classname", "")
            ctop = cn.split("$")[0].split(".")[-1]
            per_test[(ctop, tc.attrib.get("name", ""))] = float(tc.attrib.get("time", 0.0))
    time = 0.0
    for data in per_class.values():
        time += data["time"] if data["time"] > 0.0 else data["nested_time"]
    return {
        "tests": tests, "failures": failures, "errors": errors,
        "skipped": skipped, "time": round(time, 3),
    }, per_test


def stats(values):
    values = [v for v in values if v is not None]
    if not values:
        return {"n": 0, "mean": None, "median": None, "min": None, "max": None, "stdev": None}
    return {
        "n": len(values),
        "mean": round(statistics.mean(values), 3),
        "median": round(statistics.median(values), 3),
        "min": round(min(values), 3),
        "max": round(max(values), 3),
        "stdev": round(statistics.stdev(values), 3) if len(values) > 1 else 0.0,
    }


def lookup_times(group_map, cls, method):
    exact = group_map.get((cls, method))
    if exact:
        return exact
    values = []
    for (c, name), times in group_map.items():
        if c == cls and name.startswith(method):
            values.extend(times)
    return values


SERVICE12 = {
    "AdminServiceImpl", "AuthServiceImpl", "CustomerServiceImpl", "DistanceServiceImpl",
    "DriverServiceImpl", "NotificationServiceImpl", "OrderServiceImpl", "PaymentServiceImpl",
    "PricingServiceImpl", "ReviewServiceImpl", "VoucherServiceImpl", "WalletServiceImpl",
}


def load_jacoco(path: Path):
    rows = list(csv.DictReader(path.open(encoding="utf-8-sig")))
    return rows


AB_RE = re.compile(
    r"AB_RESULT plan=(?P<plan>[AB]) run=(?P<run>\S+) warmup=(?P<warmup>\d+) "
    r"iterations=(?P<iterations>\d+) total_ns=(?P<total_ns>\d+) "
    r"per_call_us=(?P<per_call_us>[\d.]+) context_startup_ms=(?P<ctx>-?\d+)"
)


def load_ab_microbench():
    rows = list(csv.DictReader(AB_RAW.open(encoding="utf-8-sig")))
    buckets = {"A": [], "B": []}
    for row in rows:
        m = AB_RE.search(row["ab_result"])
        if not m:
            continue
        buckets[m.group("plan")].append({
            "run": m.group("run"),
            "wall_sec": float(row["wall_sec"]),
            "per_call_us": float(m.group("per_call_us")),
            "total_ns": int(m.group("total_ns")),
            "context_startup_ms": int(m.group("ctx")),
            "warmup": int(m.group("warmup")),
            "iterations": int(m.group("iterations")),
        })
    result = {"warmup_calls": 200, "measured_calls": 500, "pairs": len(buckets["A"])}
    for plan, key in (("A", "plan_a"), ("B", "plan_b")):
        data = buckets[plan]
        result[key] = {
            "per_call_us": stats([d["per_call_us"] for d in data]),
            "wall_sec": stats([d["wall_sec"] for d in data]),
            "context_startup_ms": stats([d["context_startup_ms"] for d in data if d["context_startup_ms"] >= 0]),
        }
    a = sorted(buckets["A"], key=lambda d: int(re.sub(r"\D", "", d["run"])))
    b = sorted(buckets["B"], key=lambda d: int(re.sub(r"\D", "", d["run"])))
    ratios = [bb["per_call_us"] / aa["per_call_us"] for aa, bb in zip(a, b)]
    improvements = [(1 - aa["per_call_us"] / bb["per_call_us"]) * 100.0 for aa, bb in zip(a, b)]
    result["ratio_paired"] = stats(ratios)
    result["improvement_paired_pct"] = stats(improvements)
    return result


def cov_block(rows, include_class=None, package=None):
    agg = defaultdict(int)
    for row in rows:
        if package and row["PACKAGE"] != package:
            continue
        if include_class is not None and row["CLASS"] not in include_class:
            continue
        for k in ("INSTRUCTION", "BRANCH", "LINE", "METHOD"):
            agg[k + "_M"] += int(row[k + "_MISSED"])
            agg[k + "_C"] += int(row[k + "_COVERED"])
    out = {}
    for k in ("INSTRUCTION", "BRANCH", "LINE", "METHOD"):
        c, m = agg[k + "_C"], agg[k + "_M"]
        out[k.lower() + "_pct"] = round(c * 100.0 / (c + m), 2) if (c + m) else None
        out[k.lower()] = f"{c}/{c+m}"
    return out


def main():
    mock_map = json.loads((RAW / "exp50-tag-methods.json").read_text(encoding="utf-8-sig"))["exp-mock"]
    nomock_map = json.loads((RAW / "exp50-nomock-methods.json").read_text(encoding="utf-8-sig"))
    designed = {"mock": len(mock_map), "nomock": sum(len(v) for v in nomock_map.values())}

    per_run = []
    group_times = {g: {"wall": [], "maven": [], "surefire": [], "started": []} for g in GROUPS}
    group_tests = {g: None for g in GROUPS}
    group_per_test = {g: defaultdict(list) for g in GROUPS}

    for r in RUNS:
        for g in GROUPS:
            log = RAW / "logs" / f"run-{r}-{g}.log"
            sf = surefire(RAW / g / f"run-{r}-surefire")
            wall = parse_wall(log)
            maven = parse_maven_seconds(log)
            started = parse_started(log)
            group_times[g]["wall"].append(wall)
            group_times[g]["maven"].append(maven)
            group_times[g]["surefire"].append(sf[0]["time"])
            if started is not None:
                group_times[g]["started"].append(started)
            if group_tests[g] is None:
                group_tests[g] = sf[0]
            for key, t in sf[1].items():
                group_per_test[g][key].append(t)
            per_run.append({
                "run": int(r), "group": g, "wall_sec": wall, "maven_total_sec": maven,
                "surefire_sec": sf[0]["time"], "spring_started_sec": started,
                "designed_cases": designed[g], "tests": sf[0]["tests"],
                "failures": sf[0]["failures"],
                "errors": sf[0]["errors"], "skipped": sf[0]["skipped"],
            })

    # sanity: 50 test case thiết kế mỗi nhóm, cùng số lượt thực thi, 0 lỗi.
    # PR-03 là @ParameterizedTest 4 bộ dữ liệu nên Surefire đếm nhiều hơn 50 lượt.
    assert designed["mock"] == 50 and designed["nomock"] == 50, designed
    for row in per_run:
        assert row["designed_cases"] == designed[row["group"]], row
        assert row["failures"] == 0 and row["errors"] == 0, row
    paired_executions = {row["group"]: row["tests"] for row in per_run}
    assert len(set(paired_executions.values())) == 1, paired_executions
    executions = paired_executions["mock"]

    with (OUT / "per_run.csv").open("w", newline="", encoding="utf-8-sig") as fh:
        w = csv.DictWriter(fh, fieldnames=list(per_run[0].keys()))
        w.writeheader()
        w.writerows(per_run)

    # coverage
    cov_mock = load_jacoco(RAW / "coverage" / "jacoco-mock-run-05.csv")
    cov_nomock = load_jacoco(RAW / "coverage" / "jacoco-nomock-run-05.csv")
    cov_combined = load_jacoco(RAW / "coverage" / "jacoco-combined.csv")

    cov = {}
    for label, rows in (("mock", cov_mock), ("nomock", cov_nomock), ("combined", cov_combined)):
        cov[label] = {
            "service12": cov_block(rows, include_class=SERVICE12),
            "service_package": cov_block(rows, package="com.speed.delivery.service.impl"),
        }

    summary = {
        "source_commit": "08bc115731d78461adca0eeed2e5d601d7f4c653",
        "branch": "version2",
        "scope": "50 test dung Mockito (exp-mock) vs 50 test khong dung Mockito (exp-nomock)",
        "environment": {
            "os": "Windows 11", "jdk": "Oracle JDK 21.0.10",
            "maven": "Apache Maven 3.9.16", "spring_boot": "3.4.1",
            "jacoco": "0.8.12", "surefire": "3.5.2", "h2": "2.3.232",
        },
        "runs_per_group": 5,
        "run_order": ["M->N", "N->M", "M->N", "N->M", "M->N"],
        "test_cases": {
            "designed_per_group": 50,
            "executions_per_group": executions,
            "note": "PR-03 là @ParameterizedTest với 4 bộ dữ liệu nên Surefire đếm 53 lượt cho mỗi nhóm.",
        },
        "per_run": per_run,
        "group": {},
        "coverage": cov,
        "commands": {
            "mock": 'mvn -B -f speed-backend/pom.xml clean test "-Dgroups=exp-mock"',
            "nomock": 'mvn -B -f speed-backend/pom.xml clean test "-Dgroups=exp-nomock"',
            "combined": 'mvn -B -f speed-backend/pom.xml clean test "-Dgroups=exp-mock | exp-nomock"',
        },
    }

    for g in GROUPS:
        total_tests = group_tests[g]["tests"]
        per_test_all = []
        for times in group_per_test[g].values():
            per_test_all.extend(times)
        summary["group"][g] = {
            "designed_cases": designed[g],
            "tests": total_tests,
            "wall_sec": stats(group_times[g]["wall"]),
            "maven_total_sec": stats(group_times[g]["maven"]),
            "surefire_sec": stats(group_times[g]["surefire"]),
            "spring_started_sec": stats(group_times[g]["started"]),
            "per_test_ms_mean_of_runs": round(statistics.mean(group_times[g]["surefire"]) * 1000.0 / designed[g], 2),
            "per_execution_ms_mean_of_runs": round(statistics.mean(group_times[g]["surefire"]) * 1000.0 / total_tests, 2),
            "per_test_surefire": stats(per_test_all),
        }

    m_maven = summary["group"]["mock"]["maven_total_sec"]["mean"]
    n_maven = summary["group"]["nomock"]["maven_total_sec"]["mean"]
    m_sf = summary["group"]["mock"]["surefire_sec"]["mean"]
    n_sf = summary["group"]["nomock"]["surefire_sec"]["mean"]
    summary["ratio"] = {
        "maven_nomock_over_mock": round(n_maven / m_maven, 3) if m_maven else None,
        "surefire_nomock_over_mock": round(n_sf / m_sf, 3) if m_sf else None,
        "maven_nomock_more_pct": round((n_maven - m_maven) * 100.0 / n_maven, 3) if n_maven else None,
    }

    # combined run (luot thu 11): chay ca hai tag trong cung mot luot -> cot "Tong thuc nghiem"
    comb_log = RAW / "logs" / "combined.log"
    comb_sf = surefire(RAW / "combined-surefire")
    summary["combined_run"] = {
        "designed_cases": designed["mock"] + designed["nomock"],
        "tests": comb_sf[0]["tests"],
        "failures": comb_sf[0]["failures"],
        "errors": comb_sf[0]["errors"],
        "skipped": comb_sf[0]["skipped"],
        "surefire_sec": comb_sf[0]["time"],
        "maven_total_sec": parse_maven_seconds(comb_log),
        "spring_started_sec": parse_started(comb_log),
        "per_test_ms": round(comb_sf[0]["time"] * 1000.0 / (designed["mock"] + designed["nomock"]), 2)
        if (designed["mock"] + designed["nomock"]) else None,
        "per_execution_ms": round(comb_sf[0]["time"] * 1000.0 / comb_sf[0]["tests"], 2)
        if comb_sf[0]["tests"] else None,
    }
    assert summary["combined_run"]["designed_cases"] == 100, summary["combined_run"]
    assert summary["combined_run"]["tests"] == 2 * executions, summary["combined_run"]
    assert summary["combined_run"]["failures"] == 0 and summary["combined_run"]["errors"] == 0, summary["combined_run"]

    # micro-benchmark processPayment (A = Mockito, B = Repository that + H2)
    ab = load_ab_microbench()
    summary["microbench"] = ab
    a_mean = ab["plan_a"]["per_call_us"]["mean"]
    b_mean = ab["plan_b"]["per_call_us"]["mean"]
    summary["microbench"]["ratio_b_over_a"] = round(b_mean / a_mean, 3) if a_mean else None
    summary["microbench"]["improvement_a_vs_b_pct"] = round((1 - a_mean / b_mean) * 100.0, 3) if b_mean else None

    (OUT / "summary.json").write_text(json.dumps(summary, ensure_ascii=False, indent=2), encoding="utf-8")

    # metrics_summary.csv
    with (OUT / "metrics_summary.csv").open("w", newline="", encoding="utf-8-sig") as fh:
        w = csv.writer(fh)
        w.writerow(["nhom", "so_test", "luot_thuc_thi", "wall_tb_s", "maven_tb_s", "surefire_tb_s",
                    "spring_khoi_dong_tb_s", "ms_moi_test", "ms_moi_luot",
                    "min_surefire_s", "max_surefire_s", "do_lech_chuan_s"])
        for g in GROUPS:
            d = summary["group"][g]
            name = "50 test dung Mock" if g == "mock" else "50 test khong dung Mock"
            w.writerow([name, d["designed_cases"], d["tests"], d["wall_sec"]["mean"],
                        d["maven_total_sec"]["mean"], d["surefire_sec"]["mean"],
                        d["spring_started_sec"]["mean"] or "N/A",
                        d["per_test_ms_mean_of_runs"], d["per_execution_ms_mean_of_runs"],
                        d["surefire_sec"]["min"], d["surefire_sec"]["max"],
                        d["surefire_sec"]["stdev"]])

    # coverage_summary.csv
    with (OUT / "coverage_summary.csv").open("w", newline="", encoding="utf-8-sig") as fh:
        w = csv.writer(fh)
        w.writerow(["pham_vi", "nhom", "line_pct", "branch_pct", "method_pct", "instruction_pct", "line", "branch"])
        for label, data in cov.items():
            for scope, b in data.items():
                w.writerow([scope, label, b["line_pct"], b["branch_pct"], b["method_pct"],
                            b["instruction_pct"], b["line"], b["branch"]])

    # test_inventory.csv (catalog mapping)
    with (OUT / "test_inventory.csv").open("w", newline="", encoding="utf-8-sig") as fh:
        w = csv.writer(fh)
        w.writerow(["nhom", "ma_catalog", "lop_test", "phuong_thuc", "surefire_s_tb", "nguon"])
        for entry in mock_map:
            cls, method = entry.split(".", 1)
            times = lookup_times(group_per_test["mock"], cls, method)
            w.writerow(["mock", "", cls, method, round(statistics.mean(times), 4) if times else "N/A", "exp-mock"])
        for cls, items in nomock_map.items():
            for method, dn in items:
                times = lookup_times(group_per_test["nomock"], cls, method)
                ma = dn.split(":")[0].strip() if ":" in dn else ""
                w.writerow(["nomock", ma, cls, method, round(statistics.mean(times), 4) if times else "N/A", "exp-nomock"])

    print("mock  maven mean:", m_maven, "surefire mean:", m_sf, "started:", summary["group"]["mock"]["spring_started_sec"]["mean"])
    print("nomock maven mean:", n_maven, "surefire mean:", n_sf, "started:", summary["group"]["nomock"]["spring_started_sec"]["mean"])
    print("ratio maven:", summary["ratio"]["maven_nomock_over_mock"], "surefire:", summary["ratio"]["surefire_nomock_over_mock"])
    cr = summary["combined_run"]
    print("combined tests:", cr["tests"], "maven:", cr["maven_total_sec"], "surefire:", cr["surefire_sec"], "started:", cr["spring_started_sec"], "ms/test:", cr["per_test_ms"])
    print("WROTE", OUT)


if __name__ == "__main__":
    main()
