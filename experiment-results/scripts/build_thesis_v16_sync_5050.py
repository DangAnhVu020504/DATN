# -*- coding: utf-8 -*-
"""Doi so lieu thuc nghiem 50/50 trong ban khoa luan chinh (15).docx.

- Doc so lieu chuan tu experiment-results/exp50/summary.json.
- Cap nhat doan van toc do (P446), doan ket luan bao phu (P456), Bang 3.7.
- Chen bullet ket luan 50/50 vao Chuong 4 sau muc "Ket qua dat duoc".
- Xuat ban moi V1.6, khong ghi de ban goc.
"""
from __future__ import annotations

import io
import json
import sys
from pathlib import Path

from docx import Document
from docx.oxml.ns import qn

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")

ROOT = Path(r"C:\Users\ANHVU\LEARNING\DATN\DATN-Project")
SRC = ROOT / "4551190066-Dang_Anh_Vu-Khoa-luan-tot-nghiep (15).docx"
OUT = ROOT / "4551190066-Dang_Anh_Vu-Khoa-luan-tot-nghiep-V1.6_DONG_BO_50_50.docx"
S = json.loads((ROOT / "experiment-results/exp50/summary.json").read_text(encoding="utf-8"))

mock = S["group"]["mock"]
nomock = S["group"]["nomock"]
cov = S["coverage"]
ratio = S["ratio"]


def vn(x, nd=3):
    return f"{x:,.{nd}f}".rstrip("0").rstrip(".").replace(",", "\x00").replace(".", ",").replace("\x00", ".")


def vn_fixed(x, nd=2):
    return f"{x:,.{nd}f}".replace(",", "\x00").replace(".", ",").replace("\x00", ".")


def set_para_text(par, text):
    if par.runs:
        first = par.runs[0]
        for r in par.runs[1:]:
            r._element.getparent().remove(r._element)
        first.text = text
        first.font.name = "Times New Roman"
        first._element.get_or_add_rPr().rFonts.set(qn("w:eastAsia"), "Times New Roman")
    else:
        run = par.add_run(text)
        run.font.name = "Times New Roman"
        run._element.get_or_add_rPr().rFonts.set(qn("w:eastAsia"), "Times New Roman")


def set_cell(cell, text):
    cell.text = ""
    p = cell.paragraphs[0]
    run = p.add_run(text)
    run.font.name = "Times New Roman"
    run._element.get_or_add_rPr().rFonts.set(qn("w:eastAsia"), "Times New Roman")
    run.font.size = __import__("docx").shared.Pt(10)


def find_para(doc, needle):
    hits = [p for p in doc.paragraphs if needle in p.text]
    if len(hits) != 1:
        raise SystemExit(f"expected exactly one paragraph with {needle!r}, found {len(hits)}")
    return hits[0]


def sync_table(doc):
    target = None
    for t in doc.tables:
        if t.rows[0].cells[0].text.strip() == "Tiêu chí" and "Phương án A" in t.rows[0].cells[1].text:
            if any(r.cells[0].text.strip() == "Số lượng kiểm thử" for r in t.rows):
                target = t
    if target is None:
        raise SystemExit("Table 3.7 not found")
    values = {
        "Số lượng kiểm thử": (
            f"50 test ({S['test_cases']['executions_per_group']} lượt thực thi)",
            f"50 test ({S['test_cases']['executions_per_group']} lượt thực thi)",
            f"100 test ({S['test_cases']['executions_per_group'] * 2} lượt thực thi)",
        ),
        "Kết quả thực thi": (
            f"{S['test_cases']['executions_per_group']}/{S['test_cases']['executions_per_group']} đạt",
            f"{S['test_cases']['executions_per_group']}/{S['test_cases']['executions_per_group']} đạt",
            f"{S['test_cases']['executions_per_group'] * 2}/{S['test_cases']['executions_per_group'] * 2} đạt (0 lỗi, 0 bỏ qua)",
        ),
        "Thời gian Surefire trung bình": (
            f"{vn(mock['surefire_sec']['mean'])} s",
            f"{vn(nomock['surefire_sec']['mean'])} s",
            f"Không Mock chậm hơn {vn(ratio['surefire_nomock_over_mock'], 2)} lần",
        ),
        "Thời gian trung bình mỗi test": (
            f"{vn_fixed(mock['per_test_ms_mean_of_runs'])} ms",
            f"{vn_fixed(nomock['per_test_ms_mean_of_runs'])} ms",
            "Tính theo Surefire trên 50 test case",
        ),
        "Khởi động Spring Context": ("Không khởi tạo", f"{vn(nomock['spring_started_sec']['mean'])} s",
                                     "Chỉ Phương án B dùng Spring + H2"),
        "Thời gian Maven trung bình": (
            f"{vn(mock['maven_total_sec']['mean'])} s",
            f"{vn(nomock['maven_total_sec']['mean'])} s",
            f"Không Mock chậm hơn {vn(ratio['maven_nomock_over_mock'], 2)} lần",
        ),
        "Thời gian đo ngoài (Wall-clock)": (
            f"{vn(mock['wall_sec']['mean'])} s", f"{vn(nomock['wall_sec']['mean'])} s", "Đo bằng đồng hồ ngoài"),
        "Line (%)": (vn_fixed(cov["mock"]["service12"]["line_pct"]),
                     vn_fixed(cov["nomock"]["service12"]["line_pct"]),
                     "Gộp: " + vn_fixed(cov["combined"]["service12"]["line_pct"])),
        "Branch (%)": (vn_fixed(cov["mock"]["service12"]["branch_pct"]),
                       vn_fixed(cov["nomock"]["service12"]["branch_pct"]),
                       "Gộp: " + vn_fixed(cov["combined"]["service12"]["branch_pct"])),
        "Method (%)": (vn_fixed(cov["mock"]["service12"]["method_pct"]),
                       vn_fixed(cov["nomock"]["service12"]["method_pct"]),
                       "Gộp: " + vn_fixed(cov["combined"]["service12"]["method_pct"])),
        "Instruction (%)": (vn_fixed(cov["mock"]["service12"]["instruction_pct"]),
                            vn_fixed(cov["nomock"]["service12"]["instruction_pct"]),
                            "Gộp: " + vn_fixed(cov["combined"]["service12"]["instruction_pct"])),
    }
    done = set()
    for row in target.rows:
        label = row.cells[0].text.strip()
        if label in values:
            vals = values[label]
            for j in range(3):
                set_cell(row.cells[j + 1], vals[j])
            done.add(label)
    missing = set(values) - done
    if missing:
        raise SystemExit(f"rows not updated: {sorted(missing)}")


