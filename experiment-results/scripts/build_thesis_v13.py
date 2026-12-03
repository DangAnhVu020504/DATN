import copy
import os

from docx import Document
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt
from docx.text.paragraph import Paragraph

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
SRC = os.path.join(ROOT, "Review_8_11_4551190066-Dang_Anh_Vu-Khoa-luan-tot-nghiep_V1.2.docx")
OUT = os.path.join(ROOT, "KHOA_LUAN_TOT_NGHIEP_V1.3_CAP_NHAT_CHUONG_3.docx")
ARCH = os.path.join(ROOT, "experiment-results", "figures", "fig3_2_architecture.png")
CHART = os.path.join(ROOT, "experiment-results", "figures", "fig3_15_coverage.png")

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


def clone_after(p, text):
    new_el = copy.deepcopy(p._p)
    for tag in ("w:commentReference", "w:commentRangeStart", "w:commentRangeEnd"):
        for el in new_el.findall(".//" + qn(tag)):
            el.getparent().remove(el)
    p._p.addnext(new_el)
    np = Paragraph(new_el, p._parent)
    set_text(np, text)
    return np


def replace_with_paragraphs(p, texts):
    set_text(p, texts[0])
    anchor = p
    for text in texts[1:]:
        anchor = clone_after(anchor, text)


def delete_para(p):
    p._p.getparent().remove(p._p)


def clear_para(p):
    for child in list(p._p):
        if child.tag != qn("w:pPr"):
            p._p.remove(child)


def add_picture(p, path, width_cm):
    clear_para(p)
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.add_run().add_picture(path, width=Cm(width_cm))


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
    tr_pr = row._tr.get_or_add_trPr()
    el = OxmlElement("w:cantSplit")
    tr_pr.append(el)


# ---------------------------------------------------------------------------
# 1. Figure list and table list
# ---------------------------------------------------------------------------
set_text(paras[94], "DANH MỤC HÌNH ẢNH")

figure_entries = {
    103: "Hình 3.1. Giao diện tổng quan của khách hàng\t20",
    104: "Hình 3.2. Kiến trúc tổng quát của hệ thống Speed Delivery\t24",
    105: "Hình 3.3. Khai báo thư viện kiểm thử trong file pom.xml\t25",
    106: "Hình 3.4. Cấu trúc thư mục mã nguồn và mã kiểm thử\t34",
    107: "Hình 3.5. Mã nguồn kiểm thử KB01 – Đăng ký tài khoản thành công\t35",
    108: "Hình 3.6. Mã nguồn kiểm thử KB02 – Từ chối email đã tồn tại\t36",
    109: "Hình 3.7. Mã nguồn kiểm thử KB03 – Tạo đơn và xác minh ArgumentCaptor\t37",
    110: "Hình 3.8. Mã nguồn kiểm thử KB04 – Voucher hết hạn\t37",
    111: "Hình 3.9. Mã nguồn kiểm thử KB05 – Phụ phí theo trọng lượng\t38",
    112: "Hình 3.10. Kết quả thực thi KB01 – register_Success\t38",
    113: "Hình 3.11. Kết quả thực thi KB02 – register_DuplicateEmail\t39",
    114: "Hình 3.12. Kết quả thực thi KB03 – createOrder_VerifyOrderSaved\t39",
    115: "Hình 3.13. Kết quả thực thi KB04 – validate_Expired\t39",
    116: "Hình 3.14. Kết quả thực thi KB05 – weightSurcharge_Parametrized\t40",
    117: "Hình 3.15. Độ bao phủ dòng của 12 lớp service so với ngưỡng 90%\t42",
}
for idx, text in figure_entries.items():
    set_text(paras[idx], text)

for idx in (120, 119, 118):
    delete_para(paras[idx])

# Add Bảng 3.6 to the table list, after Bảng 3.5 (paragraph 129).
paras[130].insert_paragraph_before(
    "Bảng 3.6. Tổng hợp kết quả thực nghiệm\t42", style="toc 1"
)

# ---------------------------------------------------------------------------
# 2. Remove extra UI screenshots and Swagger image; renumber captions
# ---------------------------------------------------------------------------
for idx in (345, 344, 343, 342, 372, 371):
    delete_para(paras[idx])

