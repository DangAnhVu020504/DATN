# -*- coding: utf-8 -*-
import json
import os

from docx import Document
from docx.enum.section import WD_ORIENT
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt

ROOT = r"C:\Users\ANHVU\LEARNING\DATN\DATN-Project"
SUMMARY = os.path.join(ROOT, "experiment-results", "exp50", "summary.json")
OUTDIR = os.path.join(ROOT, "experiment-results", "report")
OUT = os.path.join(OUTDIR, "Bang_tong_hop_thuc_nghiem_Mock_va_khong_Mock.docx")

with open(SUMMARY, encoding="utf-8") as f:
    s = json.load(f)

mock = s["group"]["mock"]
nomock = s["group"]["nomock"]
cov = s["coverage"]
mb = s["microbench"]


def v(x, nd=3):
    return f"{x:.{nd}f}".replace(".", ",")


def set_cell(cell, text, bold=False, size=10.5, align=None):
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


def no_split(row):
    row._tr.get_or_add_trPr().append(OxmlElement("w:cantSplit"))


def add_heading(doc, text, size, space_before=6, space_after=4, italic=False):
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER if size >= 14 else WD_ALIGN_PARAGRAPH.LEFT
    p.paragraph_format.space_before = Pt(space_before)
    p.paragraph_format.space_after = Pt(space_after)
    run = p.add_run(text)
    run.font.name = "Times New Roman"
    run._element.get_or_add_rPr().rFonts.set(qn("w:eastAsia"), "Times New Roman")
    run.font.size = Pt(size)
    run.bold = True
    run.italic = italic
    return p


rows = [
    ("Nhóm / Nội dung", "Phương án A – Có Mock (Mockito)",
     "Phương án B – Không Mock (Repository thật + H2)", "Tổng / Ghi chú"),
    ("A. QUY MÔ VÀ SỐ LẦN CHẠY", "", "", ""),
    ("Tổng số test thực nghiệm", "50 test case", "50 test case", "100 test case"),
    ("Số test có sử dụng Mock", "50", "0", "50"),
    ("Số test không sử dụng Mock", "0", "50", "50"),
    ("Số lượt thực thi mỗi lượt chạy", "53 lượt", "53 lượt", "106 lượt (PR-03 × 4)"),
    ("Số lần chạy", "5 lượt", "5 lượt", "10 lượt"),
    ("Kết quả thực thi", "53/53 đạt", "53/53 đạt", "106/106 đạt, 0 lỗi, 0 bỏ qua"),
    ("B. THỜI GIAN CHẠY (Surefire và Maven)", "", "", ""),
    ("Thời gian Surefire trung bình", v(mock["surefire_sec"]["mean"]) + " s",
     v(nomock["surefire_sec"]["mean"]) + " s",
     "No-Mock chậm hơn " + v(s["ratio"]["surefire_nomock_over_mock"], 2) + " lần"),
    ("Thời gian Maven trung bình", v(mock["maven_total_sec"]["mean"]) + " s",
     v(nomock["maven_total_sec"]["mean"]) + " s",
     "No-Mock chậm hơn " + v(s["ratio"]["maven_nomock_over_mock"], 2) + " lần"),
    ("Wall-clock trung bình", v(mock["wall_sec"]["mean"]) + " s",
     v(nomock["wall_sec"]["mean"]) + " s", "Đo bằng đồng hồ ngoài"),
    ("Khởi động Spring Context", "Không khởi tạo", v(nomock["spring_started_sec"]["mean"]) + " s",
     "Chỉ phương án B dùng Spring + H2"),
    ("Thời gian mỗi test", v(mock["per_test_ms_mean_of_runs"], 2) + " ms",
     v(nomock["per_test_ms_mean_of_runs"], 2) + " ms", "Theo Surefire trên 50 test"),
    ("C. ĐỘ BAO PHỦ (JaCoCo – 12 lớp Service)", "", "", ""),
]
for label, key, unit in [
    ("Line", "line_pct", "%"),
    ("Branch", "branch_pct", "%"),
    ("Method", "method_pct", "%"),
    ("Instruction", "instruction_pct", "%"),
]:
    rows.append((
        label + " (" + unit + ")",
        v(cov["mock"]["service12"][key], 2),
        v(cov["nomock"]["service12"][key], 2),
        "Gộp: " + v(cov["combined"]["service12"][key], 2),
    ))
rows += [
    ("D. PHIÊN BẢN MÃ NGUỒN VÀ NGUỒN DỮ LIỆU", "", "", ""),
    ("Phiên bản mã nguồn", "Git " + s["source_commit"][:7] + " – nhánh " + s["branch"], "",
     "Mã production không thay đổi"),
    ("Nguồn dữ liệu", "Báo cáo Surefire XML và JaCoCo CSV", "",
     "5 lượt × 2 nhóm, đổi thứ tự xen kẽ"),
]

GROUPS = ("A.", "B.", "C.", "D.")
widths = [Cm(5.4), Cm(5.4), Cm(6.0), Cm(5.4)]

doc = Document()
style = doc.styles["Normal"]
style.font.name = "Times New Roman"
style.font.size = Pt(12)
style.element.rPr.rFonts.set(qn("w:eastAsia"), "Times New Roman")

section = doc.sections[0]
section.orientation = WD_ORIENT.LANDSCAPE
section.page_width, section.page_height = section.page_height, section.page_width

add_heading(doc, "BẢNG TỔNG HỢP THỰC NGHIỆM", 15, space_before=0, space_after=2)
add_heading(doc, "50 kiểm thử có sử dụng Mock và 50 kiểm thử không sử dụng Mock", 12,
            space_before=0, space_after=2)
p = doc.add_paragraph()
p.alignment = WD_ALIGN_PARAGRAPH.CENTER
r = p.add_run(
    "Dữ liệu tổng hợp từ báo cáo Surefire và JaCoCo trên đúng phiên bản mã nguồn Git "
    + s["source_commit"][:7] + " (nhánh " + s["branch"] + ")."
)
r.font.name = "Times New Roman"
r.font.size = Pt(11)
r.italic = True
p.paragraph_format.space_after = Pt(6)

table = doc.add_table(rows=len(rows), cols=4)
ensure_table_borders(table)
table.alignment = WD_TABLE_ALIGNMENT.CENTER

for i, values in enumerate(rows):
    is_header = i == 0
    is_group = values[0].startswith(GROUPS)
    row = table.rows[i]
    if is_group:
        merged = row.cells[0].merge(row.cells[3])
        set_cell(merged, values[0], bold=True, size=10.5)
        shade_cell(merged, "E2EFDA")
    else:
        for j, value in enumerate(values):
            cell = row.cells[j]
            set_cell(cell, value, bold=is_header, size=10.5)
            if is_header:
                shade_cell(cell, "D9E2F3")
    for j in range(4):
        row.cells[j].width = widths[j]
    no_split(row)

tr_pr = table.rows[0]._tr.get_or_add_trPr()
tbl_header = OxmlElement("w:tblHeader")
tbl_header.set(qn("w:val"), "true")
tr_pr.append(tbl_header)

os.makedirs(OUTDIR, exist_ok=True)
doc.save(OUT)
print("saved", OUT)
print("rows", len(rows))
