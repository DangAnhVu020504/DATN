#!/usr/bin/env python3
"""Giai doan 6 - Ve bieu do cho thuc nghiem 50 Mock vs 50 No-Mock.

Xuat ra experiment-results/figures/:
  exp50_thoi_gian.png       - cot so sanh Maven / Surefire / khoi dong Spring
  exp50_tung_luot.png       - duong thoi gian 5 luot chay xen ke
  exp50_coverage.png        - cot do bao phu 12 service
  exp50_microbench.png      - cot per-call us (processPayment A vs B)
"""
from __future__ import annotations

import json
from pathlib import Path

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
import numpy as np

plt.rcParams["font.family"] = "DejaVu Sans"

ROOT = Path(r"C:\Users\ANHVU\LEARNING\DATN\DATN-Project")
FIG = ROOT / "experiment-results" / "figures"
FIG.mkdir(parents=True, exist_ok=True)
summary = json.loads((ROOT / "experiment-results" / "exp50" / "summary.json").read_text(encoding="utf-8"))

MOCK_COLOR = "#4C72B0"
NOMOCK_COLOR = "#DD8452"


def fig_time():
    g_mock = summary["group"]["mock"]
    g_nomock = summary["group"]["nomock"]
    labels = ["Maven\ntoàn bộ", "Surefire\n(chạy test)", "Khoi động\nSpring"]
    mock_vals = [g_mock["maven_total_sec"]["mean"], g_mock["surefire_sec"]["mean"], 0.0]
    nomock_vals = [g_nomock["maven_total_sec"]["mean"], g_nomock["surefire_sec"]["mean"],
                   g_nomock["spring_started_sec"]["mean"] or 0.0]
    x = np.arange(len(labels))
    w = 0.36
    fig, ax = plt.subplots(figsize=(9, 5.2), dpi=200)
    b1 = ax.bar(x - w/2, mock_vals, w, label="50 test dùng Mock", color=MOCK_COLOR)
    b2 = ax.bar(x + w/2, nomock_vals, w, label="50 test không dùng Mock", color=NOMOCK_COLOR)
    for bars in (b1, b2):
        for rect in bars:
            h = rect.get_height()
            ax.annotate(f"{h:.2f}s", (rect.get_x() + rect.get_width()/2, h), ha="center",
                        va="bottom", fontsize=9, xytext=(0, 2), textcoords="offset points")
    ax.set_xticks(x)
    ax.set_xticklabels(labels)
    ax.set_ylabel("Thời gian (giây)")
    ax.set_title("Thời gian thực thi: 50 test Mock vs 50 test No-Mock")
    ax.legend()
    ax.grid(axis="y", linestyle="--", alpha=0.4)
    fig.tight_layout()
    fig.savefig(FIG / "exp50_thoi_gian.png")
    plt.close(fig)


def fig_runs():
    rows = summary["per_run"]
    mock = sorted([r for r in rows if r["group"] == "mock"], key=lambda r: r["run"])
    nomock = sorted([r for r in rows if r["group"] == "nomock"], key=lambda r: r["run"])
    order = ["M→N", "N→M", "M→N", "N→M", "M→N"]
    fig, ax = plt.subplots(figsize=(9, 5.2), dpi=200)
    x = [r["run"] for r in mock]
    ax.plot(x, [r["surefire_sec"] for r in mock], "o-", color=MOCK_COLOR, label="50 test dùng Mock")
    ax.plot(x, [r["surefire_sec"] for r in nomock], "s-", color=NOMOCK_COLOR, label="50 test không dùng Mock")
    for i, (m, n) in enumerate(zip(mock, nomock)):
        ax.annotate(order[i], (x[i], max(m["surefire_sec"], n["surefire_sec"])),
                    ha="center", va="bottom", fontsize=8, color="#666666",
                    xytext=(0, 6), textcoords="offset points")
    ax.set_xticks(x)
    ax.set_xticklabels([f"Lượt {i}" for i in x])
    ax.set_xlabel("Lượt chạy (thứ tự xen kẽ ghi phía trên)")
    ax.set_ylabel("Thời gian Surefire (giây)")
    ax.set_title("Thời gian chạy test qua 5 lượt (xen kẽ Mock ↔ No-Mock)")
    ax.legend()
    ax.grid(linestyle="--", alpha=0.4)
    fig.tight_layout()
    fig.savefig(FIG / "exp50_tung_luot.png")
    plt.close(fig)


def fig_coverage():
    cov = summary["coverage"]
    labels = ["Line", "Branch", "Method", "Instruction"]
    keys = ["line_pct", "branch_pct", "method_pct", "instruction_pct"]
    mock_vals = [cov["mock"]["service12"][k] for k in keys]
    nomock_vals = [cov["nomock"]["service12"][k] for k in keys]
    x = np.arange(len(labels))
    w = 0.36
    fig, ax = plt.subplots(figsize=(9, 5.2), dpi=200)
    b1 = ax.bar(x - w/2, mock_vals, w, label="Nhóm Mock", color=MOCK_COLOR)
    b2 = ax.bar(x + w/2, nomock_vals, w, label="Nhóm No-Mock", color=NOMOCK_COLOR)
    for bars in (b1, b2):
        for rect in bars:
            h = rect.get_height()
            ax.annotate(f"{h:.1f}%", (rect.get_x() + rect.get_width()/2, h), ha="center",
                        va="bottom", fontsize=9, xytext=(0, 2), textcoords="offset points")
    ax.set_xticks(x)
    ax.set_xticklabels(labels)
    ax.set_ylabel("Độ bao phủ (%)")
    ax.set_ylim(0, 100)
    ax.set_title("Độ bao phủ 12 lớp Service impl theo nhóm")
    ax.legend()
    ax.grid(axis="y", linestyle="--", alpha=0.4)
    fig.tight_layout()
    fig.savefig(FIG / "exp50_coverage.png")
    plt.close(fig)


def fig_microbench():
    mb = summary["microbench"]
    labels = ["Plan A\n(Mockito)", "Plan B\n(Repository + H2)"]
    vals = [mb["plan_a"]["per_call_us"]["mean"], mb["plan_b"]["per_call_us"]["mean"]]
    errs = [mb["plan_a"]["per_call_us"]["stdev"], mb["plan_b"]["per_call_us"]["stdev"]]
    fig, ax = plt.subplots(figsize=(8, 5.2), dpi=200)
    bars = ax.bar(labels, vals, yerr=errs, capsize=6, color=[MOCK_COLOR, NOMOCK_COLOR])
    for rect, v in zip(bars, vals):
        ax.annotate(f"{v:.1f} µs", (rect.get_x() + rect.get_width()/2, v + rect.get_height()*0.03),
                    ha="center", va="bottom", fontsize=10)
    ax.set_ylabel("Thời gian mỗi lời gọi (µs)")
    ax.set_title("Micro-benchmark processPayment() — Plan A vs Plan B\n"
                 f"(tỉ lệ {mb['ratio_b_over_a']:.2f}×, cải thiện {mb['improvement_a_vs_b_pct']:.1f}%)")
    ax.grid(axis="y", linestyle="--", alpha=0.4)
    fig.tight_layout()
    fig.savefig(FIG / "exp50_microbench.png")
    plt.close(fig)


fig_time()
fig_runs()
fig_coverage()
fig_microbench()
print("WROTE", FIG)