set_text(paras[355], "Hình 3.2. Kiến trúc tổng quát của hệ thống Speed Delivery")
set_text(paras[367], "Hình 3.3. Khai báo thư viện kiểm thử trong file pom.xml")
set_text(paras[382], "Hình 3.4. Cấu trúc thư mục mã nguồn và mã kiểm thử")
set_text(paras[388], "Hình 3.5. Mã nguồn kiểm thử KB01 – Đăng ký tài khoản thành công")
set_text(paras[393], "Hình 3.6. Mã nguồn kiểm thử KB02 – Từ chối email đã tồn tại")
set_text(paras[398], "Hình 3.7. Mã nguồn kiểm thử KB03 – Tạo đơn và xác minh ArgumentCaptor")
set_text(paras[403], "Hình 3.8. Mã nguồn kiểm thử KB04 – Voucher hết hạn")
set_text(paras[408], "Hình 3.9. Mã nguồn kiểm thử KB05 – Phụ phí theo trọng lượng")
set_text(paras[413], "Hình 3.10. Kết quả thực thi KB01 – register_Success")
set_text(paras[417], "Hình 3.11. Kết quả thực thi KB02 – register_DuplicateEmail")
set_text(paras[421], "Hình 3.12. Kết quả thực thi KB03 – createOrder_VerifyOrderSaved")
set_text(paras[425], "Hình 3.13. Kết quả thực thi KB04 – validate_Expired")
set_text(paras[429], "Hình 3.14. Kết quả thực thi KB05 – weightSurcharge_Parametrized")
set_text(paras[439], "Hình 3.15. Độ bao phủ dòng của 12 lớp service so với ngưỡng 90%")

# Replace the architecture and coverage images.
add_picture(paras[354], ARCH, 14.0)
add_picture(paras[438], CHART, 14.6)

# ---------------------------------------------------------------------------
# 3. Section 3.1.1 - system introduction (comment 85)
# ---------------------------------------------------------------------------
replace_with_paragraphs(
    paras[334],
    [
        "Speed Delivery là hệ thống đặt và giao đồ ăn trực tuyến được sử dụng làm đối tượng thực nghiệm trong đề tài. Hệ thống hỗ trợ các hoạt động nghiệp vụ như quản lý tài khoản người dùng, đặt hàng, tính phí giao hàng, thanh toán, quản lý tài xế, theo dõi trạng thái đơn hàng và quản lý các chương trình khuyến mãi. Các chức năng được tổ chức phục vụ ba nhóm người dùng chính gồm khách hàng, tài xế và quản trị viên.",
        "Hệ thống được phát triển trên nền tảng Java và Spring Boot ở phía máy chủ, với các chức năng nghiệp vụ được tổ chức thành những lớp Service. Trong quá trình xử lý, các lớp Service có thể tương tác với Repository để truy xuất dữ liệu hoặc sử dụng các Service khác để thực hiện những chức năng liên quan.",
        "Đặc điểm này tạo điều kiện để nghiên cứu và áp dụng kỹ thuật Mocking trong kiểm thử đơn vị. Cụ thể, các thành phần phụ thuộc của lớp Service có thể được thay thế bằng đối tượng giả lập nhằm kiểm soát dữ liệu trả về, mô phỏng các tình huống xử lý và xác minh những tương tác có ý nghĩa nghiệp vụ mà không cần kết nối trực tiếp đến các thành phần phụ thuộc thực tế.",
        "Hình 3.1 giới thiệu giao diện tổng quan dành cho khách hàng; Hình 3.2 mô tả kiến trúc tổng quát Controller → Service → Repository. Các giao diện quản trị và tài xế không được đưa vào báo cáo để tập trung vào đối tượng thực nghiệm.",
    ],
)

