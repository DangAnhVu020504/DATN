#!/usr/bin/env python3
"""Build runtime summaries for the full suite and the A/B experiment."""
from __future__ import annotations

import csv
import re
import statistics
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SUITE_DIR = ROOT / "experiment-results" / "raw" / "suite"
AB_RAW = ROOT / "experiment-results" / "raw" / "ab" / "ab-runs-raw.csv"
OUT_DIR = ROOT / "experiment-results"

AB_RE = re.compile(
    r"AB_RESULT plan=(?P<plan>[AB]) run=(?P<run>\d+) warmup=(?P<warmup>\d+) "
    r"iterations=(?P<iterations>\d+) total_ns=(?P<total_ns>\d+) "
    r"per_call_us=(?P<per_call_us>[\d.]+) context_startup_ms=(?P<context_startup_ms>-?\d+)"
)
MAVEN_TIME_RE = re.compile(r"Total time:\s+(?:(\d+):)?([\d.]+)\s+(s|min)")


def parse_maven_seconds(log: Path) -> float:
    text = log.read_text(encoding="utf-8", errors="replace")
    matches = MAVEN_TIME_RE.findall(text)
    if not matches:
        raise ValueError(f"No Maven total time in {log}")
    minutes, value, unit = matches[-1]
    if minutes:
        seconds = int(minutes) * 60.0 + float(value)
    elif unit == "min":
        seconds = float(value) * 60.0
    else:
        seconds = float(value)
    return round(seconds, 3)


def surefire_totals(directory: Path) -> dict[str, float]:
    totals = {"tests": 0, "failures": 0, "errors": 0, "skipped": 0, "time": 0.0}
    for xml_file in directory.glob("TEST-*.xml"):
        suite = ET.parse(xml_file).getroot()
        totals["tests"] += int(suite.attrib.get("tests", 0))
        totals["failures"] += int(suite.attrib.get("failures", 0))
        totals["errors"] += int(suite.attrib.get("errors", 0))
        totals["skipped"] += int(suite.attrib.get("skipped", 0))
        totals["time"] += float(suite.attrib.get("time", 0.0))
    totals["time"] = round(totals["time"], 3)
    return totals


def stats(values: list[float]) -> dict[str, float]:
    return {
        "n": len(values),
        "mean": statistics.mean(values),
        "median": statistics.median(values),
        "min": min(values),
        "max": max(values),
        "stdev": statistics.stdev(values) if len(values) > 1 else 0.0,
    }


