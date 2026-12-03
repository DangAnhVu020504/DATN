# -*- coding: utf-8 -*-
"""Build the synced Chapter 4 report (.docx) - conclusions for the 50/50 experiment."""
from __future__ import annotations

import json
from pathlib import Path

from docx import Document
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt

ROOT = Path(r"C:\Users\ANHVU\LEARNING\DATN\DATN-Project")
SUMMARY = json.loads((ROOT / "experiment-results" / "exp50" / "summary.json").read_text(encoding="utf-8"))
OUT = ROOT / "CHUONG_4_DONG_BO_50_MOCK_50_NOMOCK.docx"

g_mock = SUMMARY["group"]["mock"]
g_nomock = SUMMARY["group"]["nomock"]
cov = SUMMARY["coverage"]
mb = SUMMARY["microbench"]
r = SUMMARY["ratio"]


def vn(x):
    if x is None:
        return "N/A"
    if isinstance(x, int) or (isinstance(x, float) and x.is_integer()):
        s = f"{int(x):,}"
    else:
        s = f"{x:,.3f}".rstrip("0").rstrip(".")
    return s.replace(",", "\x00").replace(".", ",").replace("\x00", ".")


def set_cell(cell, text, bold=False, size=10, align=None, shade=None):
    cell.text = ""
    p = cell.paragraphs[0]
    p.paragraph_format.space_before = Pt(0)
    p.paragraph_format.space_after = Pt(0)
    if align is not None:
        p.alignment = align
    run = p.add_run(text)
    run.font.name = "Times New Roman"
    run._element.get_or_add_rPr().rFonts.set(qn("w:eastAsia"), "Times New Roman")
    run.font.size = Pt(size)
    run.bold = bold
    if shade:
        tc_pr = cell._tc.get_or_add_tcPr()
        shd = OxmlElement("w:shd")
        shd.set(qn("w:fill"), shade)
        tc_pr.append(shd)


def ensure_borders(table):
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


def add_heading(doc, text, size, before=10, after=4):
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(before)
    p.paragraph_format.space_after = Pt(after)
    run = p.add_run(text)
    run.font.name = "Times New Roman"
    run._element.get_or_add_rPr().rFonts.set(qn("w:eastAsia"), "Times New Roman")
    run.font.size = Pt(size)
    run.bold = True


def add_para(doc, text, size=12, italic=False, align=None):
    p = doc.add_paragraph()
    if align is not None:
        p.alignment = align
    p.paragraph_format.space_before = Pt(0)
    p.paragraph_format.space_after = Pt(3)
    run = p.add_run(text)
    run.font.name = "Times New Roman"
    run._element.get_or_add_rPr().rFonts.set(qn("w:eastAsia"), "Times New Roman")
    run.font.size = Pt(size)
    run.italic = italic


def add_bullets(doc, items, size=11):
    for it in items:
        p = doc.add_paragraph(style="List Bullet")
        p.paragraph_format.space_before = Pt(0)
        p.paragraph_format.space_after = Pt(2)
        run = p.add_run(it)
        run.font.name = "Times New Roman"
        run._element.get_or_add_rPr().rFonts.set(qn("w:eastAsia"), "Times New Roman")
        run.font.size = Pt(size)


def add_table(doc, header, rows, widths=None, size=10):
    t = doc.add_table(rows=len(rows) + 1, cols=len(header))
    ensure_borders(t)
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    for j, h in enumerate(header):
        set_cell(t.rows[0].cells[j], h, bold=True, size=size, align=WD_ALIGN_PARAGRAPH.CENTER, shade="D9E2F3")
    for i, row in enumerate(rows, start=1):
        for j, val in enumerate(row):
            align = WD_ALIGN_PARAGRAPH.CENTER if j > 0 else WD_ALIGN_PARAGRAPH.LEFT
            set_cell(t.rows[i].cells[j], str(val), size=size, align=align)
    if widths:
        for j, w in enumerate(widths):
            for row in t.rows:
                row.cells[j].width = w