# ---------------------------------------------------------------------------
# 4. Section 3.1.2 and 3.1.3
# ---------------------------------------------------------------------------
set_text(
    paras[347],
    "Phạm vi thực nghiệm của khóa luận tập trung vào 12 lớp Service trong gói com.speed.delivery.service.impl. Đây là các lớp chứa logic nghiệp vụ và có phụ thuộc vào Repository hoặc các Service cộng tác, nên việc cô lập bằng Mockito có ý nghĩa rõ rệt. Bộ kiểm thử còn mở rộng sang Controller, Security, Repository, Entity, DTO, Exception và Config để bảo đảm các tầng liên quan cũng được kiểm chứng; các nhóm này được phân loại và báo cáo riêng, không gộp vào 12 lớp Service.",
)

set_text(
    paras[353],
    "Hệ thống Speed Delivery được tổ chức theo kiến trúc ba lớp: Controller tiếp nhận yêu cầu từ client và kiểm tra dữ liệu đầu vào; Service xử lý nghiệp vụ, điều phối các thành phần cộng tác; Repository truy xuất dữ liệu từ cơ sở dữ liệu. Hình 3.2 mô tả quan hệ Controller → Service → Repository. Trong kiểm thử đơn vị, Service là đối tượng cần kiểm thử (SUT), còn Repository và các Service cộng tác được thay bằng đối tượng giả lập để cô lập logic nghiệp vụ.",
)

# ---------------------------------------------------------------------------
# 5. Section 3.2.2 - remove Swagger reference
# ---------------------------------------------------------------------------
set_text(
    paras[370],
    "JaCoCo được cấu hình trong tệp pom.xml với ngưỡng độ bao phủ tối thiểu 90% cho các nhóm lớp thuộc phạm vi kiểm thử; các giao diện Repository được loại trừ do không chứa mã thực thi. Toàn bộ kiểm thử được thực hiện bằng lệnh mvn -B clean verify. Lần chạy chính thức gồm một lượt warm-up và năm lượt đo; kết quả trong Chương 3 lấy từ lượt run-05, là lượt có đầy đủ báo cáo Surefire và JaCoCo.",
)

# ---------------------------------------------------------------------------
# 6. Section 3.3 - test design method (comment 99)
# ---------------------------------------------------------------------------
replace_with_paragraphs(
    paras[375],
    [
        "Trên cơ sở 12 lớp Service đã được xác định trong mục 3.1.2, đề tài tiến hành phân tích các phương thức nghiệp vụ để thiết kế những kịch bản kiểm thử đơn vị phù hợp. Việc lựa chọn kịch bản được thực hiện dựa trên các quy tắc nghiệp vụ, điều kiện xử lý và đặc điểm dữ liệu đầu vào của từng phương thức, nhằm kiểm chứng những hành vi quan trọng của hệ thống.",
        "Trong quá trình thiết kế, đề tài vận dụng các kỹ thuật kiểm thử như phân vùng tương đương, phân tích giá trị biên, bảng quyết định và kiểm thử chuyển trạng thái. Tùy theo đặc điểm của từng nghiệp vụ, các kỹ thuật này được sử dụng để xác định dữ liệu đầu vào, điều kiện thực thi và kết quả mong đợi.",
        "Các kịch bản được phân thành ba nhóm: HP (Happy Path) đối với luồng xử lý hợp lệ, ED (Edge Case) đối với các giá trị biên hoặc trạng thái đặc biệt và EX (Exception) đối với các trường hợp phát sinh ngoại lệ.",
        "Từ đó, đề tài lựa chọn 50 kịch bản kiểm thử tiêu biểu, được trình bày tại Bảng 3.3. Để minh họa phương pháp thiết kế, một số kịch bản thuộc các nghiệp vụ đăng ký tài khoản, quản lý đơn hàng và sử dụng voucher được phân tích chi tiết nhằm làm rõ mối liên hệ giữa yêu cầu nghiệp vụ, kỹ thuật thiết kế kiểm thử và phương pháp kiểm chứng kết quả.",
        "Cần phân biệt 50 kịch bản tiêu biểu trong Bảng 3.3 với số lượt thực thi thực tế: 12 lớp Service có 180 lượt, toàn dự án có 524 lượt. Bảng 3.3 là danh mục minh họa phương pháp thiết kế, không phải tổng số test của dự án.",
    ],
)

