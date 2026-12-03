# -*- coding: utf-8 -*-
"""Bao cao doi chieu so lieu Chuong 3 - Chuong 4 (chi cac diem chua dong bo)."""
import os
from docx import Document
from docx.shared import Pt, Cm, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT, WD_ALIGN_VERTICAL
from docx.oxml.ns import qn
from docx.oxml import OxmlElement

OUT = os.path.join(os.path.dirname(os.path.dirname(os.path.dirname(
    os.path.abspath(__file__)))), "BAO_CAO_DONG_BO_BANG_SO_LIEU_CHUONG_3_4.docx")

LEFT = WD_ALIGN_PARAGRAPH.LEFT
CENTER = WD_ALIGN_PARAGRAPH.CENTER
JUST = WD_ALIGN_PARAGRAPH.JUSTIFY


def set_run(run, size=12.5, bold=False, italic=False, color=None):
    run.font.name = "Times New Roman"
    run._element.rPr.rFonts.set(qn("w:eastAsia"), "Times New Roman")
    run.font.size = Pt(size)
    run.bold = bold
    run.italic = italic
    if color is not None:
        run.font.color.rgb = color


def add_par(doc, text="", size=12.5, bold=False, italic=False, align=JUST,
            before=0, after=6, line=1.25, first=0.0, color=None):
    p = doc.add_paragraph()
    pf = p.paragraph_format
    pf.space_before = Pt(before)
    pf.space_after = Pt(after)
    pf.line_spacing = line
    if first:
        pf.first_line_indent = Cm(first)
    p.alignment = align
    if text:
        set_run(p.add_run(text), size, bold, italic, color)
    return p


def h1(doc, text):
    p = add_par(doc, text, size=15, bold=True, align=LEFT, before=18, after=8, line=1.15)
    p.paragraph_format.keep_with_next = True
    return p


def h2(doc, text):
    p = add_par(doc, text, size=13, bold=True, align=LEFT, before=12, after=6, line=1.15)
    p.paragraph_format.keep_with_next = True
    return p


def bullet(doc, text, size=12.5):
    p = doc.add_paragraph(style="List Bullet")
    pf = p.paragraph_format
    pf.space_before = Pt(0)
    pf.space_after = Pt(3)
    pf.line_spacing = 1.2
    p.alignment = JUST
    set_run(p.add_run(text), size)
    return p


def shade(cell, hexcolor):
    tcPr = cell._tc.get_or_add_tcPr()
    shd = OxmlElement("w:shd")
    shd.set(qn("w:val"), "clear")
    shd.set(qn("w:color"), "auto")
    shd.set(qn("w:fill"), hexcolor)
    tcPr.append(shd)


def cell_text(cell, text, size=10.5, bold=False, align=LEFT, italic=False, color=None):
    cell.vertical_alignment = WD_ALIGN_VERTICAL.CENTER
    p = cell.paragraphs[0]
    p.alignment = align
    pf = p.paragraph_format
    pf.space_before = Pt(0)
    pf.space_after = Pt(0)
    pf.line_spacing = 1.05
    for r in list(p.runs):
        r._element.getparent().remove(r._element)
    set_run(p.add_run(text), size, bold, italic, color)


def add_table(doc, data, widths, header_rows=1, group_rows=(), total_rows=(),
              font=10.5, aligns=None, caption=None):
    if caption:
        add_par(doc, caption, size=12, bold=True, align=LEFT, before=10, after=4, line=1.15)
    ncols = len(widths)
    t = doc.add_table(rows=len(data), cols=ncols)
    t.style = "Table Grid"
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    t.autofit = False
    tblPr = t._tbl.tblPr
    tw = OxmlElement("w:tblW")
    tw.set(qn("w:w"), str(int(sum(widths) * 567)))
    tw.set(qn("w:type"), "dxa")
    tblPr.append(tw)
    lay = OxmlElement("w:tblLayout")
    lay.set(qn("w:type"), "fixed")
    tblPr.append(lay)
    mar = OxmlElement("w:tblCellMar")
    for side, val in (("top", 40), ("left", 70), ("bottom", 40), ("right", 70)):
        e = OxmlElement("w:" + side)
        e.set(qn("w:w"), str(val))
        e.set(qn("w:type"), "dxa")
        mar.append(e)
    tblPr.append(mar)
    cols = t._tbl.tblGrid.findall(qn("w:gridCol"))
    for ci, w in enumerate(widths):
        if ci < len(cols):
            cols[ci].set(qn("w:w"), str(int(w * 567)))
        for row in t.rows:
            row.cells[ci].width = Cm(w)
    for ri, vals in enumerate(data):
        tr = t.rows[ri]
        trPr = tr._tr.get_or_add_trPr()
        trPr.append(OxmlElement("w:cantSplit"))
        if ri < header_rows:
            th = OxmlElement("w:tblHeader")
            th.set(qn("w:val"), "true")
            trPr.append(th)
        if ri in group_rows:
            merged = tr.cells[0].merge(tr.cells[-1])
            cell_text(merged, vals[0], font, True, LEFT)
            shade(merged, "E8EEF7")
            continue
        for ci, val in enumerate(vals):
            if aligns:
                a = aligns[ci]
            else:
                a = LEFT if ci == 0 else CENTER
            is_head = ri < header_rows
            cell_text(tr.cells[ci], val, font, bold=(is_head or ri in total_rows), align=a)
            if is_head:
                shade(tr.cells[ci], "D9E2F3")
            elif ri in total_rows:
                shade(tr.cells[ci], "F4F6FA")
    return t