def main():
    doc = Document()
    style = doc.styles["Normal"]
    style.font.name = "Times New Roman"
    style.font.size = Pt(12)
    style.element.rPr.rFonts.set(qn("w:eastAsia"), "Times New Roman")

    add_para(doc, "CHƯƠNG 4 (ĐỒNG BỘ)", 16, align=WD_ALIGN_PARAGRAPH.CENTER)
    add_para(doc, "KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN — THỰC NGHIỆM 50 MOCK vs 50 NO-MOCK",
             13, align=WD_ALIGN_PARAGRAPH.CENTER)
    add_para(doc,
             "Nguồn: experiment-results/exp50/summary.json. Git 08bc115, nhánh version2.",
             10, italic=True, align=WD_ALIGN_PARAGRAPH.CENTER)

    add_heading(doc, "1. Kết quả cốt lõi", 13)
    add_bullets(doc, [
        "Đủ và ổn định: 5 lượt mỗi nhóm (đổi thứ tự M→N, N→M, …), cả 10 lượt đều 53/53 lượt thực thi "
        "đạt (50 test case), 0 thất bại, 0 lỗi, 0 bỏ qua. Hai nhóm đối chứng đúng 1–1 theo 50 mã kịch bản.",
        f"Mock nhanh hơn về tổng thời gian: Maven {vn(g_mock['maven_total_sec']['mean'])} s so với "
        f"{vn(g_nomock['maven_total_sec']['mean'])} s ({vn(r['maven_nomock_over_mock'])} lần); "
        f"Surefire {vn(g_mock['surefire_sec']['mean'])} s so với {vn(g_nomock['surefire_sec']['mean'])} s "
        f"({vn(r['surefire_nomock_over_mock'])} lần).",
        f"Phần lớn chênh lệch đến từ hạ tầng: No-Mock trả ~{vn(g_nomock['spring_started_sec']['mean'])} s/lượt "
        f"để khởi động Spring + H2; xét từng test method, trung vị "
        f"{round(g_mock['per_test_surefire']['median'] * 1000)} ms (Mock) so với "
        f"{round(g_nomock['per_test_surefire']['median'] * 1000)} ms (No-Mock).",
        f"No-Mock bao phủ mã rộng hơn trên cùng số kịch bản: 12 lớp Service đạt "
        f"{vn(cov['nomock']['service12']['line_pct'])} % dòng so với {vn(cov['mock']['service12']['line_pct'])} % "
        "của Mock (do luồng thật đi qua collaborator thật).",
        f"Chi phí lời gọi processPayment: Mock {vn(mb['plan_a']['per_call_us']['mean'])} µs so với "
        f"{vn(mb['plan_b']['per_call_us']['mean'])} µs (nhanh hơn {vn(mb['ratio_b_over_a'])} lần, "
        f"cải thiện {vn(mb['improvement_a_vs_b_pct'])} %).",
    ])

    add_heading(doc, "2. Đánh đổi rút ra", 13)
    add_table(doc,
              ["Tiêu chí", "Mock (A)", "No-Mock (B)", "Hàm ý thiết kế"],
              [
                  ["Vòng phản hồi", f"{vn(g_mock['surefire_sec']['mean'])} s/50 test", f"{vn(g_nomock['surefire_sec']['mean'])} s/50 test", "Mock hợp vòng lặp TDD"],
                  ["Bao phủ dòng", f"{vn(cov['mock']['service12']['line_pct'])} %", f"{vn(cov['nomock']['service12']['line_pct'])} %", "No-Mock bắt nhiều nhánh hơn"],
                  ["Tính cô lập", "Cao", "Thấp hơn", "Mock dễ định vị lỗi"],
                  ["Độ ổn định", "Cao", "Thấp hơn", "Mock lặp lại tốt hơn"],
                  ["Chi phí hạ tầng", "~0", f"~{vn(g_nomock['spring_started_sec']['mean'])} s/lượt", "No-Mock trả giá mỗi JVM"],
              ],
              widths=[Cm(3.4), Cm(3.2), Cm(3.2), Cm(4.4)], size=9.5)
    add_para(doc,
             "Kết luận: hai phương án bổ trợ chứ không thay thế nhau. Chiến lược tốt dùng Mock ở tầng "
             "unit để có vòng phản hồi nhanh và cô lập lỗi, đồng thời giữ một lớp test tích hợp "
             "(Repository + H2) để xác minh luồng thật và độ bao phủ.", 11)

    add_heading(doc, "3. Nguồn số liệu và lệnh tái lập", 13)
    add_bullets(doc, [
        "Sinh số liệu: powershell -File experiment-results/scripts/collect_exp50_runs.ps1 "
        "(5 lượt xen kẽ mỗi nhóm + 1 lượt gộp, mỗi lượt `mvn clean test`).",
        "Tổng hợp: python experiment-results/scripts/collect_chapter3_metrics.py "
        "-> experiment-results/exp50/summary.json và các CSV.",
        "Kiểm chứng: python experiment-results/scripts/verify_exp50.py -> 46/46 PASS.",
    ], size=10.5)

    add_heading(doc, "4. Hạn chế và hướng phát triển", 13)
    add_bullets(doc, [
        "Kết quả phụ thuộc môi trường/máy; No-Mock dùng H2 in-memory nên không đại diện MySQL thật "
        "(không đo locking, isolation, SQL đặc thù).",
        "So sánh 50–50 có kiểm soát trên cùng nghiệp vụ/tầng, không suy rộng cho toàn hệ thống.",
        "Hướng phát triển: Testcontainers + MySQL; chạy lại với thứ tự test ngẫu nhiên nhiều vòng để "
        "đo độ ổn định; mở rộng đối chứng sang tầng controller/repository.",
    ])

    add_heading(doc, "5. Kiểm chứng", 13)
    add_para(doc, "python experiment-results/scripts/verify_exp50.py -> 46/46 PASS.", 11)

    doc.save(OUT)
    print("saved", OUT)


if __name__ == "__main__":
    main()