set_text(
    paras[377],
    "Ghi chú: Bảng 3.3 liệt kê 50 kịch bản tiêu biểu; bộ kiểm thử Service thực tế có 180 lượt và toàn dự án có 524 lượt. Bảng không phải là tổng số test.",
)

# Section headings: use "kiểm thử đơn vị" instead of "Unit Test".
set_text(paras[374], "Thiết kế các kịch bản kiểm thử đơn vị")
set_text(paras[378], "Xây dựng và thực thi kịch bản kiểm thử đơn vị")

# ---------------------------------------------------------------------------
# 7. Section 3.4 - KB results
# ---------------------------------------------------------------------------
set_text(
    paras[410],
    "Trong lần chạy chính thức run-05, toàn bộ 524 lượt thực thi của bộ kiểm thử mặc định đều đạt: 0 thất bại, 0 lỗi, 0 bỏ qua. Năm kịch bản KB01–KB05 dưới đây là các trường hợp tiêu biểu được trích từ bộ kiểm thử Service; kết quả chi tiết của từng lớp được tổng hợp từ báo cáo Surefire XML.",
)

# ---------------------------------------------------------------------------
# 8. Section 3.5.1 - coverage
# ---------------------------------------------------------------------------
set_text(
    paras[433],
    "Bảng 3.4 trình bày độ bao phủ dòng và nhánh của 12 lớp Service. Tất cả 12 lớp đều đạt ngưỡng 90% dòng; lớp thấp nhất là ReviewServiceImpl với 93,33%, lớp cao nhất đạt 100%. Bảng 3.5 tổng hợp thêm Method và Instruction cho ba phạm vi. Số liệu chi tiết đến hai chữ số thập phân của từng lớp được lưu trong tệp jacoco-summary.csv.",
)

set_text(
    paras[435],
    "Bảng 3.5 cho thấy 12 lớp Service đạt 97,85% dòng, cao hơn gói service.impl (91,59%) và toàn hệ thống (93,44%). Về Method, 12 lớp đạt 86,54%; gói service.impl đạt 80,22%; toàn hệ thống đạt 88,12%. Instruction tương ứng là 93,83%, 88,80% và 91,28%. Nguyên nhân của khoảng cách là gói service.impl còn chứa các lớp tích hợp bên ngoài như OTPServiceImpl, EmailServiceImpl, SMSServiceImpl, FileStorageServiceImpl, MapServiceImpl và AuditLogServiceImpl, vốn không nằm trong phạm vi thực nghiệm và có độ bao phủ thấp hơn đáng kể. Việc tách số liệu theo phạm vi giúp đánh giá đúng hiệu quả của Mocking thay vì để các lớp ngoài phạm vi làm sai lệch kết luận.",
)

set_text(
    paras[437],
    "Hình 3.15 biểu diễn độ bao phủ dòng của từng lớp Service theo dạng biểu đồ ngang, kèm đường ngưỡng 90% để dễ đối chiếu. Có thể thấy toàn bộ 12 lớp đều nằm trên ngưỡng, trong đó chín lớp đạt 100% và ba lớp còn lại đạt từ 93,33% đến 96,08%. Tuy nhiên, độ bao phủ nhánh chỉ đạt 72,28%; OrderServiceImpl thấp nhất với 46,97%, cho thấy quality gate hiện tại chưa kiểm soát đầy đủ các nhánh lỗi.",
)

# ---------------------------------------------------------------------------
# 9. Section 3.5.2 - speed claim
# ---------------------------------------------------------------------------
set_text(
    paras[443],
    "Thứ hai là tốc độ: trong thực nghiệm A/B cùng nghiệp vụ processPayment, phương án Mockito đạt 87,07 µs mỗi lời gọi, nhanh hơn 17,37 lần so với phương án dùng Repository thật trên H2 (1.511,90 µs). Trong bộ Service, 148 test dùng Mockito chạy trung bình 22,42 ms/test; 32 test không dùng Mock chạy 8,03 ms/test. Chênh lệch này cho thấy thời gian phụ thuộc vào phạm vi và hạ tầng được khởi tạo, không chỉ vào việc có hay không sử dụng Mock.",
)