doc = Document(SRC)

p_speed = find_para(doc, "Thứ hai là tốc độ")
set_para_text(
    p_speed,
    "Thứ hai là tốc độ: theo Bảng 3.7, trung bình mỗi test của Phương án A (Mock) mất "
    f"{vn_fixed(mock['per_test_ms_mean_of_runs'])} ms, so với {vn_fixed(nomock['per_test_ms_mean_of_runs'])} ms "
    f"của Phương án B (Spring + H2), tức nhanh hơn {vn(ratio['surefire_nomock_over_mock'], 2)} lần.",
)

p_cov = find_para(doc, "Thực nghiệm trên Speed Delivery cho thấy Mocking phù hợp")
set_para_text(
    p_cov,
    "Thực nghiệm trên Speed Delivery cho thấy Mocking phù hợp để cô lập logic của 12 lớp service và "
    "kiểm soát các phụ thuộc ở biên. Kết quả bao phủ dòng đạt 97,8% trong phạm vi này; các lớp tính "
    "toán thuần được kiểm thử trực tiếp, còn Repository được kiểm tra bằng lát cắt với H2. Thực "
    f"nghiệm đối chứng 50–50 bổ sung một góc nhìn khác: nhóm Mock nhanh hơn {vn(ratio['maven_nomock_over_mock'], 2)} "
    "lần về tổng thời gian Maven nhưng nhóm không dùng Mock lại bao phủ nhiều dòng mã hơn "
    f"({vn(cov['nomock']['service12']['line_pct'], 2)}% so với {vn(cov['mock']['service12']['line_pct'], 2)}%) "
    "trên cùng số kịch bản. Như vậy, Mocking phát huy hiệu quả khi được áp dụng có chọn lọc và kết "
    "hợp với hình thức kiểm thử phù hợp cho từng tầng.",
)

sync_table(doc)

p_ch4 = find_para(doc, "Thực nghiệm cho thấy Mocking hỗ trợ cô lập logic service")
bullet = doc.add_paragraph()
bullet.style = doc.styles["List Paragraph"]
bullet.alignment = 3  # justify
run = bullet.add_run(
    "Thực nghiệm đối chứng 50–50 (50 test dùng Mockito so với 50 test dùng Repository thật trên H2) "
    f"cho thấy nhóm Mock chạy nhanh hơn {vn(ratio['maven_nomock_over_mock'], 2)} lần về tổng thời gian Maven "
    f"({vn_fixed(mock['maven_total_sec']['mean'])} giây so với {vn_fixed(nomock['maven_total_sec']['mean'])} giây) và "
    f"{vn(ratio['surefire_nomock_over_mock'], 2)} lần về thời gian Surefire "
    f"({vn_fixed(mock['surefire_sec']['mean'])} giây so với {vn_fixed(nomock['surefire_sec']['mean'])} giây), trong đó "
    "phần lớn chênh lệch đến từ việc nhóm không dùng Mock phải khởi động Spring và H2 "
    f"(khoảng {vn_fixed(nomock['spring_started_sec']['mean'])} giây mỗi lượt). Về độ bao phủ, nhóm không dùng "
    "Mock vượt nhóm Mock trên cùng 50 kịch bản "
    f"({vn(cov['nomock']['service12']['line_pct'], 2)} % so với {vn(cov['mock']['service12']['line_pct'], 2)} % "
    "dòng của 12 lớp Service), phản ánh giá trị bổ trợ của kiểm thử tích hợp bên cạnh unit test."
)
run.font.name = "Times New Roman"
run._element.get_or_add_rPr().rFonts.set(qn("w:eastAsia"), "Times New Roman")
run.font.size = __import__("docx").shared.Pt(11)
p_ch4._p.addnext(bullet._p)

doc.save(OUT)

chk = Document(OUT)
stale = ("129,08", "417,55", "3,24", "65,83", "72,04", "1,47", "50/50", "6,454", "20,878",
         "30,047", "44,167", "14,906")
bad = [(i, p.text[:90]) for i, p in enumerate(chk.paragraphs) if any(s in p.text for s in stale)]
bad_cells = []
for t in chk.tables:
    for r in t.rows:
        for c in r.cells:
            if any(s in c.text for s in stale):
                bad_cells.append((c.text[:60],))
print("saved", OUT)
print("paras", len(chk.paragraphs), "tables", len(chk.tables))
print("stale paragraphs:", len(bad), bad)
print("stale cells:", len(bad_cells), bad_cells)


