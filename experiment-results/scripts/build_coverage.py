#!/usr/bin/env python3
"""Compute weighted JaCoCo coverage for the thesis scopes."""
from __future__ import annotations

import csv
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
JACOCO_CSV = ROOT / "experiment-results" / "raw" / "suite" / "run-05-jacoco.csv"
OUT = ROOT / "experiment-results" / "jacoco-summary.csv"

SERVICE_12 = [
    "AdminServiceImpl",
    "AuthServiceImpl",
    "CustomerServiceImpl",
    "DistanceServiceImpl",
    "DriverServiceImpl",
    "NotificationServiceImpl",
    "OrderServiceImpl",
    "PaymentServiceImpl",
    "PricingServiceImpl",
    "ReviewServiceImpl",
    "VoucherServiceImpl",
    "WalletServiceImpl",
]
SERVICE_IMPL_PACKAGE = "com.speed.delivery.service.impl"

COUNTERS = [
    ("LINE", "line"),
    ("BRANCH", "branch"),
    ("METHOD", "method"),
    ("INSTRUCTION", "instruction"),
]


def empty() -> dict[str, int]:
    totals: dict[str, int] = {}
    for counter, prefix in COUNTERS:
        totals[f"{prefix}_missed"] = 0
        totals[f"{prefix}_covered"] = 0
    return totals


def add(target: dict[str, int], row: dict[str, str]) -> None:
    for counter, prefix in COUNTERS:
        target[f"{prefix}_missed"] += int(row[f"{counter}_MISSED"])
        target[f"{prefix}_covered"] += int(row[f"{counter}_COVERED"])


def pct(covered: int, missed: int) -> str:
    total = covered + missed
    if total == 0:
        return "N/A"
    return f"{covered * 100.0 / total:.2f}"


def to_row(scope: str, classes: str, totals: dict[str, int]) -> dict[str, str]:
    row = {"scope": scope, "classes": classes}
    for _, prefix in COUNTERS:
        covered = totals[f"{prefix}_covered"]
        missed = totals[f"{prefix}_missed"]
        row[f"{prefix}_covered"] = str(covered)
        row[f"{prefix}_missed"] = str(missed)
        row[f"{prefix}_pct"] = pct(covered, missed)
    return row


def main() -> None:
    with JACOCO_CSV.open(encoding="utf-8-sig", newline="") as fh:
        rows = list(csv.DictReader(fh))

    by_class = {row["CLASS"]: row for row in rows}
    missing = [name for name in SERVICE_12 if name not in by_class]
    if missing:
        raise SystemExit(f"Missing classes in JaCoCo CSV: {missing}")

    output: list[dict[str, str]] = []
    for name in SERVICE_12:
        totals = empty()
        add(totals, by_class[name])
        output.append(to_row(f"class:{name}", "1", totals))

    service_12_totals = empty()
    for name in SERVICE_12:
        add(service_12_totals, by_class[name])
    output.append(to_row("12_service_impl", "12", service_12_totals))

    impl_rows = [row for row in rows if row["PACKAGE"] == SERVICE_IMPL_PACKAGE]
    impl_totals = empty()
    for row in impl_rows:
        add(impl_totals, row)
    output.append(to_row("package:com.speed.delivery.service.impl", str(len(impl_rows)), impl_totals))

    system_totals = empty()
    for row in rows:
        add(system_totals, row)
    output.append(to_row("whole_production_system", str(len(rows)), system_totals))

    with OUT.open("w", newline="", encoding="utf-8-sig") as fh:
        writer = csv.DictWriter(fh, fieldnames=list(output[0].keys()))
        writer.writeheader()
        writer.writerows(output)

    for row in output:
        print(
            f"{row['scope']}: line={row['line_pct']}% branch={row['branch_pct']}% "
            f"method={row['method_pct']}% instruction={row['instruction_pct']}%"
        )
    print(f"wrote: {OUT}")


if __name__ == "__main__":
    main()