def quote_box(doc, label, text):
    add_par(doc, label, size=11, bold=True, align=LEFT, before=8, after=2, line=1.0,
            color=RGBColor(0x44, 0x44, 0x44))
    t = doc.add_table(rows=1, cols=1)
    t.style = "Table Grid"
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    t.autofit = False
    t.rows[0]._tr.get_or_add_trPr().append(OxmlElement("w:cantSplit"))
    cell = t.cell(0, 0)
    cell.width = Cm(17.0)
    shade(cell, "F7F9FC")
    cell.vertical_alignment = WD_ALIGN_VERTICAL.CENTER
    p = cell.paragraphs[0]
    p.alignment = JUST
    pf = p.paragraph_format
    pf.space_before = Pt(3)
    pf.space_after = Pt(3)
    pf.line_spacing = 1.25
    pf.left_indent = Cm(0.2)
    pf.right_indent = Cm(0.2)
    set_run(p.add_run(text), 12)


def add_page_number(par):
    run = par.add_run()
    set_run(run, 9)
    f1 = OxmlElement("w:fldChar")
    f1.set(qn("w:fldCharType"), "begin")
    it = OxmlElement("w:instrText")
    it.set(qn("xml:space"), "preserve")
    it.text = "PAGE"
    f2 = OxmlElement("w:fldChar")
    f2.set(qn("w:fldCharType"), "end")
    run._r.append(f1)
    run._r.append(it)
    run._r.append(f2)


doc = Document()
st = doc.styles["Normal"]
st.font.name = "Times New Roman"
st.font.size = Pt(12.5)
st.element.rPr.rFonts.set(qn("w:eastAsia"), "Times New Roman")

sec = doc.sections[0]
sec.page_width = Cm(21.0)
sec.page_height = Cm(29.7)
sec.left_margin = Cm(2.0)
sec.right_margin = Cm(2.0)
sec.top_margin = Cm(2.0)
sec.bottom_margin = Cm(1.8)

footer_p = sec.footer.paragraphs[0]
footer_p.alignment = CENTER
set_run(footer_p.add_run("Trang "), 9)
add_page_number(footer_p)

# ---------------- Title ----------------
add_par(doc, "BÁO CÁO ĐỒNG BỘ SỐ LIỆU", size=18, bold=True, align=CENTER,
        before=6, after=2, line=1.1)
add_par(doc, "CHƯƠNG 3 – CHƯƠNG 4", size=18, bold=True, align=CENTER,
        before=0, after=4, line=1.1)
add_par(doc, "Đối chiếu báo cáo (12) với dữ liệu gốc Surefire / JaCoCo",
        size=12.5, italic=True, align=CENTER, before=0, after=2, line=1.1)
add_par(doc, "Mã nguồn: 08bc115 (nhánh version2)  ·  Ngày lập: 24/11/2026",
        size=11, align=CENTER, before=0, after=14, line=1.1)

add_par(doc,
        "Tài liệu này chỉ nêu những chỗ số liệu trong Chương 3 và Chương 4 chưa khớp với nhau "
        "hoặc chưa khớp với dữ liệu gốc. Các bảng đã đúng không được nhắc lại. Mỗi điểm chưa "
        "đồng bộ được trình bày theo ba cột: vị trí, giá trị đang ghi trong báo cáo và giá trị "
        "chuẩn kèm nguồn. Phần 2 cung cấp các bảng đã đồng bộ để dán trực tiếp; Phần 3 là các "
        "đoạn văn Chương 4 viết lại; Phần 4 xử lý đánh số hình; Phần 5 giải thích các cặp số "
        "khác phạm vi để tránh bị hiểu nhầm là mâu thuẫn. Không có nội dung nào trong báo cáo "
        "(12) bị thay đổi bởi tài liệu này.",
        size=12, first=1.0, after=8)

# ---------------- Section 1 ----------------
h1(doc, "1. Các điểm chưa đồng bộ")
add_par(doc,
        "Bảng dưới đây gom 18 điểm theo 5 nhóm. Nhóm A và C là các điểm phải sửa (sai số liệu "
        "hoặc sai nhãn). Nhóm B là số đúng nhưng thiếu ghi chú phạm vi nên bị đọc thành mâu thuẫn. "
        "Nhóm D là lỗi đánh số hình. Nhóm E là danh mục phụ lục không khớp Bảng 3.3.",
        size=12, first=1.0, after=6)