# ---------------------------------------------------------------------------
# 10. Section 3.5.3 - single summary table
# ---------------------------------------------------------------------------
set_text(paras[447], "Bảng 3.6. Tổng hợp kết quả thực nghiệm")
set_text(
    paras[448],
    "Bảng 3.6 tổng hợp kết quả thực nghiệm từ báo cáo Surefire và JaCoCo của cùng phiên bản mã nguồn (Git 08bc115, nhánh version2). Bảng gồm ba nhóm: kết quả thực thi, thực nghiệm đối chứng A/B và độ bao phủ. Các số liệu thời gian của bộ kiểm thử được lấy từ lượt run-05; số liệu A/B là trung bình của 10 lượt chạy chính thức mỗi phương án.",
)

summary_rows = [
    ("Nhóm / Nội dung", "Kết quả", "Nguồn dữ liệu"),
    ("A. KẾT QUẢ THỰC THI", "", ""),
    ("Toàn bộ dự án", "524 lượt; 524 đạt; 0 thất bại; 0 lỗi; 0 bỏ qua", "Surefire XML, 5 lượt chính thức"),
    ("Service dùng Mockito", "148 lượt (10 lớp); 3,318 s; 22,42 ms/lượt", "Surefire run-05"),
    ("Service không Mock", "32 lượt (Distance, Pricing); 0,257 s; 8,03 ms/lượt", "Surefire run-05"),
    ("Controller/Standalone MVC", "84 lượt; 3,185 s; 37,92 ms/lượt", "Surefire run-05"),
    ("Security/Config", "17 lượt; 3,839 s; 225,82 ms/lượt", "Surefire run-05"),
    ("MVC Slice (Spring)", "16 lượt; 6,454 s; 403,38 ms/lượt", "Surefire run-05"),
    ("JPA Slice", "81 lượt; 3,512 s; 43,36 ms/lượt", "Surefire run-05"),
    ("Direct JUnit/AssertJ", "141 lượt; 0,997 s; 7,07 ms/lượt", "Surefire run-05"),
    ("Demo Mockito", "3 lượt; 2,433 s; 811,00 ms/lượt", "Surefire run-05"),
    ("Spring Context demo", "2 lượt; 12,120 s; 6.060,00 ms/lượt", "Surefire run-05"),
    ("Tổng hợp Mock / không Mock", "268 lượt có Mockito / 256 lượt không Mockito", "Phân loại test"),
    ("B. THỰC NGHIỆM ĐỐI CHỨNG A/B", "", ""),
    ("A – Mockito", "10 lượt × 500 lời gọi; 87,07 µs/lời gọi; 8,353 s/lượt Maven", "ab-runs-raw.csv"),
    ("B – Repository thật + H2", "10 lượt × 500 lời gọi; 1.511,90 µs/lời gọi; 10.687,7 ms khởi tạo; 22,038 s/lượt Maven", "ab-runs-raw.csv"),
    ("So sánh A/B", "Cải thiện 94,24%; B chậm hơn 17,37 lần", "paired-comparison.csv"),
    ("C. ĐỘ BAO PHỦ", "", ""),
    ("12 lớp Service", "Line 97,85%; Branch 72,28%; Method 86,54%; Instruction 93,83%", "JaCoCo run-05"),
    ("Gói service.impl", "Line 91,59%; Branch 70,87%; Method 80,22%; Instruction 88,80%", "JaCoCo run-05"),
    ("Toàn hệ thống", "Line 93,44%; Branch 73,21%; Method 88,12%; Instruction 91,28%", "JaCoCo run-05"),
    ("Số lần chạy", "Full suite: 1 warm-up + 5 chính thức; A/B: 1 warm-up + 10 chính thức mỗi phương án", "runtime-summary.csv"),
    ("Phiên bản mã nguồn", "Git 08bc115 (version2); mã production không đổi", "git rev-parse HEAD"),
]

table = tables[11]
ensure_table_borders(table)
table.alignment = WD_TABLE_ALIGNMENT.CENTER
while len(table.rows) < len(summary_rows):
    table.add_row()

