import csv
import json
import re
import statistics
import xml.etree.ElementTree as ET
from collections import Counter, defaultdict
from pathlib import Path

ROOT = Path(r"C:\Users\ANHVU\LEARNING\DATN\DATN-Project")
SUITE = ROOT / "experiment-results" / "raw" / "suite"
AB = ROOT / "experiment-results" / "raw" / "ab2" / "ab2-runs-raw.csv"
INV = ROOT / "experiment-results" / "test-inventory.csv"
OUT = ROOT / "experiment-results" / "final"
OUT.mkdir(parents=True, exist_ok=True)

RUNS = ["06", "07", "08", "09", "10"]


def read_text_any(path: Path) -> str:
    raw = path.read_bytes()
    if raw.startswith(b"\xff\xfe") or raw.startswith(b"\xfe\xff"):
        return raw.decode("utf-16")
    return raw.decode("utf-8", errors="replace")


def parse_maven_seconds(log: Path) -> float:
    text = read_text_any(log)
    matches = re.findall(r"Total time:\s+(?:(\d+):)?([\d.]+)\s+(s|min)", text)
    minutes, value, unit = matches[-1]
    if minutes:
        return round(int(minutes) * 60.0 + float(value), 3)
    if unit == "min":
        return round(float(value) * 60.0, 3)
    return round(float(value), 3)


def surefire(directory: Path):
    totals = Counter()
    per_class = defaultdict(lambda: Counter())
    for xml_file in directory.glob("TEST-*.xml"):
        suite = ET.parse(xml_file).getroot()
        name = suite.attrib["name"]
        top = name.split("$")[0]
        for key in ("tests", "failures", "errors", "skipped"):
            value = int(suite.attrib.get(key, 0))
            totals[key] += value
            per_class[top][key] += value
        time = float(suite.attrib.get("time", 0.0))
        if "$" in name:
            per_class[top]["nested_time"] += time
        else:
            per_class[top]["time"] += time
    for data in per_class.values():
        if data["time"] == 0.0 and data["nested_time"] > 0.0:
            data["time"] = data["nested_time"]
        totals["time"] += data["time"]
    totals["time"] = round(totals["time"], 3)
    return totals, per_class


SERVICE12 = {
    "AdminServiceImpl", "AuthServiceImpl", "CustomerServiceImpl", "DistanceServiceImpl",
    "DriverServiceImpl", "NotificationServiceImpl", "OrderServiceImpl", "PaymentServiceImpl",
    "PricingServiceImpl", "ReviewServiceImpl", "VoucherServiceImpl", "WalletServiceImpl",
}


def jacoco(path: Path):
    rows = list(csv.DictReader(path.open(encoding="utf-8-sig")))
    system = Counter()
    service = Counter()
    package = Counter()
    payment = Counter()
    for row in rows:
        package_name = row["PACKAGE"]
        cls = row["CLASS"]
        if cls in {"PaymentMockExperiment", "PaymentRealRepositoryExperiment"}:
            continue
        vals = {
            "line_c": int(row["LINE_COVERED"]), "line_m": int(row["LINE_MISSED"]),
            "branch_c": int(row["BRANCH_COVERED"]), "branch_m": int(row["BRANCH_MISSED"]),
            "method_c": int(row["METHOD_COVERED"]), "method_m": int(row["METHOD_MISSED"]),
            "instr_c": int(row["INSTRUCTION_COVERED"]), "instr_m": int(row["INSTRUCTION_MISSED"]),
        }
        for k, v in vals.items():
            system[k] += v
        if package_name == "com.speed.delivery.service.impl":
            for k, v in vals.items():
                package[k] += v
        if package_name == "com.speed.delivery.service.impl" and cls in SERVICE12:
            for k, v in vals.items():
                service[k] += v
        if cls == "PaymentServiceImpl":
            for k, v in vals.items():
                payment[k] += v

    def pct(c, m):
        return round(c * 100.0 / (c + m), 2) if (c + m) else None

    def block(d):
        return {
            "line_pct": pct(d["line_c"], d["line_m"]),
            "branch_pct": pct(d["branch_c"], d["branch_m"]),
            "method_pct": pct(d["method_c"], d["method_m"]),
            "instruction_pct": pct(d["instr_c"], d["instr_m"]),
            "line": f"{d['line_c']}/{d['line_c']+d['line_m']}",
            "branch": f"{d['branch_c']}/{d['branch_c']+d['branch_m']}",
        }

    return {"system": block(system), "service12": block(service), "service_package": block(package), "payment": block(payment)}