D = [
    ["STT", "Vị trí trong báo cáo", "Đang ghi trong báo cáo", "Giá trị chuẩn (đồng bộ) và nguồn"],
    ["A. SAI SỐ LIỆU – BẮT BUỘC SỬA"],
    ["A1", "Mục 3.4.2, đoạn “Thứ hai là tốc độ” (P446)",
     "“…chỉ mất 14,6 mili giây, nhanh hơn khoảng 153 lần… (2.237,4 mili giây mỗi test)”",
     "“…166,30 ms/test so với 419,22 ms/test của Phương án B (Spring + H2), nhanh hơn 2,52 lần”. "
     "Nguồn: Bảng 3.7, dòng “Thời gian trung bình mỗi test”."],
    ["A2", "Bảng 3.4, dòng OrderServiceImpl, cột Branch (%)",
     "46,0",
     "47,0 (46,97% = 31/66 nhánh). Nguồn: JaCoCo CSV run-10, OrderServiceImpl."],
    ["A3", "Bảng 3.6, dòng “Thời gian chạy một lượt Maven”",
     "7,744 giây/lượt Maven  |  21,185 giây/lượt Maven",
     "Đổi nhãn thành “Thời gian một lượt đo (wall-clock)”: 7,744 s | 21,185 s. Đây là wall_sec "
     "của 10 lượt đo vi mô (ab2-runs-raw.csv), không phải thời gian Maven. Thời gian Maven thật "
     "là 32,526 s | 45,717 s ở Bảng 3.7."],
    ["B. SỐ ĐÚNG NHƯNG THIẾU GHI CHÚ PHẠM VI"],
    ["B1", "Bảng 3.7, tiêu đề nhóm C",
     "“Độ bao phủ mã nguồn (JaCoCo – 12 lớp Service)” với A = 55,79%",
     "Đổi thành “Độ bao phủ mã nguồn (JaCoCo – mẫu 50 test/nhóm; mẫu số 12 lớp)”. Thêm ghi chú: "
     "55,79% / 60,81% là của mẫu 50 test/nhóm; toàn bộ suite trên cùng 12 lớp đạt 97,8% (Bảng 3.4)."],
    ["B2", "Bảng 3.7, dòng “Số lượng kiểm thử”",
     "50 test | 50 test | 100 test (dễ bị hiểu là trùng “50 kịch bản” ở Bảng 3.3)",
     "Ghi rõ “50 test case (53 lượt thực thi do PR-03 có 4 bộ dữ liệu)”. Phương án A gồm toàn bộ "
     "test Mockito của 12 lớp: Admin 3, Auth 6, Customer 4, Distance 3, Driver 5, Notification 3, "
     "Order 6, Payment 4, Pricing 4, Review 3, Voucher 5, Wallet 4."],
    ["B3", "Bảng 3.6, dòng “Chi phí khởi tạo Spring Context”",
     "10.030,6 ms",
     "Giữ số, thêm “chỉ Phương án B”. Ghi chú: 10,03 s là của phép đo A/B trên một phương thức; "
     "15,322 s ở Bảng 3.7 là trung bình 5 lượt của nhóm 50 test No-Mock — hai phép đo độc lập."],
    ["B4", "Bảng 3.6, dòng “Độ bao phủ”",
     "Line 57,14% (16/28); Branch 50,0% (4/8)",
     "Giữ số, thêm ghi chú: chỉ tính cho PaymentServiceImpl.processPayment (28 dòng, 8 nhánh), "
     "không so sánh trực tiếp với độ bao phủ 12 lớp ở Bảng 3.4 / 3.7."],
    ["C. CHƯƠNG 4 LỆCH VỚI CHƯƠNG 3 – BẮT BUỘC SỬA"],
    ["C1", "Chương 4, P478",
     "“…xây dựng 50 ca kiểm thử… độ bao phủ dòng đạt 97,8%…”",
     "“12 lớp có 173 phương thức (180 lượt thực thi: 148 Mock + 32 No-Mock); 50 kịch bản tiêu biểu "
     "ở Bảng 3.3; toàn bộ 180 lượt đạt; dòng 97,8%, nhánh 72,3%”. Bản đầy đủ ở Mục 3."],
    ["C2", "Chương 4, P479",
     "“…nâng tổng số lên 100 ca…”",
     "“…nâng tổng số lên 517 phương thức (524 lượt thực thi) trên 53 lớp: 268 lượt dùng Mock, "
     "256 lượt không dùng Mock…”."],
    ["C3", "Chương 4, P483",
     "“OrderServiceImpl đạt 46,0%”",
     "“OrderServiceImpl đạt 47,0%” (khớp Bảng 3.4 sau khi sửa A2)."],
    ["C4", "Chương 4, P486",
     "“…trong một lần chạy.”",
     "“…với 5 lượt lặp cho mỗi nhóm (10 lượt xen kẽ).” — khớp thiết kế Bảng 3.7."],
    ["D. ĐÁNH SỐ HÌNH VÀ DANH MỤC HÌNH"],
    ["D1", "P348, chú thích hình",
     "“Hình 3.2. Giao diện tổng quan của khách hàng” — trùng Hình 3.1, trong khi ảnh thực tế là "
     "sơ đồ kiến trúc 3 lớp",
     "“Hình 3.2. Sơ đồ kiến trúc ba lớp Controller – Service – Repository”."],
    ["D2", "DANH MỤC HÌNH ẢNH, P103–P118",
     "16 mục (3.1–3.16); thiếu Hình 3.2 (UML) và Hình 3.17; từ 3.2 trở đi lệch một bậc so với thân bài",
     "17 mục theo danh sách chuẩn ở Mục 4."],
    ["D3", "P353",
     "“Hình 3.4 mô tả kiến trúc tổng quát”",
     "“Hình 3.3 mô tả kiến trúc tổng quát”."],
    ["D4", "P370",
     "“Hình 3.6 minh họa giao diện Swagger”",
     "“Hình 3.5 minh họa giao diện Swagger”."],
    ["D5", "P440",
     "“Hình 3.18 biểu diễn độ bao phủ dòng”",
     "“Hình 3.17 biểu diễn độ bao phủ dòng”."],
    ["D6", "P367 và P105 (danh mục)",
     "“Khai báo thư viện kiểm thửu”",
     "“Khai báo thư viện kiểm thử”."],
    ["E. PHỤ LỤC KHÔNG KHỚP BẢNG 3.3"],
    ["E1", "PHỤ LỤC, P514 và bảng 53×8",
     "52 test case với mã TC01/ORD-01/PM-TC01… và phân loại HP/ED/EX khác Bảng 3.3: TC02 = ED "
     "so với AU-02 = EX; ORD-02 = ED so với OR-02 = EX; ORD-03 = ED so với OR-03 = HP; "
     "VOU-05 = ED so với VO-05 = HP; PRI-02/03/04 là kịch bản khác PR-02/03/04.",
     "Ghi rõ đây là “Danh mục test case tham khảo (52 ca)” độc lập với Bảng 3.3, hoặc đồng bộ "
     "mã và phân loại theo Bảng 3.3. Nếu giữ cả hai, phải nêu quan hệ giữa hai danh mục."],
]
add_table(doc, D, widths=[1.0, 3.2, 6.0, 6.8], header_rows=1,
          group_rows={1, 5, 10, 15, 22}, font=9.5,
          aligns=[CENTER, LEFT, LEFT, LEFT])

