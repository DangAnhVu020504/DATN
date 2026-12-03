# -*- coding: utf-8 -*-
"""Build a standalone .docx that presents:
  1) a single consolidated experiment summary table (Surefire + JaCoCo, exact source version)
  2) the list of the 50 representative test cases

Data comes from experiment-results/final/summary.json and, for the 50 cases,
from the already-reviewed V1.4 document (Bảng 3.3) so the two never diverge.
"""
import json
import os

from docx import Document
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
SUMMARY = os.path.join(ROOT, "experiment-results", "final", "summary.json")
SRC_DOCX = os.path.join(ROOT, "KHOA_LUAN_TOT_NGHIEP_V1.4_CAP_NHAT_CHUONG_3.docx")
OUT = os.path.join(ROOT, "BANG_TONG_HOP_THUC_NGHIEM_VA_50_TESTCASE.docx")

summary = json.load(open(SUMMARY, encoding="utf-8"))
tot = summary["totals"]
cov = summary["coverage"]


def v(x):
    """Format a number with a Vietnamese decimal comma."""
    return f"{x:.2f}".replace(".", ",")


runs = summary["suite_runs"]
surefire = [r["surefire_sec"] for r in runs]
maven = [r["maven_sec"] for r in runs]

summary_rows = [
    ("Nhóm / Nội dung", "Kết quả", "Nguồn dữ liệu"),
    ("A. KẾT QUẢ THỰC THI (báo cáo Surefire)", "", ""),
    (
        "Tổng số test (lượt thực thi)",
        f"{tot['tests']} lượt trên {tot['classes']} lớp kiểm thử; "
        f"{tot['tests']} đạt, 0 thất bại, 0 lỗi, 0 bỏ qua",
        "Surefire run-06..run-10",
    ),
    ("Số test có Mock (Mockito)", f"{tot['mock']} lượt", "test-inventory.csv"),
    ("Số test không có Mock", f"{tot['nomock']} lượt", "test-inventory.csv"),
    (
        "Thời gian chạy (Surefire)",
        f"Trung bình {v(summary['suite_surefire_mean_sec'])} s "
        f"(min {v(min(surefire))} s – max {v(max(surefire))} s)",
        "Surefire run-06..run-10",
    ),
    (
        "Thời gian chạy (Maven clean verify)",
        f"Trung bình {v(sum(maven) / len(maven))} s (min {v(min(maven))} s – max {v(max(maven))} s)",
        "run-06..run-10.log",
    ),
    (
        "Số lần chạy",
        f"1 lượt warm-up + {summary['suite_run_count']} lượt chính thức (run-06 đến run-10)",
        "suite-runs-raw.csv",
    ),
    ("B. ĐỘ BAO PHỦ (JaCoCo run-10)", "", ""),
    (
        "12 lớp Service (trong phạm vi thực nghiệm)",
        f"Line {v(cov['service12']['line_pct'])} %; Branch {v(cov['service12']['branch_pct'])} %; "
        f"Method {v(cov['service12']['method_pct'])} %; Instruction {v(cov['service12']['instruction_pct'])} %",
        "JaCoCo run-10",
    ),
    (
        "Gói com.speed.delivery.service.impl",
        f"Line {v(cov['service_package']['line_pct'])} %; Branch {v(cov['service_package']['branch_pct'])} %; "
        f"Method {v(cov['service_package']['method_pct'])} %; Instruction {v(cov['service_package']['instruction_pct'])} %",
        "JaCoCo run-10",
    ),
    (
        "Toàn hệ thống",
        f"Line {v(cov['system']['line_pct'])} %; Branch {v(cov['system']['branch_pct'])} %; "
        f"Method {v(cov['system']['method_pct'])} %; Instruction {v(cov['system']['instruction_pct'])} %",
        "JaCoCo run-10",
    ),
    ("C. PHIÊN BẢN MÃ NGUỒN", "", ""),
    ("Commit", summary["source_commit"], "git rev-parse HEAD"),
    ("Nhánh", summary["branch"], "git status"),
    ("Ghi chú", "Mã production không thay đổi trong suốt quá trình đo", "—"),
]

# --- read the 50 test cases from the reviewed V1.4 document (Bảng 3.3) --------
src = Document(SRC_DOCX)
cases_table = None
for t in src.tables:
    header = [c.text.strip() for c in t.rows[0].cells]
    if header[:2] == ["STT", "Mã"] and len(t.rows) == 51:
        cases_table = t
        break
if cases_table is None:
    raise SystemExit("Khong tim thay bang 50 test case trong V1.4")
