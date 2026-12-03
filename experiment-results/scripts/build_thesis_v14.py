# -*- coding: utf-8 -*-
"""Build KHOA_LUAN_TOT_NGHIEP_V1.4 from V1.3.

V1.4 = V1.3 with the chapter-3 numbers synchronised to the latest run:
  * full suite  -> mean of run-06..run-10 (524 executions, Surefire mean 39.667 s)
  * A/B         -> ab2 (processPayment): A 94.35 us, B 1739.11 us, 18.43x, 94.57 %
  * coverage    -> run-10 JaCoCo
  * Bảng 3.6    -> rebuilt as the single consolidated table
Paragraph indices are those of the V1.3 document (501 paragraphs, 14 tables).
"""
import copy
import os
import sys

from docx import Document
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt
from docx.text.paragraph import Paragraph

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
SRC = os.path.join(ROOT, "KHOA_LUAN_TOT_NGHIEP_V1.3_CAP_NHAT_CHUONG_3.docx")
OUT = os.path.join(ROOT, "KHOA_LUAN_TOT_NGHIEP_V1.4_CAP_NHAT_CHUONG_3.docx")

doc = Document(SRC)
paras = list(doc.paragraphs)
tables = list(doc.tables)


def set_text(p, text):
    if p.runs:
        first = p.runs[0]
        for r in p.runs[1:]:
            r._element.getparent().remove(r._element)
        first.text = text
    else:
        run = p.add_run(text)
        run.font.name = "Times New Roman"
        run._element.get_or_add_rPr().rFonts.set(qn("w:eastAsia"), "Times New Roman")


def set_cell(cell, text, bold=False, size=10.0, align=None):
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
    tr_pr = row._tr.get_or_add_trPr()
    tr_pr.append(OxmlElement("w:cantSplit"))


def resize_rows(table, n):
    while len(table.rows) > n:
        table._tbl.remove(table.rows[-1]._tr)
    while len(table.rows) < n:
        table.add_row()


# ---------------------------------------------------------------------------
# 1. Stale paragraphs in chapter 3
# ---------------------------------------------------------------------------
set_text(
    paras[409],
    "Trong năm lượt chạy chính thức run-06 đến run-10, toàn bộ 524 lượt thực thi của bộ kiểm thử "
    "mặc định đều đạt: 0 thất bại, 0 lỗi, 0 bỏ qua. Năm kịch bản KB01–KB05 dưới đây là các trường "
    "hợp tiêu biểu được trích từ bộ kiểm thử Service; kết quả chi tiết của từng lớp được tổng hợp "
    "từ báo cáo Surefire XML.",
)

set_text(
    paras[442],
    "Thứ hai là tốc độ: trong thực nghiệm A/B cùng nghiệp vụ processPayment, phương án Mockito đạt "
    "94,35 µs mỗi lời gọi, nhanh hơn 18,43 lần so với phương án dùng Repository thật trên H2 "
    "(1.739,11 µs). Trong bộ Service, 148 test dùng Mockito chạy trung bình 13,98 ms/test; 32 test "
    "không dùng Mock chạy 6,49 ms/test. Chênh lệch này cho thấy thời gian phụ thuộc vào phạm vi và "
    "hạ tầng được khởi tạo, không chỉ vào việc có hay không sử dụng Mock.",
)

set_text(
    paras[447],
    "Bảng 3.6 tổng hợp kết quả thực nghiệm từ báo cáo Surefire và JaCoCo của cùng phiên bản mã "
    "nguồn (Git 08bc115, nhánh version2). Bảng gồm bốn nhóm: kết quả thực thi, thực nghiệm đối "
    "chứng A/B, độ bao phủ và phạm vi đo. Các số liệu thời gian của bộ kiểm thử được lấy từ trung "
    "bình năm lượt run-06 đến run-10; số liệu A/B là trung bình của 10 lượt chạy chính thức mỗi "
    "phương án.",
)

set_text(
    paras[448],
    "Nguồn số liệu: Surefire XML và JaCoCo CSV của run-06 đến run-10; thời gian A/B từ "
    "ab2-runs-raw.csv; thời gian Maven được đo riêng với Surefire.",
)

set_text(
    paras[449],
    "Kết quả cho thấy Mocking giảm đáng kể thời gian thực thi và không cần hạ tầng, nhưng không "
    "kiểm chứng được SQL, transaction và ánh xạ JPA. Phương án B bao gồm Spring context và H2 nên "
    "chênh lệch 18,43 lần phản ánh cả chi phí hạ tầng, không chỉ chi phí của Mock.",
)

