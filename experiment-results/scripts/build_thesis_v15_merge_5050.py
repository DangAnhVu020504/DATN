# -*- coding: utf-8 -*-
import os
from docx import Document
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt

ROOT = r"C:\Users\ANHVU\LEARNING\DATN\DATN-Project"
SRC = os.path.join(ROOT, "4551190066-Dang_Anh_Vu-Khoa-luan-tot-nghiep (9).docx")
OUT = os.path.join(ROOT, "4551190066-Dang_Anh_Vu-Khoa-luan-tot-nghiep-V1.5_HOP_NHAT_50_50.docx")
FIG = os.path.join(ROOT, "experiment-results", "figures")

doc = Document(SRC)


def set_text(p, text):
    if p.runs:
        first = p.runs[0]
        for r in p.runs[1:]:
            r._element.getparent().remove(r._element)
        first.text = text
        first.font.name = "Times New Roman"
        first._element.get_or_add_rPr().rFonts.set(qn("w:eastAsia"), "Times New Roman")
    else:
        run = p.add_run(text)
        run.font.name = "Times New Roman"
        run._element.get_or_add_rPr().rFonts.set(qn("w:eastAsia"), "Times New Roman")


def style_run(run, size=11.0, bold=False):
    run.font.name = "Times New Roman"
    run._element.get_or_add_rPr().rFonts.set(qn("w:eastAsia"), "Times New Roman")
    run.font.size = Pt(size)
    run.bold = bold


def set_cell(cell, text, bold=False, size=10.0, align=None):
    cell.text = ""
    p = cell.paragraphs[0]
    p.paragraph_format.space_before = Pt(0)
    p.paragraph_format.space_after = Pt(0)
    p.paragraph_format.line_spacing = 1.0
    if align is not None:
        p.alignment = align
    style_run(p.add_run(text), size=size, bold=bold)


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


def new_paragraph_after(ref, text, style=None, size=11.0, bold=False, align=None):
    p = doc.add_paragraph()
    if style:
        try:
            p.style = doc.styles[style]
        except KeyError:
            pass
    style_run(p.add_run(text), size=size, bold=bold)
    if align is not None:
        p.alignment = align
    ref.addnext(p._p)
    return p._p


def new_figure_after(ref, image_path, caption, width_cm=15.0):
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.add_run().add_picture(image_path, width=Cm(width_cm))
    ref.addnext(p._p)
    cap = doc.add_paragraph()
    try:
        cap.style = doc.styles["Caption"]
    except KeyError:
        pass
    cap.alignment = WD_ALIGN_PARAGRAPH.CENTER
    style_run(cap.add_run(caption), size=10.0)
    p._p.addnext(cap._p)
    return cap._p


def new_table_after(ref, header, rows, widths_cm):
    t = doc.add_table(rows=len(rows) + 1, cols=len(header))
    try:
        t.style = doc.styles["Table Grid"]
    except KeyError:
        pass
    ensure_table_borders(t)
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    for j, h in enumerate(header):
        set_cell(t.rows[0].cells[j], h, bold=True, size=10.0)
        shade_cell(t.rows[0].cells[j], "D9E2F3")
    for i, row_vals in enumerate(rows, start=1):
        for j, v in enumerate(row_vals):
            set_cell(t.rows[i].cells[j], v, size=10.0)
    for i in range(len(rows) + 1):
        for j, w in enumerate(widths_cm):
            t.rows[i].cells[j].width = Cm(w)
        no_split(t.rows[i])
    ref.addnext(t._tbl)
    return t._tbl


J = WD_ALIGN_PARAGRAPH.JUSTIFY
paras = list(doc.paragraphs)
p445 = paras[445]._p
p452 = paras[452]._p
p465 = paras[465]._p
tbl6 = doc.tables[10]._tbl

set_text(
    paras[445],
    "Thứ hai là tốc độ: trong thực nghiệm đối chứng 50–50, bộ 50 test dùng Mock chạy Surefire trung "
    "bình 8,32 giây, nhanh hơn 2,52 lần so với 50 test không dùng Mock (20,96 giây); tính cả quá "
    "trình Maven, nhóm Mock nhanh hơn 1,41 lần (32,53 giây so với 45,72 giây). Phần lớn lợi thế đến "
    "từ việc nhóm không dùng Mock phải khởi động Spring context và H2 (khoảng 15,3 giây mỗi lượt), "
    "chứ không phải từ thân test: xét riêng từng test, trung vị là 16 ms so với 25 ms.",
)

set_text(
    paras[452],
    "Thực nghiệm trên Speed Delivery cho thấy Mocking phù hợp để cô lập logic của 12 lớp service và "
    "kiểm soát các phụ thuộc ở biên. Kết quả bao phủ dòng đạt 97,8% trong phạm vi này; các lớp tính "
    "toán thuần được kiểm thử trực tiếp, còn Repository được kiểm tra bằng lát cắt với H2. Thực "
    "nghiệm đối chứng 50–50 bổ sung một góc nhìn khác: nhóm Mock nhanh hơn 1,41 lần về tổng thời "
    "gian Maven nhưng nhóm không dùng Mock lại bao phủ nhiều dòng mã hơn (60,81% so với 55,79%) "
    "trên cùng số kịch bản. Như vậy, Mocking phát huy hiệu quả khi được áp dụng có chọn lọc và kết "
    "hợp với hình thức kiểm thử phù hợp cho từng tầng.",
)

