from docx import Document
from docx.shared import Pt, Cm
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT, WD_CELL_VERTICAL_ALIGNMENT
from docx.oxml.ns import qn
from pathlib import Path

OUT = Path(__file__).parent / 'Bao_cao_So_sanh_Mock_va_Khong_Mock_ngan.docx'


def set_font(run, size=10, bold=False, italic=False):
    run.font.name = 'Times New Roman'
    run.font.size = Pt(size)
    run.bold = bold
    run.italic = italic
    run._element.get_or_add_rPr().rFonts.set(qn('w:eastAsia'), 'Times New Roman')


def set_cell(cell, text, bold=False, size=8.5):
    cell.text = ''
    p = cell.paragraphs[0]
    p.paragraph_format.space_after = Pt(0)
    p.paragraph_format.space_before = Pt(0)
    p.paragraph_format.line_spacing = 1.0
    set_font(p.add_run(text), size, bold)
    cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER


def para(text, size=10, bold_prefix=None, space_after=4):
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
    p.paragraph_format.space_after = Pt(space_after)
    p.paragraph_format.line_spacing = 1.1
    if bold_prefix:
        set_font(p.add_run(bold_prefix), size, True)
    set_font(p.add_run(text), size)
    return p


doc = Document()
sec = doc.sections[0]
sec.top_margin = Cm(2.0)
sec.bottom_margin = Cm(2.0)
sec.left_margin = Cm(1.6)
sec.right_margin = Cm(1.6)

normal = doc.styles['Normal']
normal.font.name = 'Times New Roman'
normal.font.size = Pt(10)
normal._element.rPr.rFonts.set(qn('w:eastAsia'), 'Times New Roman')

p = doc.add_paragraph()
p.alignment = WD_ALIGN_PARAGRAPH.CENTER
p.paragraph_format.space_after = Pt(2)
set_font(p.add_run('SO SÁNH KIỂM THỬ CÓ MOCK VÀ KHÔNG MOCK'), 14, True)

p = doc.add_paragraph()
p.alignment = WD_ALIGN_PARAGRAPH.CENTER
p.paragraph_format.space_after = Pt(8)
set_font(p.add_run('Speed Delivery — đo ngày 08/11/2026, JDK 21, Maven 3.9.16'), 9.5, italic=True)

para('Cùng chức năng AuthServiceImpl.login, chạy Mockito thuần và Spring Boot + H2. Toàn bộ 524 test đạt; coverage toàn dự án 93,44% line, 73,21% branch.', 9.5)

table = doc.add_table(rows=1, cols=3)
table.style = 'Table Grid'
table.alignment = WD_TABLE_ALIGNMENT.CENTER
table.autofit = False

for i, header in enumerate(['Tiêu chí', 'Có Mock', 'Không Mock (Spring + H2)']):
    set_cell(table.rows[0].cells[i], header, True, 9)

rows = [
    ('Đối tượng áp dụng',
     '180 unit test Mockito của 12 lớp Service; toàn dự án 524 test.',
     '81 test JPA slice (@DataJpaTest + H2) và 2 test Spring Context.'),
    ('Thời gian trung bình',
     '180 test Service: 4,43 giây (24,6 ms/test); login 0,227 ms/lần.',
     '81 test JPA: 3,92 giây (48,4 ms/test); login 117,1 ms/lần.'),
    ('Phụ thuộc môi trường',
     'Không cần Spring, cơ sở dữ liệu hay mạng; dependency giả lập.',
     'Cần Spring Context và H2 in-memory; khởi động 15,48 giây.'),
    ('Mô phỏng nhánh lỗi, biên',
     'Stub lỗi trực tiếp; DEMO-2 mô phỏng DB sập, kiểm tra dừng sớm.',
     'Phải dựng lỗi trong Spring + H2; không có bài tương đương.'),
    ('Kiểm chứng tương tác',
     'verify/ArgumentCaptor đếm lời gọi và kiểm tra đối số truyền vào.',
     'Chỉ xác nhận kết quả, trạng thái; không đếm được lời gọi.'),
    ('Giới hạn và bảo trì',
     'Bỏ qua Spring, JPA/SQL, MySQL; mock phải sửa khi đổi hợp đồng.',
     'Khởi động chậm, seed dữ liệu thủ công; H2 khác MySQL.'),
]

for row in rows:
    cells = table.add_row().cells
    for i, value in enumerate(row):
        set_cell(cells[i], value)

for row in table.rows:
    for i, width in enumerate([Cm(3.2), Cm(7.3), Cm(7.3)]):
        row.cells[i].width = width

doc.add_paragraph()

para('Mock phù hợp để kiểm tra nhanh logic và nhánh lỗi; Spring + H2 dùng cho kiểm tra tích hợp. Tỷ lệ 516 lần chỉ đúng trong phép đo này.', 9.5, bold_prefix='Kết luận. ')

p = doc.add_paragraph()
set_font(p.add_run('Nguồn: '), 8.5, True)
set_font(p.add_run('log trong bang_chung_so_lieu/ (run_demo_mock_moi.log, run_demo_spring_moi.log, run_verify_so_sanh_mock.log, jacoco_so_sanh_mock.csv); thiết kế đối chứng theo mục 3.4.6 bản thảo Chương 3.'), 8.5)

doc.core_properties.title = 'So sánh kiểm thử có Mock và không Mock'
doc.core_properties.subject = 'Bản ngắn gọn — số liệu đo 08/11/2026'
doc.save(OUT)
print(OUT)