set_text(
    paras[452],
    "Thực nghiệm trên Speed Delivery cho thấy Mocking phù hợp để cô lập logic của 12 lớp Service và "
    "kiểm soát các phụ thuộc ở biên. Bộ kiểm thử mặc định có 524 lượt thực thi, trong đó 268 lượt "
    "có sử dụng Mockito và 256 lượt không sử dụng Mockito; 180 lượt thuộc 12 lớp Service, gồm 148 "
    "lượt dùng Mockito và 32 lượt kiểm thử trực tiếp. Độ bao phủ dòng của 12 lớp đạt 97,85%, toàn "
    "hệ thống đạt 93,44%. Kết quả A/B cho thấy Mockito nhanh hơn 18,43 lần trong cùng nghiệp vụ, "
    "nhưng không thay thế kiểm thử tích hợp. Vì vậy, Mocking phát huy hiệu quả khi được áp dụng có "
    "chọn lọc và kết hợp với hình thức kiểm thử phù hợp cho từng tầng.",
)

# ---------------------------------------------------------------------------
# 2. Bảng 3.6 - single consolidated table (tables[11])
# ---------------------------------------------------------------------------
summary_rows = [
    ("Nhóm / Nội dung", "Kết quả", "Nguồn dữ liệu"),
    ("A. KẾT QUẢ THỰC THI", "", ""),
    ("Toàn bộ bộ test mặc định (53 lớp)", "524 lượt; 524 đạt; 0 thất bại; 0 lỗi; 0 bỏ qua; TB 39,667 s", "Surefire run-06..run-10"),
    ("12 lớp Service impl", "180 lượt (148 Mockito + 32 không Mock); TB 2,276 s", "test-inventory + Surefire"),
    ("Ngoài 12 lớp Service", "344 lượt (120 Mockito + 224 không Mock); TB 37,391 s", "test-inventory + Surefire"),
    ("Phân loại Mock / không Mock", "268 lượt Mockito / 256 lượt không Mockito", "test-inventory.csv"),
    ("B. THỰC NGHIỆM ĐỐI CHỨNG A/B (processPayment)", "", ""),
    ("A – Mockito, không context/DB", "10 × 500 lời gọi; 94,35 µs/lời gọi; 7,744 s/lượt Maven", "ab2-runs-raw.csv"),
    ("B – Repository thật + H2", "10 × 500 lời gọi; 1.739,11 µs/lời gọi; 10.030,6 ms khởi tạo; 21,185 s/lượt", "ab2-runs-raw.csv"),
    ("So sánh A/B", "Cải thiện 94,57 %; B chậm hơn 18,43 lần", "bang_doi_chung_ab.csv"),
    ("Coverage trong A/B (chỉ happy path)", "Line 57,14 % (16/28); Branch 50,0 % (4/8) cho cả A và B", "cov-A/B-clean-jacoco.csv"),
    ("C. ĐỘ BAO PHỦ (JaCoCo)", "", ""),
    ("12 lớp Service", "Line 97,85 %; Branch 72,28 %; Method 86,54 %; Instruction 93,83 %", "JaCoCo run-10"),
    ("Gói service.impl", "Line 91,59 %; Branch 70,87 %; Method 80,22 %; Instruction 88,80 %", "JaCoCo run-10"),
    ("Toàn hệ thống", "Line 93,44 %; Branch 73,21 %; Method 88,12 %; Instruction 91,28 %", "JaCoCo run-10"),
    ("D. PHẠM VI VÀ ĐƠN VỊ ĐO", "", ""),
    ("Số lần chạy bộ test", "1 warm-up + 5 chính thức (run-06..run-10)", "suite-runs-raw.csv"),
    ("Số lần chạy A/B", "1 warm-up + 10 chính thức mỗi phương án", "ab2-runs-raw.csv"),
    ("Đơn vị thời gian", "Bộ test: ms/lượt; A/B: µs/lời gọi (500 lời gọi/lượt)", "Ghi chú"),
    ("Phiên bản mã nguồn", "Git 08bc115 (version2); mã production không đổi", "git rev-parse HEAD"),
]

table = tables[11]
ensure_table_borders(table)
table.alignment = WD_TABLE_ALIGNMENT.CENTER
resize_rows(table, len(summary_rows))

widths = [Cm(5.0), Cm(7.8), Cm(3.2)]
for i, row_values in enumerate(summary_rows):
    row = table.rows[i]
    is_header = i == 0
    is_group = row_values[0].startswith(("A.", "B.", "C.", "D."))
    for j, value in enumerate(row_values):
        cell = row.cells[j]
        cell.width = widths[j]
        set_cell(cell, value, bold=(is_header or is_group), size=10.0)
        if is_header:
            shade_cell(cell, "D9E2F3")
        elif is_group:
            shade_cell(cell, "E2EFDA")
    no_split(row)

tr_pr = table.rows[0]._tr.get_or_add_trPr()
tbl_header = OxmlElement("w:tblHeader")
tbl_header.set(qn("w:val"), "true")
tr_pr.append(tbl_header)

# ---------------------------------------------------------------------------
# 3. Chapter 4 - keep "5 lượt full suite / 10 lượt A/B" wording, ensure 524 sync
# ---------------------------------------------------------------------------
set_text(
    paras[471],
    "Số liệu thời gian được ghi nhận trên một máy, với 5 lượt chạy full suite (run-06 đến run-10) "
    "và 10 lượt A/B mỗi phương án; chưa đánh giá trên nhiều cấu hình phần cứng. Việc dùng H2 thay "
    "MySQL và chỉ thử nghiệm một nghiệp vụ A/B là hạn chế về tính đại diện. Chất lượng assertion và "
    "khả năng phát hiện lỗi thực sự cũng chưa được đánh giá bằng mutation testing.",
)