# ---------------- Section 2 ----------------
doc.add_page_break()
h1(doc, "2. Bảng số liệu chuẩn (dán trực tiếp vào báo cáo)")
add_par(doc,
        "Các bảng dưới đây đã đối chiếu với JaCoCo CSV run-10, Surefire XML và số liệu 50/50. "
        "Ô nào không đổi so với báo cáo (12) thì giữ nguyên; chỉ các ô được nêu ở nhóm A–B là khác.",
        size=12, first=1.0, after=4)

h2(doc, "2.1. Bảng 3.4 – Độ bao phủ của 12 lớp service trong phạm vi")
T34 = [
    ["Lớp service", "Line (%)", "Branch (%)", "Đạt ngưỡng 90% line"],
    ["AdminServiceImpl", "100,0", "83,3", "Đạt"],
    ["AuthServiceImpl", "100,0", "78,1", "Đạt"],
    ["CustomerServiceImpl", "96,1", "70,0", "Đạt"],
    ["DistanceServiceImpl", "100,0", "N/A", "Đạt"],
    ["DriverServiceImpl", "100,0", "90,0", "Đạt"],
    ["NotificationServiceImpl", "100,0", "N/A", "Đạt"],
    ["OrderServiceImpl", "94,9", "47,0", "Đạt"],
    ["PaymentServiceImpl", "100,0", "100,0", "Đạt"],
    ["PricingServiceImpl", "100,0", "100,0", "Đạt"],
    ["ReviewServiceImpl", "93,3", "85,7", "Đạt"],
    ["VoucherServiceImpl", "100,0", "95,0", "Đạt"],
    ["WalletServiceImpl", "100,0", "100,0", "Đạt"],
    ["Tổng 12 lớp", "97,8", "72,3", "Đạt"],
]
add_table(doc, T34, widths=[6.4, 3.2, 3.2, 4.2], total_rows={13}, font=11,
          aligns=[LEFT, CENTER, CENTER, CENTER])
add_par(doc,
        "Nguồn: JaCoCo CSV run-10 (commit 08bc115). Ô Branch để N/A với lớp không có nhánh. "
        "Ô OrderServiceImpl đổi từ 46,0 thành 47,0 (46,97% = 31/66).",
        size=10.5, italic=True, align=LEFT, before=3, after=10, line=1.1)