header = ["Tiêu chí", "Phương án A – Có Mock", "Phương án B – Không Mock", "Nhận xét"]
rows = [
    ("Số lượng kiểm thử", "50 ca dùng Mockito (53 lượt)", "50 ca dùng Repository thật + H2 (53 lượt)",
     "Đối chứng 1–1 theo catalog AU/OR/VO/PR/DR/WA/CU/PM/DI/AD/NO/RE"),
    ("Thời gian Maven trung bình", "32,53 giây/lượt", "45,72 giây/lượt", "No-Mock chậm hơn 1,41 lần"),
    ("Thời gian Surefire trung bình", "8,32 giây/lượt", "20,96 giây/lượt", "No-Mock chậm hơn 2,52 lần"),
    ("Thời gian mỗi kiểm thử", "166,30 ms", "419,22 ms", "Tính theo Surefire trên 50 test case"),
    ("Khởi động Spring Context", "Không khởi tạo", "15,32 giây/lượt", "Chi phí hạ tầng của phương án B"),
    ("Độ ổn định Surefire (min–max)", "7,055 – 10,631 giây", "20,197 – 21,439 giây",
     "Surefire No-Mock dao động ít hơn (0,525 giây so với 1,412 giây)"),
    ("Kết quả thực thi", "53/53 lượt đạt, 0 lỗi", "53/53 lượt đạt, 0 lỗi", "Cả 10 lượt đều ổn định"),
    ("Độ bao phủ dòng (12 lớp Service)", "55,79 %", "60,81 %", "No-Mock bao phủ nhiều dòng hơn trên cùng 50 kịch bản"),
    ("Độ bao phủ nhánh (12 lớp Service)", "37,13 %", "38,61 %", "Chênh lệch nhỏ giữa hai nhóm"),
    ("Chi phí một lời gọi processPayment", "94,35 µs", "1.739,11 µs", "Có Mock nhanh hơn 18,43 lần (micro-benchmark)"),
    ("Tính cô lập lỗi", "Cao (chỉ phụ thuộc Mock đã stub)", "Thấp hơn (phụ thuộc Spring và H2)",
     "Có Mock dễ khoanh vùng lỗi hơn"),
]
widths = [4.6, 3.6, 4.2, 5.0]

result_text = (
    "Bảng 3.7 cho thấy với cùng 50 kịch bản, nhóm dùng Mock nhanh hơn rõ rệt về tổng thời gian, "
    "nhưng phần lớn lợi thế đến từ việc không phải khởi động Spring context và H2. Ngược lại, nhóm "
    "không dùng Mock bao phủ nhiều dòng mã hơn (60,81 % so với 55,79 % trên 12 lớp Service) vì "
    "luồng nghiệp vụ đi qua các collaborator thật. Hai phương án bổ trợ cho nhau: Mock phù hợp cho "
    "vòng phản hồi nhanh và cô lập lỗi, còn No-Mock phù hợp để xác minh luồng tích hợp thực tế."
)

ref = tbl6
ref = new_paragraph_after(
    ref,
    "Bảng 3.7. So sánh bộ 50 kiểm thử có sử dụng Mock và 50 kiểm thử không sử dụng Mock",
    style="Quote",
)
ref = new_table_after(ref, header, rows, widths)
ref = new_paragraph_after(ref, result_text, align=J)
ref = new_figure_after(
    ref,
    os.path.join(FIG, "exp50_thoi_gian.png"),
    "Hình 3.17. Thời gian thực thi của 50 test Mock và 50 test không Mock (Maven, Surefire, khởi động Spring)",
)
ref = new_figure_after(
    ref,
    os.path.join(FIG, "exp50_coverage.png"),
    "Hình 3.18. Độ bao phủ 12 lớp Service impl theo nhóm Mock, No-Mock và bộ gộp",
)

ch4_bullet = (
    "Thực nghiệm đối chứng 50–50 (50 test dùng Mockito so với 50 test dùng Repository thật trên H2) "
    "cho thấy nhóm Mock chạy nhanh hơn 1,41 lần về tổng thời gian Maven (32,53 giây so với 45,72 "
    "giây) và 2,52 lần về thời gian Surefire (8,32 giây so với 20,96 giây), trong đó phần lớn chênh "
    "lệch đến từ việc nhóm không dùng Mock phải khởi động Spring và H2 (khoảng 15,3 giây mỗi lượt). "
    "Về độ bao phủ, nhóm không dùng Mock vượt nhóm Mock trên cùng 50 kịch bản (60,81 % so với "
    "55,79 % dòng của 12 lớp Service), phản ánh giá trị bổ trợ của kiểm thử tích hợp bên cạnh unit "
    "test."
)
new_paragraph_after(p465, ch4_bullet, style="List Paragraph", align=J)

doc.save(OUT)
print("saved", OUT)

chk = Document(OUT)
print("paras", len(chk.paragraphs), "tables", len(chk.tables))
bad = []
for i, p in enumerate(chk.paragraphs):
    t = p.text
    if "153 lần" in t or "2.237,4" in t or "14,6 mili" in t:
        bad.append((i, t[:80]))
print("stale remaining:", len(bad), bad)
print("has bang3.7:", any("Bảng 3.7" in p.text for p in chk.paragraphs))
print("has hinh3.17:", any("Hình 3.17" in p.text for p in chk.paragraphs))
print("has hinh3.18:", any("Hình 3.18" in p.text for p in chk.paragraphs))