set_text(
    paras[367],
    "JaCoCo được cấu hình trong tệp pom.xml với ngưỡng độ bao phủ tối thiểu 90% cho các nhóm lớp "
    "thuộc phạm vi kiểm thử; các giao diện Repository được loại trừ do không chứa mã thực thi. Toàn "
    "bộ kiểm thử được thực hiện bằng lệnh mvn -B clean verify. Lần chạy chính thức gồm một lượt "
    "warm-up và năm lượt đo; kết quả trong Chương 3 lấy từ trung bình các lượt run-06 đến run-10.",
)

set_text(
    paras[478],
    "Nhìn chung, đề tài đã hoàn thành mục tiêu nghiên cứu và ứng dụng Mocking trong kiểm thử đơn vị "
    "cho Speed Delivery. Kết quả cho thấy kỹ thuật này phát huy hiệu quả khi được áp dụng đúng ranh "
    "giới phụ thuộc và kết hợp với các hình thức kiểm thử phù hợp; trong cùng nghiệp vụ, phương án "
    "Mockito nhanh hơn 18,43 lần so với Repository thật trên H2. Việc hoàn thiện độ bao phủ nhánh, "
    "kiểm thử hạ tầng và kiểm thử tích hợp sẽ góp phần nâng cao độ tin cậy của hệ thống.",
)


# ---------------------------------------------------------------------------
# 4. Repair the figure list: V1.3 appended a duplicate caption run next to the
#    TOC hyperlink, leaving each entry with stale + new text merged. Remove the
#    appended run and rewrite the hyperlink caption to the final wording.
# ---------------------------------------------------------------------------
def fix_toc_caption(p, caption):
    p_el = p._p
    for child in list(p_el):
        if child.tag == qn("w:r"):
            p_el.remove(child)
    hyperlink = p_el.find(qn("w:hyperlink"))
    if hyperlink is None:
        return
    caption_runs = []
    for run in hyperlink.findall(qn("w:r")):
        rpr = run.find(qn("w:rPr"))
        if rpr is not None and rpr.find(qn("w:webHidden")) is not None:
            continue
        if run.find(qn("w:t")) is not None:
            caption_runs.append(run)
    if not caption_runs:
        return
    first_t = caption_runs[0].find(qn("w:t"))
    first_t.text = caption
    first_t.set("{http://www.w3.org/XML/1998/namespace}space", "preserve")
    for run in caption_runs[1:]:
        hyperlink.remove(run)


figure_list = {
    103: "Hình 3.1. Giao diện tổng quan của khách hàng",
    104: "Hình 3.2. Kiến trúc tổng quát của hệ thống Speed Delivery",
    105: "Hình 3.3. Khai báo thư viện kiểm thử trong file pom.xml",
    106: "Hình 3.4. Cấu trúc thư mục mã nguồn và mã kiểm thử",
    107: "Hình 3.5. Mã nguồn kiểm thử KB01 – Đăng ký tài khoản thành công",
    108: "Hình 3.6. Mã nguồn kiểm thử KB02 – Từ chối email đã tồn tại",
    109: "Hình 3.7. Mã nguồn kiểm thử KB03 – Tạo đơn và xác minh ArgumentCaptor",
    110: "Hình 3.8. Mã nguồn kiểm thử KB04 – Voucher hết hạn",
    111: "Hình 3.9. Mã nguồn kiểm thử KB05 – Phụ phí theo trọng lượng",
    112: "Hình 3.10. Kết quả thực thi KB01 – register_Success",
    113: "Hình 3.11. Kết quả thực thi KB02 – register_DuplicateEmail",
    114: "Hình 3.12. Kết quả thực thi KB03 – createOrder_VerifyOrderSaved",
    115: "Hình 3.13. Kết quả thực thi KB04 – validate_Expired",
    116: "Hình 3.14. Kết quả thực thi KB05 – weightSurcharge_Parametrized",
    117: "Hình 3.15. Độ bao phủ dòng của 12 lớp service so với ngưỡng 90%",
}
for idx, caption in figure_list.items():
    fix_toc_caption(paras[idx], caption)

doc.save(OUT)
print("saved", OUT)


# ---------------------------------------------------------------------------
# 4. Verify: no stale markers left
# ---------------------------------------------------------------------------
chk = Document(OUT)
bad = []
for i, p in enumerate(chk.paragraphs):
    t = p.text
    if "run-05" in t or "17,37" in t or "87,07" in t or "1.511,90" in t or "94,24 %" in t:
        bad.append((i, t[:90]))
print("stale paragraphs:", len(bad))
for i, t in bad:
    print("  ", i, t)
print("tables:", len(chk.tables), "T11 rows:", len(chk.tables[11].rows))