h2(doc, "2.2. Bảng 3.5 – Độ bao phủ theo ba phạm vi")
T35 = [
    ["Phạm vi", "Line (%)", "Branch (%)", "Method (%)", "Instruction (%)"],
    ["12 lớp service", "97,8", "72,3", "86,5", "93,8"],
    ["Gói service.impl", "91,6", "70,9", "80,2", "88,8"],
    ["Toàn hệ thống", "93,4", "73,2", "88,1", "91,3"],
]
add_table(doc, T35, widths=[5.4, 2.9, 2.9, 2.9, 2.9], font=11,
          aligns=[LEFT, CENTER, CENTER, CENTER, CENTER])
add_par(doc,
        "Bảng này đã khớp hoàn toàn với dữ liệu gốc, không cần sửa.",
        size=10.5, italic=True, align=LEFT, before=3, after=10, line=1.1)

h2(doc, "2.3. Bảng 3.6 – So sánh kiểm thử có và không sử dụng Mock (phép đo vi mô)")
T36 = [
    ["Tiêu chí đánh giá", "Kiểm thử đơn vị có sử dụng Mock", "Kiểm thử không sử dụng Mock"],
    ["Đối tượng kiểm thử", "PaymentServiceImpl.processPayment() – lớp Service thật.",
     "PaymentServiceImpl.processPayment() – lớp Service thật."],
    ["Thành phần phụ thuộc", "PaymentRepository và OrderRepository được thay bằng Mock của Mockito.",
     "Sử dụng PaymentRepository và OrderRepository thật."],
    ["Môi trường thực thi", "JUnit và Mockito; không khởi tạo Spring Context, không dùng cơ sở dữ liệu.",
     "Khởi tạo Spring Context; Repository truy cập cơ sở dữ liệu H2 trong bộ nhớ."],
    ["Số lượt đo", "10 lượt × 500 lời gọi (5.000 lời gọi).", "10 lượt × 500 lời gọi (5.000 lời gọi)."],
    ["Thời gian trung bình mỗi lời gọi", "94,35 µs/lời gọi.", "1.739,11 µs/lời gọi."],
    ["Thời gian một lượt đo (wall-clock)", "7,744 giây/lượt.", "21,185 giây/lượt."],
    ["Chi phí khởi tạo Spring Context", "Không khởi tạo Spring Context.",
     "10.030,6 ms theo kết quả thực nghiệm (chỉ Phương án B)."],
    ["Phạm vi có thể kiểm chứng", "Kiểm tra logic Service và tương tác với các Mock.",
     "Kiểm tra Service, Repository và lưu dữ liệu trên H2."],
    ["Độ bao phủ", "Line 57,14% (16/28); Branch 50,0% (4/8).",
     "Line 57,14% (16/28); Branch 50,0% (4/8)."],
    ["So sánh thời gian trung bình", "Thấp hơn.", "Cao hơn khoảng 18,43 lần so với có mock."],
    ["Giới hạn", "Không kiểm tra truy vấn SQL, ánh xạ JPA, transaction và lưu trữ thực tế.",
     "H2 không hoàn toàn tương đương MySQL; thời gian gồm cả khởi tạo Spring Context và truy xuất dữ liệu."],
]
add_table(doc, T36, widths=[3.8, 6.6, 6.6], font=9.5,
          aligns=[LEFT, LEFT, LEFT])
add_par(doc, "Ghi chú 1: 7,744 s và 21,185 s là thời gian wall-clock của một lượt đo vi mô "
             "(10 lượt × 500 lời gọi, có 200 lời gọi warm-up), không phải thời gian chạy Maven. "
             "Thời gian Maven của hai nhóm 50 test được báo cáo riêng tại Bảng 3.7 "
             "(32,526 s và 45,717 s).",
        size=10.5, italic=True, align=JUST, before=3, after=2, line=1.1)
add_par(doc, "Ghi chú 2: độ bao phủ 57,14% dòng / 50,0% nhánh chỉ tính cho "
             "PaymentServiceImpl.processPayment (28 dòng, 8 nhánh), không so sánh trực tiếp "
             "với độ bao phủ 12 lớp ở Bảng 3.4 và Bảng 3.7.",
        size=10.5, italic=True, align=JUST, before=0, after=10, line=1.1)