cases = []
for row in cases_table.rows:
    cases.append([c.text.strip() for c in row.cells])

# --- helpers ---------------------------------------------------------------
def set_cell(cell, text, bold=False, size=11.0, align=None):
    cell.text = ""
    p = cell.paragraphs[0]
    p.paragraph_format.space_before = Pt(0)
    p.paragraph_format.space_after = Pt(0)
    p.paragraph_format.line_spacing = 1.0
    if align is not None:
        p.alignment = align
    run = p.add_run(text)
    run.font.name = "Times New Roman"
    run._element.get_or_add_rPr().rFonts.set(qn("w:eastAsia"), "Times New Roman")
    run.font.size = Pt(size)
    run.bold = bold


def shade_cell(cell, fill):
    tc_pr = cell._tc.get_or_add_tcPr()
    shd = OxmlElement("w:shd")
    shd.set(qn("w:fill"), fill)
    tc_pr.append(shd)


def ensure_table_borders(table):
    tbl_pr = table._tbl.tblPr
    borders = tbl_pr.find(qn("w:tblBorders"))
    if borders is None:
        borders = OxmlElement("w:tblBorders")
        tbl_pr.append(borders)
    for edge in ("top", "left", "bottom", "right", "insideH", "insideV"):
        el = borders.find(qn("w:" + edge))
        if el is None:
            el = OxmlElement("w:" + edge)
            borders.append(el)
        el.set(qn("w:val"), "single")
        el.set(qn("w:sz"), "4")
        el.set(qn("w:space"), "0")
        el.set(qn("w:color"), "808080")


def add_heading(doc, text, size, space_before=6, space_after=4):
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER if size >= 14 else WD_ALIGN_PARAGRAPH.LEFT
    p.paragraph_format.space_before = Pt(space_before)
    p.paragraph_format.space_after = Pt(space_after)
    run = p.add_run(text)
    run.font.name = "Times New Roman"
    run._element.get_or_add_rPr().rFonts.set(qn("w:eastAsia"), "Times New Roman")
    run.font.size = Pt(size)
    run.bold = True
    return p


# --- build the document ----------------------------------------------------
doc = Document()
style = doc.styles["Normal"]
style.font.name = "Times New Roman"
style.font.size = Pt(12)
style.element.rPr.rFonts.set(qn("w:eastAsia"), "Times New Roman")

add_heading(
    doc,
    "BẢNG TỔNG HỢP THỰC NGHIỆM VÀ DANH MỤC 50 KỊCH BẢN KIỂM THỬ",
    15,
    space_before=0,
    space_after=2,
)
p = doc.add_paragraph()
p.alignment = WD_ALIGN_PARAGRAPH.CENTER
r = p.add_run(
    "Dữ liệu tổng hợp từ báo cáo Surefire và JaCoCo trên đúng phiên bản mã nguồn "
    f"Git {summary['source_commit'][:7]} (nhánh {summary['branch']})."
)
r.font.name = "Times New Roman"
r.font.size = Pt(11)
r.italic = True

add_heading(doc, "1. Bảng tổng hợp thực nghiệm (một bảng duy nhất)", 13)

t1 = doc.add_table(rows=len(summary_rows), cols=3)
ensure_table_borders(t1)
t1.alignment = WD_TABLE_ALIGNMENT.CENTER
widths1 = [Cm(5.2), Cm(8.3), Cm(3.0)]
for i, values in enumerate(summary_rows):
    is_header = i == 0
    is_group = values[0].startswith(("A.", "B.", "C."))
    for j, value in enumerate(values):
        cell = t1.rows[i].cells[j]
        cell.width = widths1[j]
        set_cell(cell, value, bold=(is_header or is_group), size=10.5)
        if is_header:
            shade_cell(cell, "D9E2F3")
        elif is_group:
            shade_cell(cell, "E2EFDA")

add_heading(doc, "2. Danh mục 50 kịch bản kiểm thử tiêu biểu", 13)

t2 = doc.add_table(rows=len(cases), cols=6)
ensure_table_borders(t2)
t2.alignment = WD_TABLE_ALIGNMENT.CENTER
widths2 = [Cm(1.0), Cm(1.6), Cm(3.4), Cm(5.6), Cm(1.3), Cm(3.6)]
for i, values in enumerate(cases):
    for j, value in enumerate(values):
        cell = t2.rows[i].cells[j]
        cell.width = widths2[j]
        set_cell(cell, value, bold=(i == 0), size=9.5)
        if i == 0:
            shade_cell(cell, "D9E2F3")

doc.save(OUT)
print("saved", OUT)
print("summary rows:", len(summary_rows), "case rows:", len(cases))