widths = [Cm(4.6), Cm(8.2), Cm(3.2)]
for i, row_values in enumerate(summary_rows):
    row = table.rows[i]
    is_header = i == 0
    is_group = row_values[0].startswith(("A.", "B.", "C."))
    for j, value in enumerate(row_values):
        cell = row.cells[j]
        cell.width = widths[j]
        set_cell(cell, value, bold=(is_header or is_group), size=10.5)
        if is_header:
            shade_cell(cell, "D9E2F3")
        elif is_group:
            shade_cell(cell, "E2EFDA")
    no_split(row)

# Repeat the header row on each page.
tr_pr = table.rows[0]._tr.get_or_add_trPr()
tbl_header = OxmlElement("w:tblHeader")
tbl_header.set(qn("w:val"), "true")
tr_pr.append(tbl_header)

# Narrative after the table, before the "Kết luận" heading.
paras[449].insert_paragraph_before(
    "Nguồn số liệu: Surefire XML và JaCoCo CSV của lượt run-05; thời gian A/B từ ab-runs-raw.csv; thời gian Maven được đo riêng với Surefire.",
    style="Normal",
)
paras[449].insert_paragraph_before(
    "Kết quả cho thấy Mocking giảm đáng kể thời gian thực thi và không cần hạ tầng, nhưng không kiểm chứng được SQL, transaction và ánh xạ JPA. Phương án B bao gồm Spring context và H2 nên chênh lệch 17,37 lần phản ánh cả chi phí hạ tầng, không chỉ chi phí của Mock.",
    style="Normal",
)
paras[449].insert_paragraph_before(
    "Vì vậy, Mocking và kiểm thử tích hợp cần được kết hợp: Mocking phù hợp cho kiểm thử đơn vị logic Service, còn JPA slice hoặc Testcontainers phù hợp cho kiểm chứng tầng dữ liệu.",
    style="Normal",
)

# ---------------------------------------------------------------------------
# 11. Section 3.5.4 - conclusion
# ---------------------------------------------------------------------------
set_text(
    paras[450],
    "Thực nghiệm trên Speed Delivery cho thấy Mocking phù hợp để cô lập logic của 12 lớp Service và kiểm soát các phụ thuộc ở biên. Bộ kiểm thử mặc định có 524 lượt thực thi, trong đó 268 lượt có sử dụng Mockito và 256 lượt không sử dụng Mockito; 180 lượt thuộc 12 lớp Service, gồm 148 lượt dùng Mockito và 32 lượt kiểm thử trực tiếp. Độ bao phủ dòng của 12 lớp đạt 97,85%, toàn hệ thống đạt 93,44%. Kết quả A/B cho thấy Mockito nhanh hơn 17,37 lần trong cùng nghiệp vụ, nhưng không thay thế kiểm thử tích hợp. Vì vậy, Mocking phát huy hiệu quả khi được áp dụng có chọn lọc và kết hợp với hình thức kiểm thử phù hợp cho từng tầng.",
)

# ---------------------------------------------------------------------------
# 12. Table 3.4 and 3.5 values
# ---------------------------------------------------------------------------
# Bảng 3.4: OrderServiceImpl branch 46,0 -> 47,0; total 72,3.
t34 = tables[9]
set_cell(t34.rows[7].cells[2], "47,0", size=11.5, align=WD_ALIGN_PARAGRAPH.CENTER)
set_cell(t34.rows[13].cells[1], "97,8", size=11.5, align=WD_ALIGN_PARAGRAPH.CENTER)
set_cell(t34.rows[13].cells[2], "72,3", size=11.5, align=WD_ALIGN_PARAGRAPH.CENTER)

# Bảng 3.5: keep one-decimal display but make the source explicit.
t35 = tables[10]
t35_values = [
    ["12 lớp service", "97,8", "72,3", "86,5", "93,8"],
    ["Gói service.impl", "91,6", "70,9", "80,2", "88,8"],
    ["Toàn hệ thống", "93,4", "73,2", "88,1", "91,3"],
]
for i, row_values in enumerate(t35_values, start=1):
    for j, value in enumerate(row_values):
        set_cell(t35.rows[i].cells[j], value, size=11.5, align=WD_ALIGN_PARAGRAPH.CENTER)