h2(doc, "2.4. Bảng 3.7 – Bảng tổng hợp kết quả thực nghiệm (50 Mock + 50 No-Mock)")
T37 = [
    ["Tiêu chí", "Phương án A – Có Mock (Mockito)",
     "Phương án B – Không Mock (Repository thật + H2)", "Tổng"],
    ["A. Quy mô và kết quả thực thi"],
    ["Số lượng kiểm thử", "50 test case (53 lượt thực thi)", "50 test case (53 lượt thực thi)",
     "100 test case (106 lượt thực thi)"],
    ["Số lần chạy", "5 lượt", "5 lượt", "10 lượt (xen kẽ 2 nhóm)"],
    ["Kết quả thực thi", "53/53 đạt", "53/53 đạt", "106/106 đạt (0 lỗi, 0 bỏ qua)"],
    ["B. Thời gian thực thi (Surefire và Maven)"],
    ["Thời gian Surefire trung bình", "8,315 s", "20,961 s", "Không Mock chậm hơn 2,52 lần"],
    ["Thời gian trung bình mỗi test", "166,30 ms", "419,22 ms", "Tính theo Surefire trên 50 test case"],
    ["Khởi động Spring Context", "Không khởi tạo", "15,322 s", "Chỉ Phương án B dùng Spring + H2"],
    ["Thời gian Maven trung bình", "32,526 s", "45,717 s", "Không Mock chậm hơn 1,41 lần"],
    ["Thời gian đo ngoài (Wall-clock)", "35,435 s", "48,471 s", "Đo bằng đồng hồ ngoài"],
    ["C. Độ bao phủ mã nguồn (JaCoCo – mẫu 50 test/nhóm; mẫu số 12 lớp Service)"],
    ["Line (%)", "55,79", "60,81", "Gộp: 60,81"],
    ["Branch (%)", "37,13", "38,61", "Gộp: 39,11"],
    ["Method (%)", "39,74", "42,31", "Gộp: 42,31"],
    ["Instruction (%)", "50,40", "54,84", "Gộp: 54,87"],
]
add_table(doc, T37, widths=[4.6, 4.3, 4.6, 3.5], header_rows=1,
          group_rows={1, 5, 11}, font=9.5,
          aligns=[LEFT, CENTER, CENTER, LEFT])
add_par(doc, "Ghi chú 1: 50 test case của mỗi phương án trải trên đủ 12 lớp service có test: "
             "Admin (3), Auth (6), Customer (4), Distance (3), Driver (5), Notification (3), "
             "Order (6), Payment (4), Pricing (4), Review (3), Voucher (5), Wallet (4). Mã PR-03 "
             "dùng @ParameterizedTest với 4 bộ dữ liệu nên mỗi lượt chạy có 53 lượt thực thi.",
        size=10.5, italic=True, align=JUST, before=3, after=2, line=1.1)
add_par(doc, "Ghi chú 2: độ bao phủ ở nhóm C chỉ tính trên mẫu 50 test/nhóm, với mẫu số 837 dòng "
             "của 12 lớp. Vì vậy 55,79% / 60,81% thấp hơn độ bao phủ của toàn bộ suite "
             "trên cùng 12 lớp tại Bảng 3.4 (97,8%); hai bảng đo hai phạm vi khác nhau.",
        size=10.5, italic=True, align=JUST, before=0, after=2, line=1.1)
add_par(doc, "Ghi chú 3: Bảng 3.6 là phép đo vi mô trên một phương thức nên số liệu thời gian và "
             "độ bao phủ không so sánh trực tiếp với bảng này (xem Phần 5).",
        size=10.5, italic=True, align=JUST, before=0, after=8, line=1.1)

h2(doc, "2.5. Bảng P.1 – Thành phần 50 test của Phương án A (bảng kiểm tra, không đưa vào luận văn)")
TP = [
    ["Lớp service", "Số test của A", "Ghi chú"],
    ["AdminServiceImplTest", "3", "Có mock"],
    ["AuthServiceImplTest", "6", "Có mock"],
    ["CustomerServiceImplTest", "4", "Có mock"],
    ["DistanceServiceImplTest", "3", "Có mock"],
    ["DriverServiceImplTest", "5", "Có mock"],
    ["NotificationServiceImplTest", "3", "Có mock"],
    ["OrderServiceImplTest", "6", "Có mock"],
    ["PaymentServiceImplTest", "4", "Có mock"],
    ["PricingServiceImplTest", "4", "Có mock"],
    ["ReviewServiceImplTest", "3", "Có mock"],
    ["VoucherServiceImplTest", "5", "Có mock"],
    ["WalletServiceImplTest", "4", "Có mock"],
    ["Tổng", "50", "12 lớp; riêng PR-03 có 4 bộ dữ liệu → 53 lượt thực thi"],
]
add_table(doc, TP, widths=[6.4, 3.2, 7.4], total_rows={13}, font=10.5,
          aligns=[LEFT, CENTER, LEFT])

# ---------------- Section 3 ----------------
h1(doc, "3. Các đoạn văn cần thay – bản chuẩn")
add_par(doc,
        "Năm đoạn dưới đây thay thế đúng năm đoạn tương ứng trong Chương 4 và mục 3.4.2; các đoạn "
        "còn lại giữ nguyên. Số liệu lấy từ test-inventory.csv (53 lớp, 517 phương thức, 524 lượt "
        "thực thi) và JaCoCo run-10.",
        size=12, first=1.0, after=4)

quote_box(doc, "Thay cho P478 (mục “Kết quả đạt được”):",
          "Trên 12 lớp service trọng tâm, bộ kiểm thử gồm 173 phương thức (180 lượt thực thi, "
          "trong đó 148 lượt dùng Mockito và 32 lượt không dùng Mock); 50 kịch bản tiêu biểu được "
          "trình bày tại Bảng 3.3. Toàn bộ 180 lượt thực thi đều đạt; độ bao phủ dòng của 12 lớp "
          "đạt 97,8% và độ bao phủ nhánh đạt 72,3%. Cả 12 lớp vượt ngưỡng 90% dòng, trong đó 9 "
          "lớp đạt 100%.")