def payment_coverage(path: Path):
    rows = list(csv.DictReader(path.open(encoding="utf-8-sig")))
    for row in rows:
        if row["CLASS"] == "PaymentServiceImpl":
            lc, lm = int(row["LINE_COVERED"]), int(row["LINE_MISSED"])
            bc, bm = int(row["BRANCH_COVERED"]), int(row["BRANCH_MISSED"])
            return {
                "line_pct": round(lc * 100.0 / (lc + lm), 2) if (lc + lm) else None,
                "branch_pct": round(bc * 100.0 / (bc + bm), 2) if (bc + bm) else None,
                "line": f"{lc}/{lc+lm}", "branch": f"{bc}/{bc+bm}",
            }
    return {"line_pct": None, "branch_pct": None, "line": "N/A", "branch": "N/A"}


def stats(vals):
    if not vals:
        return {"n": 0, "mean": None, "median": None, "min": None, "max": None, "stdev": None}
    return {
        "n": len(vals),
        "mean": round(statistics.mean(vals), 3),
        "median": round(statistics.median(vals), 3),
        "min": round(min(vals), 3),
        "max": round(max(vals), 3),
        "stdev": round(statistics.stdev(vals), 3) if len(vals) > 1 else 0.0,
    }


def main():
    inv_rows = list(csv.DictReader(INV.open(encoding="utf-8-sig")))
    inv_rows = [r for r in inv_rows if r["classification"] not in {"A/B Experiment (Mockito)", "A/B Experiment (Spring Context + H2)"}]
    class_to_group = {r["test_class"]: r["classification"] for r in inv_rows}

    suite_runs = []
    group_time_by_run = defaultdict(list)
    service_time_by_run = []
    service_mock_time_by_run = []
    service_nomock_time_by_run = []
    service_inventory_classes = {r["test_class"] for r in inv_rows if r["test_class"].endswith("ServiceImplTest")}
    service_mock_classes = {r["test_class"] for r in inv_rows if r["test_class"].endswith("ServiceImplTest") and r["uses_mock"].strip() == "Yes"}
    service_nomock_classes = service_inventory_classes - service_mock_classes
    for tag in RUNS:
        log = SUITE / f"run-{tag}.log"
        totals, per_class = surefire(SUITE / f"run-{tag}-surefire")
        simple_times = {full.split(".")[-1]: data["time"] for full, data in per_class.items()}
        run_group_sums = Counter()
        for cls, grp in class_to_group.items():
            run_group_sums[grp] += simple_times.get(cls, 0.0)
        for grp, total in run_group_sums.items():
            group_time_by_run[grp].append(total)
        service_time_by_run.append(sum(simple_times.get(cls, 0.0) for cls in service_inventory_classes))
        service_mock_time_by_run.append(sum(simple_times.get(cls, 0.0) for cls in service_mock_classes))
        service_nomock_time_by_run.append(sum(simple_times.get(cls, 0.0) for cls in service_nomock_classes))
        suite_runs.append({"run": tag, "maven_sec": parse_maven_seconds(log), **totals})
        print(f"run-{tag}: maven={suite_runs[-1]['maven_sec']}s surefire={totals['time']}s tests={totals['tests']} service={round(service_time_by_run[-1], 3)}s")

    group_classes = Counter()
    group_counts = Counter()
    group_mock = Counter()
    service_classes = set()
    service_tests = service_mock = 0
    for r in inv_rows:
        cls = r["test_class"]
        grp = r["classification"]
        n = int(r["executions"])
        group_classes[grp] += 1
        group_counts[grp] += n
        if r["uses_mock"].strip() == "Yes":
            group_mock[grp] += n
        if cls.endswith("ServiceImplTest"):
            service_classes.add(cls)
            service_tests += n
            if r["uses_mock"].strip() == "Yes":
                service_mock += n

    total_tests = sum(group_counts.values())
    total_mock = sum(group_mock.values())
    total_nomock = total_tests - total_mock
    assert total_tests == 524, total_tests
    assert service_tests == 180, service_tests
    assert service_mock == 148, service_mock

    print("groups:")
    groups = []
    for grp in group_counts:
        times = group_time_by_run[grp]
        groups.append({
            "group": grp,
            "classes": group_classes[grp],
            "tests": group_counts[grp],
            "mock": group_mock[grp],
            "nomock": group_counts[grp] - group_mock[grp],
            "surefire_mean_sec": round(statistics.mean(times), 3),
            "surefire_run10_sec": round(times[-1], 3),
        })
        print(groups[-1])

    ab_rows = list(csv.DictReader(AB.open(encoding="utf-8-sig")))
    pat = re.compile(r"AB_RESULT plan=(?P<plan>[AB]) run=(?P<run>\S+) warmup=(?P<warmup>\d+) iterations=(?P<iterations>\d+) total_ns=(?P<total_ns>\d+) per_call_us=(?P<per_call_us>[\d.]+) context_startup_ms=(?P<ctx>-?\d+)")
    ab = {"A": [], "B": []}
    for row in ab_rows:
        m = pat.search(row["ab_result"])
        assert m, row
        ab[m.group("plan")].append({
            "run": m.group("run"), "wall_sec": float(row["wall_sec"]), "per_call_us": float(m.group("per_call_us")),
            "total_ns": int(m.group("total_ns")), "context_startup_ms": int(m.group("ctx")),
            "warmup": int(m.group("warmup")), "iterations": int(m.group("iterations")),
        })

    ab_stats = {}
    for plan in ("A", "B"):
        ab_stats[plan] = {
            "per_call_us": stats([r["per_call_us"] for r in ab[plan]]),
            "wall_sec": stats([r["wall_sec"] for r in ab[plan]]),
            "total_ns": stats([r["total_ns"] for r in ab[plan]]),
            "context_startup_ms": stats([r["context_startup_ms"] for r in ab[plan] if r["context_startup_ms"] >= 0]),
        }
    a_sorted = sorted(ab["A"], key=lambda r: int(r["run"][1:]))
    b_sorted = sorted(ab["B"], key=lambda r: int(r["run"][1:]))
    paired_ratios = [b["per_call_us"] / a["per_call_us"] for a, b in zip(a_sorted, b_sorted)]
    improvements = [(1 - a["per_call_us"] / b["per_call_us"]) * 100 for a, b in zip(a_sorted, b_sorted)]
    a_mean = ab_stats["A"]["per_call_us"]["mean"]
    b_mean = ab_stats["B"]["per_call_us"]["mean"]
    ratio_of_means = round(b_mean / a_mean, 3)
    improvement_of_means = round((1 - a_mean / b_mean) * 100, 3)
    ab_summary = {
        "plan_a": ab_stats["A"], "plan_b": ab_stats["B"],
        "ratio_b_over_a": stats(paired_ratios), "improvement_pct": stats(improvements),
        "ratio_of_means": ratio_of_means, "improvement_of_means_pct": improvement_of_means,
        "warmup_calls": 200, "measured_calls": 500, "measured_pairs": len(paired_ratios),
    }
    print("A/B:", json.dumps(ab_summary, ensure_ascii=False, indent=2))

    cov = jacoco(SUITE / "run-10-jacoco.csv")
    ab_cov = {plan: payment_coverage(AB.parent / f"cov-{plan}-clean-jacoco.csv") for plan in ("A", "B")}
    print("coverage:", json.dumps(cov, indent=2))
    print("A/B PaymentServiceImpl coverage:", json.dumps(ab_cov, indent=2))

    suite_mean = round(statistics.mean(r["time"] for r in suite_runs), 3)
    summary = {
        "source_commit": "08bc115731d78461adca0eeed2e5d601d7f4c653",
        "branch": "version2",
        "generated_at": "2026-11-23",
        "environment": {"os": "Windows 11", "jdk": "Oracle JDK 21.0.10", "maven": "Apache Maven 3.9.16", "spring_boot": "3.4.1", "jacoco": "0.8.12", "surefire": "3.5.2"},
        "suite_runs": [{"run": r["run"], "maven_sec": r["maven_sec"], "surefire_sec": r["time"], "tests": r["tests"], "failures": r["failures"], "errors": r["errors"], "skipped": r["skipped"]} for r in suite_runs],
        "suite_run_count": len(suite_runs),
        "suite_surefire_mean_sec": suite_mean,
        "totals": {"classes": len(inv_rows), "tests": total_tests, "mock": total_mock, "nomock": total_nomock},
        "service12": {
            "classes": len(service_classes), "tests": service_tests, "mock": service_mock, "nomock": service_tests - service_mock,
            "surefire_mean_sec": round(statistics.mean(service_time_by_run), 3),
            "surefire_mock_mean_sec": round(statistics.mean(service_mock_time_by_run), 3),
            "surefire_nomock_mean_sec": round(statistics.mean(service_nomock_time_by_run), 3),
            "mock_per_test_ms": round(statistics.mean(service_mock_time_by_run) * 1000.0 / service_mock, 2),
            "nomock_per_test_ms": round(statistics.mean(service_nomock_time_by_run) * 1000.0 / (service_tests - service_mock), 2),
        },
        "groups": groups,
        "ab": ab_summary,
        "ab_coverage": ab_cov,
        "coverage": cov,
        "commands": {
            "suite": "mvn -B clean verify",
            "ab_a": 'mvn -B "-Dtest=PaymentMockExperiment" "-Djacoco.skip=true" "-Dab.run=A<n>" test',
            "ab_b": 'mvn -B "-Dtest=PaymentRealRepositoryExperiment" "-Djacoco.skip=true" "-Dab.run=B<n>" test',
        },
    }
    (OUT / "summary.json").write_text(json.dumps(summary, ensure_ascii=False, indent=2), encoding="utf-8")

    with (OUT / "bang_tong_hop_thuc_nghiem.csv").open("w", newline="", encoding="utf-8-sig") as fh:
        w = csv.writer(fh)
        w.writerow(["nhom", "so_lop_test", "tong_test", "test_co_mock", "test_khong_mock", "surefire_trung_binh_s", "so_lan_chay", "coverage_line_pct", "coverage_branch_pct", "pham_vi_coverage", "nguon"])
        w.writerow(["Toan bo bo test mac dinh", 53, 524, total_mock, total_nomock, suite_mean, 5, cov["system"]["line_pct"], cov["system"]["branch_pct"], "Toan he thong", "Surefire + JaCoCo run-06..run-10"])
        w.writerow(["12 Service impl", len(service_classes), service_tests, service_mock, service_tests - service_mock, round(statistics.mean(service_time_by_run), 3), 5, cov["service12"]["line_pct"], cov["service12"]["branch_pct"], "12 lop service", "test-inventory + JaCoCo run-10"])
        w.writerow(["Ngoai 12 Service", 41, total_tests - service_tests, total_mock - service_mock, total_nomock - (service_tests - service_mock), round(suite_mean - statistics.mean(service_time_by_run), 3), 5, cov["system"]["line_pct"], cov["system"]["branch_pct"], "Toan he thong", "Surefire + JaCoCo run-10"])
        w.writerow(["A/B Plan A - PaymentServiceImpl.processPayment (Mockito)", 1, 1, 1, 0, ab_stats["A"]["wall_sec"]["mean"], 10, ab_cov["A"]["line_pct"], ab_cov["A"]["branch_pct"], "PaymentServiceImpl (chi A/B)", "A/B raw 10 cap, 500 measured calls/run; JaCoCo clean test"])
        w.writerow(["A/B Plan B - PaymentServiceImpl.processPayment (Repository that + H2)", 1, 1, 0, 1, ab_stats["B"]["wall_sec"]["mean"], 10, ab_cov["B"]["line_pct"], ab_cov["B"]["branch_pct"], "PaymentServiceImpl (chi A/B)", "A/B raw 10 cap, 500 measured calls/run; JaCoCo clean test"])

    with (OUT / "nhom_test.csv").open("w", newline="", encoding="utf-8-sig") as fh:
        w = csv.DictWriter(fh, fieldnames=list(groups[0].keys()))
        w.writeheader()
        w.writerows(groups)

    with (OUT / "bang_doi_chung_ab.csv").open("w", newline="", encoding="utf-8-sig") as fh:
        w = csv.writer(fh)
        w.writerow(["chi_so", "plan_a", "plan_b"])
        w.writerow(["So lan chay do", 10, 10])
        w.writerow(["Warm-up calls", 200, 200])
        w.writerow(["Measured calls/run", 500, 500])
        w.writerow(["per_call_us mean", ab_stats["A"]["per_call_us"]["mean"], ab_stats["B"]["per_call_us"]["mean"]])
        w.writerow(["per_call_us median", ab_stats["A"]["per_call_us"]["median"], ab_stats["B"]["per_call_us"]["median"]])
        w.writerow(["per_call_us min", ab_stats["A"]["per_call_us"]["min"], ab_stats["B"]["per_call_us"]["min"]])
        w.writerow(["per_call_us max", ab_stats["A"]["per_call_us"]["max"], ab_stats["B"]["per_call_us"]["max"]])
        w.writerow(["per_call_us stdev", ab_stats["A"]["per_call_us"]["stdev"], ab_stats["B"]["per_call_us"]["stdev"]])
        w.writerow(["wall_sec mean", ab_stats["A"]["wall_sec"]["mean"], ab_stats["B"]["wall_sec"]["mean"]])
        w.writerow(["context_startup_ms mean", "N/A", ab_stats["B"]["context_startup_ms"]["mean"]])
        w.writerow(["ratio B/A mean", round(ab_summary["ratio_b_over_a"]["mean"], 3), ""])
        w.writerow(["improvement A vs B mean %", round(ab_summary["improvement_pct"]["mean"], 3), ""])
        w.writerow(["ratio B/A of means", ratio_of_means, ""])
        w.writerow(["improvement A vs B of means %", improvement_of_means, ""])

    print("WROTE", OUT)


if __name__ == "__main__":
    main()
