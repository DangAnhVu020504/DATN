# -*- coding: utf-8 -*-
"""Build the synced Chapter 3 report (.docx) for the 50-Mock vs 50-No-Mock experiment.

Reads the numbers produced by collect_chapter3_metrics.py (experiment-results/exp50/summary.json)
and the four figures in experiment-results/figures/. Writes a standalone .docx at the repo root -
it never overwrites the original thesis file.
"""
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
FIG = ROOT / "experiment-results" / "figures"
OUT = ROOT / "CHUONG_3_DONG_BO_50_MOCK_50_NOMOCK.docx"

g_mock = SUMMARY["group"]["mock"]
g_nomock = SUMMARY["group"]["nomock"]
cov = SUMMARY["coverage"]
mb = SUMMARY["microbench"]


def vn(x):
    if x is None:
        return "N/A"
    if isinstance(x, int) or (isinstance(x, float) and x.is_integer()):
        s = f"{int(x):,}"
    else:
        s = f"{x:,.3f}".rstrip("0").rstrip(".")
    return s.replace(",", "\x00").replace(".", ",").replace("\x00", ".")


def set_cell(cell, text, bold=False, size=10.5, align=None, shade=None):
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


def add_heading(doc, text, size, before=10, after=4):
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(before)
    p.paragraph_format.space_after = Pt(after)
    run = p.add_run(text)
    run.font.name = "Times New Roman"
    run._element.get_or_add_rPr().rFonts.set(qn("w:eastAsia"), "Times New Roman")
    run.font.size = Pt(size)
    run.bold = True
    return p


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
    return p


def add_table(doc, header, rows, widths=None, size=10):
    t = doc.add_table(rows=len(rows) + 1, cols=len(header))
    ensure_table_borders(t)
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
    return t


def add_figure(doc, path, caption, width_cm=15):
    if not path.exists():
        return
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.add_run().add_picture(str(path), width=Cm(width_cm))
    cap = doc.add_paragraph()
    cap.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = cap.add_run(caption)
    run.font.name = "Times New Roman"
    run._element.get_or_add_rPr().rFonts.set(qn("w:eastAsia"), "Times New Roman")
    run.font.size = Pt(10)
    run.italic = True