quote_box(doc, "Thay cho P479 (mục “Kết quả đạt được”):",
          "Bộ kiểm thử được mở rộng sang controller, security, repository, entity, DTO, exception "
          "và config, nâng tổng số lên 517 phương thức (524 lượt thực thi) trên 53 lớp, trong đó "
          "268 lượt dùng Mock và 256 lượt không dùng Mock; tất cả đều đạt theo báo cáo Surefire. "
          "Độ bao phủ dòng của gói service.impl đạt 91,6%, toàn hệ thống đạt 93,4%; độ bao phủ "
          "nhánh toàn hệ thống đạt 73,2%.")

quote_box(doc, "Thay cho P483 (mục “Các hạn chế”):",
          "Độ bao phủ nhánh của 12 lớp service mới đạt 72,3%. OrderServiceImpl đạt 47,0% và "
          "AuthServiceImpl đạt 78,1%; quality gate hiện tập trung vào độ bao phủ dòng nên chưa "
          "kiểm soát đầy đủ các nhánh chưa được thực thi.")

quote_box(doc, "Thay cho P486 (mục “Các hạn chế”):",
          "Số liệu thời gian được ghi nhận trên một máy, với 5 lượt lặp cho mỗi nhóm (10 lượt xen "
          "kẽ giữa hai nhóm). Một số test demo khởi tạo Spring context cần được cách ly dữ liệu tốt "
          "hơn; chất lượng assertion và khả năng phát hiện lỗi thực sự cũng chưa được đánh giá "
          "bằng mutation testing.")

quote_box(doc, "Thay cho P446 (mục 3.4.2 “Hiệu quả của Mocking”, bullet “Thứ hai là tốc độ”):",
          "Thứ hai là tốc độ: theo Bảng 3.7, trung bình mỗi test của Phương án A (Mock) mất "
          "166,30 ms, so với 419,22 ms của Phương án B (Spring + H2), tức nhanh hơn 2,52 lần.")

# ---------------- Section 4 ----------------
h1(doc, "4. Đánh số hình và danh mục hình")
add_par(doc,
        "Sau khi sửa chú thích P348 thành “Hình 3.2. Sơ đồ kiến trúc ba lớp Controller – Service – "
        "Repository”, thân bài có đúng 17 hình (3.1–3.17). Cần thay khối Hình 3.x trong DANH MỤC "
        "HÌNH ẢNH bằng danh sách dưới đây; giữ nguyên các mục Hình 1.x và Hình 2.x. Số trang trong "
        "danh mục cập nhật bằng cách chọn toàn bộ danh mục và nhấn F9 (hoặc chuột phải → Update Field).",
        size=12, first=1.0, after=6)

FL = [
    ["Số hình", "Tên hình (chuẩn)", "Caption tại"],
    ["3.1", "Giao diện tổng quan của khách hàng", "P346"],
    ["3.2", "Sơ đồ kiến trúc ba lớp Controller – Service – Repository", "P348"],
    ["3.3", "Kiến trúc kiểm thử đơn vị với Mocking", "P355"],
    ["3.4", "Khai báo thư viện kiểm thử trong file pom.xml", "P367"],
    ["3.5", "Danh sách endpoint của hệ thống trên Swagger UI", "P372"],
    ["3.6", "Cấu trúc thư mục mã nguồn và mã kiểm thử", "P385"],
    ["3.7", "Mã nguồn kiểm thử KB01 – Đăng ký tài khoản thành công", "P391"],
    ["3.8", "Mã nguồn kiểm thử KB02 – Từ chối email đã tồn tại", "P396"],
    ["3.9", "Mã nguồn kiểm thử KB03 – Tạo đơn và xác minh ArgumentCaptor", "P401"],
    ["3.10", "Mã nguồn kiểm thử KB04 – Voucher hết hạn", "P406"],
    ["3.11", "Mã nguồn kiểm thử KB05 – Phụ phí theo trọng lượng", "P411"],
    ["3.12", "Kết quả thực thi KB01 – register_Success", "P416"],
    ["3.13", "Kết quả thực thi KB02 – register_DuplicateEmail", "P420"],
    ["3.14", "Kết quả thực thi KB03 – createOrder_VerifyOrderSaved", "P424"],
    ["3.15", "Kết quả thực thi KB04 – validate_Expired", "P428"],
    ["3.16", "Kết quả thực thi KB05 – weightSurcharge_Parametrized", "P432"],
    ["3.17", "Độ bao phủ dòng của 12 lớp service so với ngưỡng 90%", "P442"],
]
add_table(doc, FL, widths=[2.0, 12.5, 2.5], font=10.5,
          aligns=[CENTER, LEFT, CENTER])

add_par(doc, "Ba tham chiếu trong thân bài cần sửa cho khớp danh sách trên:",
        size=12, before=6, after=2, first=0.4)