def main() -> None:
    suite_rows = []
    for index in range(0, 6):
        tag = f"{index:02d}"
        log = SUITE_DIR / f"run-{tag}.log" if index else SUITE_DIR / "run-00-warmup.log"
        report_dir = SUITE_DIR / f"run-{tag}-surefire"
        maven_seconds = parse_maven_seconds(log)
        totals = surefire_totals(report_dir)
        suite_rows.append(
            {
                "run": "warmup" if index == 0 else index,
                "maven_total_seconds": maven_seconds,
                "surefire_total_seconds": totals["time"],
                "tests": totals["tests"],
                "failures": totals["failures"],
                "errors": totals["errors"],
                "skipped": totals["skipped"],
                "pass_rate_pct": round(totals["tests"] * 100.0 / totals["tests"], 3),
                "fail_rate_pct": round((totals["failures"] + totals["errors"]) * 100.0 / totals["tests"], 3),
            }
        )

    with (OUT_DIR / "suite-runs-raw.csv").open("w", newline="", encoding="utf-8-sig") as fh:
        writer = csv.DictWriter(fh, fieldnames=list(suite_rows[0].keys()))
        writer.writeheader()
        writer.writerows(suite_rows)

    ab_rows = []
    with AB_RAW.open(encoding="utf-8-sig", newline="") as fh:
        for row in csv.DictReader(fh):
            match = AB_RE.search(row["ab_result"])
            if not match:
                raise ValueError(f"Cannot parse AB result: {row}")
            ab_rows.append(
                {
                    "sequence": int(row["sequence"]),
                    "plan": match.group("plan"),
                    "run": int(match.group("run")),
                    "wall_sec": float(row["wall_sec"]),
                    "total_ns": int(match.group("total_ns")),
                    "per_call_us": float(match.group("per_call_us")),
                    "context_startup_ms": int(match.group("context_startup_ms")),
                    "warmup_calls": int(match.group("warmup")),
                    "measured_calls": int(match.group("iterations")),
                }
            )

    by_plan: dict[str, dict[int, dict]] = {"A": {}, "B": {}}
    for row in ab_rows:
        by_plan[row["plan"]][row["run"]] = row

    paired_rows = []
    for run in range(1, 11):
        a = by_plan["A"][run]
        b = by_plan["B"][run]
        paired_rows.append(
            {
                "run": run,
                "a_wall_sec": a["wall_sec"],
                "b_wall_sec": b["wall_sec"],
                "a_total_ns": a["total_ns"],
                "b_total_ns": b["total_ns"],
                "a_per_call_us": a["per_call_us"],
                "b_per_call_us": b["per_call_us"],
                "b_context_startup_ms": b["context_startup_ms"],
                "per_call_improvement_pct": round((b["per_call_us"] - a["per_call_us"]) * 100.0 / b["per_call_us"], 3),
                "speed_ratio_b_over_a": round(b["per_call_us"] / a["per_call_us"], 3),
            }
        )

    with (OUT_DIR / "paired-comparison.csv").open("w", newline="", encoding="utf-8-sig") as fh:
        writer = csv.DictWriter(fh, fieldnames=list(paired_rows[0].keys()))
        writer.writeheader()
        writer.writerows(paired_rows)

    summary_rows = []

    def add_summary(category: str, label: str, values: list[float], unit: str) -> None:
        result = stats(values)
        summary_rows.append(
            {
                "category": category,
                "label": label,
                "n": result["n"],
                "mean": round(result["mean"], 3),
                "median": round(result["median"], 3),
                "min": round(result["min"], 3),
                "max": round(result["max"], 3),
                "stdev": round(result["stdev"], 3),
                "unit": unit,
            }
        )

    official = [row for row in suite_rows if row["run"] != "warmup"]
    add_summary("full_suite", "maven_total_seconds", [row["maven_total_seconds"] for row in official], "s")
    add_summary("full_suite", "surefire_total_seconds", [row["surefire_total_seconds"] for row in official], "s")

    for plan in ("A", "B"):
        runs = [by_plan[plan][run] for run in range(1, 11)]
        add_summary(f"plan_{plan}", "per_call_us", [row["per_call_us"] for row in runs], "us/call")
        add_summary(f"plan_{plan}", "total_ns", [row["total_ns"] for row in runs], "ns/500 calls")
        add_summary(f"plan_{plan}", "wall_sec", [row["wall_sec"] for row in runs], "s/run")
        if plan == "B":
            add_summary(f"plan_{plan}", "context_startup_ms", [row["context_startup_ms"] for row in runs], "ms")

    a_mean = statistics.mean(row["per_call_us"] for row in by_plan["A"].values())
    b_mean = statistics.mean(row["per_call_us"] for row in by_plan["B"].values())
    summary_rows.append(
        {
            "category": "A_vs_B",
            "label": "per_call_improvement_pct",
            "n": 10,
            "mean": round((b_mean - a_mean) * 100.0 / b_mean, 3),
            "median": "",
            "min": "",
            "max": "",
            "stdev": "",
            "unit": "%",
        }
    )
    summary_rows.append(
        {
            "category": "A_vs_B",
            "label": "speed_ratio_b_over_a",
            "n": 10,
            "mean": round(b_mean / a_mean, 3),
            "median": "",
            "min": "",
            "max": "",
            "stdev": "",
            "unit": "x",
        }
    )

    with (OUT_DIR / "runtime-summary.csv").open("w", newline="", encoding="utf-8-sig") as fh:
        writer = csv.DictWriter(fh, fieldnames=list(summary_rows[0].keys()))
        writer.writeheader()
        writer.writerows(summary_rows)

    print(f"suite official mean Maven: {statistics.mean(r['maven_total_seconds'] for r in official):.3f}s")
    print(f"suite official mean Surefire: {statistics.mean(r['surefire_total_seconds'] for r in official):.3f}s")
    print(f"A per-call mean: {a_mean:.3f} us; B per-call mean: {b_mean:.3f} us")
    print(f"improvement: {(b_mean - a_mean) * 100.0 / b_mean:.3f}%; speed ratio: {b_mean / a_mean:.3f}x")
    print(f"wrote: {OUT_DIR / 'runtime-summary.csv'}")
    print(f"wrote: {OUT_DIR / 'paired-comparison.csv'}")
    print(f"wrote: {OUT_DIR / 'suite-runs-raw.csv'}")


if __name__ == "__main__":
    main()