# ---------------------------------------------------------------------------
# 13. Chapter 4 synchronization
# ---------------------------------------------------------------------------
set_text(
    paras[461],
    "Trên 12 lớp Service trọng tâm, đề tài xây dựng 50 kịch bản tiêu biểu và triển khai 180 lượt thực thi, bao gồm luồng hợp lệ, dữ liệu biên và ngoại lệ. Toàn bộ 180 lượt đều đạt; độ bao phủ dòng đạt 97,85%, độ bao phủ nhánh đạt 72,28%. Cả 12 lớp vượt ngưỡng 90% dòng, trong đó 9 lớp đạt 100%.",
)

set_text(
    paras[462],
    "Bộ kiểm thử được mở rộng sang Controller, Security, Repository, Entity, DTO, Exception và Config, nâng tổng số lên 524 lượt thực thi và đều đạt theo báo cáo Surefire. Trong đó có 268 lượt sử dụng Mockito và 256 lượt không sử dụng Mockito. Độ bao phủ dòng của gói service.impl đạt 91,59%, toàn hệ thống đạt 93,44%; độ bao phủ nhánh toàn hệ thống đạt 73,21%.",
)

set_text(
    paras[466],
    "Độ bao phủ nhánh của 12 lớp Service mới đạt 72,28%. OrderServiceImpl đạt 46,97% và AuthServiceImpl đạt 78,12%; quality gate hiện tập trung vào độ bao phủ dòng nên chưa kiểm soát đầy đủ các nhánh chưa được thực thi.",
)

set_text(
    paras[467],
    "Sáu Service hạ tầng còn có độ bao phủ dòng thấp: AuditLogServiceImpl 35,48%, OTPServiceImpl 4,35%, MapServiceImpl 33,33%, EmailServiceImpl 25,00%, SMSServiceImpl 50,00% và FileStorageServiceImpl 28,57%.",
)

set_text(
    paras[468],
    "Kiểm thử đơn vị sử dụng Mocking chưa xác minh được SQL, transaction, khóa dữ liệu và ánh xạ JPA trên MySQL thật. Kiểm thử Repository bằng H2 chỉ bù đắp một phần do vẫn tồn tại khác biệt với cơ sở dữ liệu triển khai.",
)

set_text(
    paras[469],
    "Số liệu thời gian được ghi nhận trên một máy, với 5 lượt chạy full suite và 10 lượt A/B mỗi phương án; chưa đánh giá trên nhiều cấu hình phần cứng. Việc dùng H2 thay MySQL và chỉ thử nghiệm một nghiệp vụ A/B là hạn chế về tính đại diện. Chất lượng assertion và khả năng phát hiện lỗi thực sự cũng chưa được đánh giá bằng mutation testing.",
)

set_text(
    paras[476],
    "Nhìn chung, đề tài đã hoàn thành mục tiêu nghiên cứu và ứng dụng Mocking trong kiểm thử đơn vị cho Speed Delivery. Kết quả cho thấy kỹ thuật này phát huy hiệu quả khi được áp dụng đúng ranh giới phụ thuộc và kết hợp với các hình thức kiểm thử phù hợp; trong cùng nghiệp vụ, phương án Mockito nhanh hơn 17,37 lần so với Repository thật trên H2. Việc hoàn thiện độ bao phủ nhánh, kiểm thử hạ tầng và kiểm thử tích hợp sẽ góp phần nâng cao độ tin cậy của hệ thống.",
)

# Future work: add A/B expansion and hardware variation.
set_text(
    paras[474],
    "Hoàn thiện CI/CD bằng cách tách nhóm kiểm thử đơn vị chạy nhanh khỏi nhóm kiểm thử slice và tích hợp. Cần cách ly dữ liệu test demo, mở rộng thực nghiệm A/B cho nhiều nghiệp vụ và nhiều cấu hình phần cứng, đồng thời chạy kiểm thử nhiều lần với thứ tự ngẫu nhiên để phát hiện lỗi phụ thuộc trạng thái.",
)

doc.save(OUT)
print("saved", OUT)