bullet(doc, "P353: “Hình 3.4 mô tả kiến trúc tổng quát” → “Hình 3.3 mô tả kiến trúc tổng quát”.")
bullet(doc, "P370: “Hình 3.6 minh họa giao diện Swagger” → “Hình 3.5 minh họa giao diện Swagger”.")
bullet(doc, "P440: “Hình 3.18 biểu diễn độ bao phủ dòng” → “Hình 3.17 biểu diễn độ bao phủ dòng”.")
bullet(doc, "P367 và mục Hình 3.4 trong danh mục: sửa lỗi chính tả “kiểm thửu” → “kiểm thử”.")

# ---------------- Section 5 ----------------
h1(doc, "5. Các cặp số khác phạm vi – không phải mâu thuẫn")
add_par(doc,
        "Năm cặp số dưới đây đang nằm cạnh nhau trong báo cáo nên dễ bị đọc là mâu thuẫn, nhưng "
        "thực tế đo ở hai phạm vi khác nhau. Chỉ cần thêm một câu ghi chú phạm vi là đủ; không phải "
        "sửa số.",
        size=12, first=1.0, after=6)
P5 = [
    ["Cặp số", "Phạm vi đo", "Cách ghi chú"],
    ["97,8% (Bảng 3.4) và 55,79% (Bảng 3.7)",
     "Toàn bộ suite: 180 lượt thực thi trên 12 lớp, so với mẫu 50 test/nhóm của thực nghiệm 50/50.",
     "“Chỉ số ở Bảng 3.7 tính trên mẫu 50 test/nhóm nên thấp hơn độ bao phủ toàn bộ suite ở Bảng 3.4.”"],
    ["10.030,6 ms (Bảng 3.6) và 15,322 s (Bảng 3.7)",
     "Phép đo A/B trên một phương thức, so với trung bình 5 lượt của nhóm 50 test No-Mock.",
     "“Hai phép đo độc lập: 10,03 s là của phép đo vi mô; 15,322 s là trung bình khởi tạo context "
     "của nhóm 50 test.”"],
    ["57,14% dòng / 50,0% nhánh (Bảng 3.6) và 55,79–60,81% (Bảng 3.7)",
     "PaymentServiceImpl.processPayment (28 dòng, 8 nhánh), so với 12 lớp service (837 dòng).",
     "“Bảng 3.6 chỉ đo một phương thức; Bảng 3.7 đo trên phạm vi 12 lớp.”"],
    ["94,35 µs/lời gọi (Bảng 3.6) và 166,30 ms/test (Bảng 3.7)",
     "Một lời gọi trong vòng lặp 500 lần sau 200 lần warm-up, so với một phương thức test hoàn chỉnh.",
     "“Bảng 3.6 đo chi phí một lời gọi; Bảng 3.7 đo trọn phương thức test (gồm thiết lập và assertion).”"],
    ["1.739,11 µs/lời gọi (Bảng 3.6) và 419,22 ms/test (Bảng 3.7)",
     "Repository thật + H2 với context đã khởi tạo, so với trọn phương thức test có khởi tạo context "
     "chia đều cho 50 test.",
     "“Bảng 3.6 đo trong vòng lặp; Bảng 3.7 tính cả chi phí khởi tạo Spring Context.”"],
]
add_table(doc, P5, widths=[5.6, 5.6, 5.8], font=9.5,
          aligns=[LEFT, LEFT, LEFT])

# ---------------- Section 6 ----------------
h1(doc, "6. Nguồn đối chiếu")
bullet(doc, "Commit 08bc115731d78461adca0eeed2e5d601d7f4c653, nhánh version2.")
bullet(doc, "experiment-results/raw/suite/run-10-jacoco.csv – độ bao phủ từng lớp (JaCoCo).")
bullet(doc, "experiment-results/final/summary.json – tổng hợp suite, coverage ba phạm vi, phép đo A/B.")
bullet(doc, "experiment-results/test-inventory.csv – 53 lớp, 517 phương thức, 524 lượt thực thi "
            "(268 Mock + 256 No-Mock).")
bullet(doc, "experiment-results/exp50/metrics_summary.csv, coverage_summary.csv, test_inventory.csv "
            "– số liệu 50 Mock + 50 No-Mock.")
bullet(doc, "experiment-results/raw/ab2/ab2-runs-raw.csv – wall-clock 10 lượt đo A/B.")
bullet(doc, "Lệnh đo: mvn -q clean verify; kiểm chứng chéo 50/50: python "
            "experiment-results/scripts/verify_exp50.py (46/46 PASS).")

add_par(doc,
        "Tài liệu này không sửa trực tiếp file (12).docx. Sau khi áp dụng, nên chạy lại "
        "mvn -q clean verify để xác nhận các con số không đổi trước khi nộp.",
        size=10.5, italic=True, align=JUST, before=12, after=0, line=1.15)

doc.save(OUT)
print("saved:", OUT)
print("paragraphs:", len(doc.paragraphs), "tables:", len(doc.tables))
for i, t in enumerate(doc.tables):
    print("  table", i, "rows", len(t.rows), "cols", len(t.columns))