def main():
    doc = Document()
    style = doc.styles["Normal"]
    style.font.name = "Times New Roman"
    style.font.size = Pt(12)
    style.element.rPr.rFonts.set(qn("w:eastAsia"), "Times New Roman")

    add_para(doc, "CHƯƠNG 3 (ĐỒNG BỘ)", 16, align=WD_ALIGN_PARAGRAPH.CENTER)
    add_para(doc, "THỰC NGHIỆM ĐỐI CHỨNG 50 TEST DÙNG MOCK vs 50 TEST KHÔNG DÙNG MOCK",
             13, align=WD_ALIGN_PARAGRAPH.CENTER)
    add_para(doc,
             "Nguồn: experiment-results/exp50/ (sinh bởi collect_chapter3_metrics.py) và "
             "experiment-results/raw/. Phiên bản mã nguồn Git 08bc115, nhánh version2.",
             10, italic=True, align=WD_ALIGN_PARAGRAPH.CENTER)

    add_heading(doc, "1. Thiết kế thực nghiệm", 13)
    add_para(doc,
             "Thực nghiệm đối chứng 1–1 theo đúng 50 mã kịch bản: 50 test dùng Mockito (Phương án A) "
             "và 50 test không dùng Mock (Phương án B, Repository thật + H2). Mỗi cặp cùng nghiệp vụ, "
             "cùng đầu vào và cùng kỳ vọng; 49 mã là test thường và mã PR-03 dùng @ParameterizedTest "
             "với 4 bộ dữ liệu ở cả hai nhóm, nên mỗi lượt chạy có 53 lượt thực thi trên 50 test case.")
    add_table(doc,
              ["Module", "Tiền tố mã", "Số cặp", "Lớp Service"],
              [
                  ["Auth", "AU-01..06", 6, "AuthServiceImpl"],
                  ["Order", "OR-01..06", 6, "OrderServiceImpl"],
                  ["Voucher", "VO-01..05", 5, "VoucherServiceImpl"],
                  ["Pricing", "PR-01..04", 4, "PricingServiceImpl"],
                  ["Driver", "DR-01..05", 5, "DriverServiceImpl"],
                  ["Wallet", "WA-01..04", 4, "WalletServiceImpl"],
                  ["Customer", "CU-01..04", 4, "CustomerServiceImpl"],
                  ["Payment", "PM-01..04", 4, "PaymentServiceImpl"],
                  ["Distance", "DI-01..03", 3, "DistanceServiceImpl"],
                  ["Admin", "AD-01..03", 3, "AdminServiceImpl"],
                  ["Notification", "NO-01..03", 3, "NotificationServiceImpl"],
                  ["Review", "RE-01..03", 3, "ReviewServiceImpl"],
                  ["Tổng", "", 50, "12 lớp Service"],
              ],
              widths=[Cm(2.6), Cm(2.6), Cm(1.6), Cm(6.2)])

    add_heading(doc, "2. Kết quả thực thi (5 lượt × 2 nhóm)", 13)
    add_para(doc,
             "Cả 10 lượt chạy đều cho 53/53 lượt thực thi đạt (50 test case), 0 thất bại, 0 lỗi, 0 bỏ qua; "
             "lượt gộp combined chạy 106 lượt thực thi (100 test case). Quy trình: 5 lượt mỗi "
             "nhóm, đổi thứ tự xen kẽ M→N, N→M, M→N, N→M, M→N; mỗi lượt dùng `clean test`.")
    add_table(doc,
              ["Chỉ số", "50 test dùng Mock", "50 test không dùng Mock"],
              [
                  ["Số test (thiết kế / lượt thực thi)", "50 / 53", "50 / 53"],
                  ["Maven Total time (tb)", f"{vn(g_mock['maven_total_sec']['mean'])} s", f"{vn(g_nomock['maven_total_sec']['mean'])} s"],
                  ["Surefire (tb)", f"{vn(g_mock['surefire_sec']['mean'])} s", f"{vn(g_nomock['surefire_sec']['mean'])} s"],
                  ["Wall-clock (tb)", f"{vn(g_mock['wall_sec']['mean'])} s", f"{vn(g_nomock['wall_sec']['mean'])} s"],
                  ["Khởi động Spring (tb)", "N/A", f"{vn(g_nomock['spring_started_sec']['mean'])} s"],
                  ["ms mỗi test (Surefire)", f"{vn(g_mock['per_test_ms_mean_of_runs'])} ms", f"{vn(g_nomock['per_test_ms_mean_of_runs'])} ms"],
                  ["Surefire min – max", f"{vn(g_mock['surefire_sec']['min'])} – {vn(g_mock['surefire_sec']['max'])} s",
                   f"{vn(g_nomock['surefire_sec']['min'])} – {vn(g_nomock['surefire_sec']['max'])} s"],
                  ["Độ lệch chuẩn Surefire", f"{vn(g_mock['surefire_sec']['stdev'])} s", f"{vn(g_nomock['surefire_sec']['stdev'])} s"],
              ],
              widths=[Cm(4.6), Cm(4.6), Cm(5.2)])
    add_para(doc,
             f"Tỷ số No-Mock / Mock: Maven {vn(SUMMARY['ratio']['maven_nomock_over_mock'])} lần "
             f"(No-Mock chậm hơn {vn(SUMMARY['ratio']['maven_nomock_more_pct'])} %), "
             f"Surefire {vn(SUMMARY['ratio']['surefire_nomock_over_mock'])} lần.", 11)

    add_figure(doc, FIG / "exp50_thoi_gian.png",
               "Hình 3.A. Thời gian thực thi: tổng Maven, Surefire và khởi động Spring")
    add_figure(doc, FIG / "exp50_tung_luot.png",
               "Hình 3.B. Thời gian Surefire qua 5 lượt chạy xen kẽ Mock ↔ No-Mock")

    add_heading(doc, "3. Thời gian từng lượt", 13)
    order_map = {1: "M→N", 2: "N→M", 3: "M→N", 4: "N→M", 5: "M→N"}
    mock_runs = sorted([r for r in SUMMARY["per_run"] if r["group"] == "mock"], key=lambda r: r["run"])
    nomock_runs = sorted([r for r in SUMMARY["per_run"] if r["group"] == "nomock"], key=lambda r: r["run"])
    run_rows = []
    for m, n in zip(mock_runs, nomock_runs):
        run_rows.append([m["run"], order_map[m["run"]], vn(m["maven_total_sec"]), vn(m["surefire_sec"]),
                         vn(n["maven_total_sec"]), vn(n["surefire_sec"])])
    add_table(doc,
              ["Lượt", "Thứ tự", "Mock Maven (s)", "Mock Surefire (s)", "No-Mock Maven (s)", "No-Mock Surefire (s)"],
              run_rows,
              widths=[Cm(1.3), Cm(1.7), Cm(2.7), Cm(2.7), Cm(2.9), Cm(3.1)])
    add_para(doc,
             "Lưu ý: Mock dao động 30,6–34,7 s (Maven) và 7,1–10,6 s (Surefire), lượt 3 cao hơn do "
             "biến động JIT/CPU; No-Mock ổn định hơn ở phần Surefire (20,2–21,4 s) vì phần lớn thời gian "
             "là khởi động context cố định. Bảng tổng hợp dùng trung bình 5 lượt.",
             10.5, italic=True)

    add_heading(doc, "4. Độ bao phủ mã (JaCoCo)", 13)
    add_table(doc,
              ["Phạm vi", "Nhóm", "Line", "Branch", "Method", "Instruction"],
              [
                  ["12 lớp Service", "Mock", f"{vn(cov['mock']['service12']['line_pct'])} %", f"{vn(cov['mock']['service12']['branch_pct'])} %",
                   f"{vn(cov['mock']['service12']['method_pct'])} %", f"{vn(cov['mock']['service12']['instruction_pct'])} %"],
                  ["12 lớp Service", "No-Mock", f"{vn(cov['nomock']['service12']['line_pct'])} %", f"{vn(cov['nomock']['service12']['branch_pct'])} %",
                   f"{vn(cov['nomock']['service12']['method_pct'])} %", f"{vn(cov['nomock']['service12']['instruction_pct'])} %"],
                  ["12 lớp Service", "Gộp", f"{vn(cov['combined']['service12']['line_pct'])} %", f"{vn(cov['combined']['service12']['branch_pct'])} %",
                   f"{vn(cov['combined']['service12']['method_pct'])} %", f"{vn(cov['combined']['service12']['instruction_pct'])} %"],
                  ["Gói service.impl", "Mock", f"{vn(cov['mock']['service_package']['line_pct'])} %", f"{vn(cov['mock']['service_package']['branch_pct'])} %",
                   f"{vn(cov['mock']['service_package']['method_pct'])} %", f"{vn(cov['mock']['service_package']['instruction_pct'])} %"],
                  ["Gói service.impl", "No-Mock", f"{vn(cov['nomock']['service_package']['line_pct'])} %", f"{vn(cov['nomock']['service_package']['branch_pct'])} %",
                   f"{vn(cov['nomock']['service_package']['method_pct'])} %", f"{vn(cov['nomock']['service_package']['instruction_pct'])} %"],
              ],
              widths=[Cm(3.6), Cm(2.0), Cm(2.2), Cm(2.2), Cm(2.2), Cm(2.6)])
    add_para(doc,
             "Với cùng 50 kịch bản, nhóm No-Mock bao phủ nhiều dòng mã hơn nhóm Mock trên 12 lớp "
             "Service, do luồng chạy thật đi qua các collaborator thật (Pricing, Voucher, Wallet…) "
             "nên kích hoạt thêm nhiều nhánh.", 11)

    add_figure(doc, FIG / "exp50_coverage.png",
               "Hình 3.C. Độ bao phủ 12 lớp Service impl theo nhóm")

    add_heading(doc, "5. Micro-benchmark nghiệp vụ processPayment()", 13)
    add_para(doc,
             "Đo riêng một nghiệp vụ trên cùng đầu vào: warm-up 200 lời gọi + đo 500 lời gọi "
             "(System.nanoTime), 10 cặp lượt chính thức.")
    add_table(doc,
              ["Chỉ số", "Plan A – Mockito", "Plan B – Repository + H2"],
              [
                  ["per-call (tb)", f"{vn(mb['plan_a']['per_call_us']['mean'])} µs", f"{vn(mb['plan_b']['per_call_us']['mean'])} µs"],
                  ["per-call (trung vị)", f"{vn(mb['plan_a']['per_call_us']['median'])} µs", f"{vn(mb['plan_b']['per_call_us']['median'])} µs"],
                  ["per-call min – max", f"{vn(mb['plan_a']['per_call_us']['min'])} – {vn(mb['plan_a']['per_call_us']['max'])} µs",
                   f"{vn(mb['plan_b']['per_call_us']['min'])} – {vn(mb['plan_b']['per_call_us']['max'])} µs"],
                  ["wall time (tb)", f"{vn(mb['plan_a']['wall_sec']['mean'])} s", f"{vn(mb['plan_b']['wall_sec']['mean'])} s"],
                  ["Khởi tạo Spring (tb)", "N/A", f"{vn(mb['plan_b']['context_startup_ms']['mean'])} ms"],
              ],
              widths=[Cm(4.6), Cm(4.6), Cm(5.2)])
    add_para(doc,
             f"Tỷ số B/A = {vn(mb['ratio_b_over_a'])} lần; cải thiện A so với B = {vn(mb['improvement_a_vs_b_pct'])} % "
             f"(= 1.739,105 / 94,347 và 1 − 94,347/1.739,105).", 11)

    add_figure(doc, FIG / "exp50_microbench.png",
               "Hình 3.D. Thời gian mỗi lời gọi processPayment() – Plan A vs Plan B")

    add_heading(doc, "6. Bảng tổng hợp kết luận", 13)
    add_table(doc,
              ["Tiêu chí", "Mock (A)", "No-Mock (B)", "Kết luận"],
              [
                  ["Tốc độ tổng (Maven)", f"{vn(g_mock['maven_total_sec']['mean'])} s", f"{vn(g_nomock['maven_total_sec']['mean'])} s",
                   f"Mock nhanh hơn {vn(SUMMARY['ratio']['maven_nomock_over_mock'])}×"],
                  ["Tốc độ test (Surefire)", f"{vn(g_mock['surefire_sec']['mean'])} s", f"{vn(g_nomock['surefire_sec']['mean'])} s",
                   f"Mock nhanh hơn {vn(SUMMARY['ratio']['surefire_nomock_over_mock'])}×"],
                  ["Khởi động hạ tầng", "0 s", f"{vn(g_nomock['spring_started_sec']['mean'])} s", "No-Mock trả giá context + H2"],
                  ["Từng test method (trung vị)", f"{round(g_mock['per_test_surefire']['median'] * 1000)} ms",
                   f"{round(g_nomock['per_test_surefire']['median'] * 1000)} ms", "Chênh lệch thân test nhỏ"],
                  ["Độ bao phủ dòng (12 lớp)", f"{vn(cov['mock']['service12']['line_pct'])} %", f"{vn(cov['nomock']['service12']['line_pct'])} %", "No-Mock bao phủ rộng hơn"],
                  ["Chi phí lời gọi (processPayment)", f"{vn(mb['plan_a']['per_call_us']['mean'])} µs", f"{vn(mb['plan_b']['per_call_us']['mean'])} µs",
                   f"Mock nhanh hơn {vn(mb['ratio_b_over_a'])}×"],
              ],
              widths=[Cm(4.4), Cm(2.9), Cm(3.0), Cm(4.1)], size=9.5)
    add_para(doc,
             "Kết luận: Mock phù hợp khi cần vòng phản hồi nhanh và cô lập trong phát triển; No-Mock "
             "phù hợp khi cần độ bao phủ luồng tích hợp thực tế. Hai phương án bổ trợ nhau, không thay "
             "thế nhau.")

    doc.save(OUT)
    print("saved", OUT)


if __name__ == "__main__":
    main()
