from docx import Document
from docx.shared import Pt, Cm
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT, WD_CELL_VERTICAL_ALIGNMENT
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from pathlib import Path

OUT = Path(__file__).parent / 'Bang_so_sanh_Mock_khong_Mock_du_an.docx'

def set_font(run, size=10, bold=False):
    run.font.name = 'Times New Roman'
    run.font.size = Pt(size)
    run.bold = bold
    run._element.get_or_add_rPr().rFonts.set(qn('w:eastAsia'), 'Times New Roman')

def set_cell(cell, text, bold=False, size=9):
    cell.text = ''
    p = cell.paragraphs[0]
    p.paragraph_format.space_after = Pt(0)
    p.paragraph_format.line_spacing = 1.0
    set_font(p.add_run(text), size, bold)
    cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER

doc = Document()
sec = doc.sections[0]
sec.top_margin = Cm(1.7)
sec.bottom_margin = Cm(1.7)
sec.left_margin = Cm(1.8)
sec.right_margin = Cm(1.8)
normal = doc.styles['Normal']
normal.font.name = 'Times New Roman'
normal.font.size = Pt(10)
normal._element.rPr.rFonts.set(qn('w:eastAsia'), 'Times New Roman')

p = doc.add_paragraph()
p.alignment = WD_ALIGN_PARAGRAPH.CENTER
p.paragraph_format.space_after = Pt(8)
set_font(p.add_run('BẢNG SO SÁNH KIỂM THỬ CÓ MOCK VÀ KHÔNG MOCK'), 14, True)

table = doc.add_table(rows=1, cols=3)
table.style = 'Table Grid'
table.alignment = WD_TABLE_ALIGNMENT.CENTER
table.autofit = False
headers = ['Tiêu chí đánh giá', 'Dự án hiện tại có sử dụng Mock', 'Dự án nếu không sử dụng Mock']
for i, header in enumerate(headers):
    set_cell(table.rows[0].cells[i], header, True, 9)

rows = [
    ('Đối tượng áp dụng trong thực nghiệm',
     'Bộ test hiện hành có 524 test. Trong đó, 180 test Mockito kiểm thử 12 lớp Service; các test còn lại dùng kỹ thuật phù hợp từng tầng (MVC, JPA/H2, filter, DTO, entity, exception...).',
     'Dự án chưa có lần chạy toàn bộ 524 test sau khi loại bỏ Mock. Đối chứng thực tế hiện có chỉ áp dụng cho AuthServiceImpl.login: SpringContextDemoTest chạy với Spring Boot + H2.'),
    ('Thời gian thực thi trung bình',
     'Toàn bộ dự án: 524/524 PASS, pipeline mvn clean verify khoảng 01:06. Riêng 180 unit test Service: 1,877 giây, trung bình 10,4 ms/test. Phép đo login Mock: 0,171 ms/lần.',
     'Chưa đo thời gian toàn dự án không Mock nên không thể đưa ra trung bình tương ứng. Riêng phép đo login Spring + H2: khoảng 109 ms/lần; khởi động Spring Context khoảng 13.173 ms. Đây không phải thời gian đại diện cho cả dự án.'),
    ('Mức độ phụ thuộc môi trường',
     '12 lớp Service được kiểm thử bằng Mockito thuần, không cần Spring Context/DB cho các unit test này; dependency được giả lập. Các test khác của dự án có thể dùng Spring MVC hoặc H2 tùy tầng.',
     'Nếu thay toàn bộ unit test bằng test không Mock, các dependency cần được cung cấp hoặc khởi tạo thật. Chưa có bộ chạy không Mock toàn dự án để xác nhận thời gian và yêu cầu môi trường; đối chứng login cần Spring Context + H2.'),
    ('Khả năng mô phỏng nhánh lỗi và biên',
     'Các unit test có thể quy định phản hồi của dependency bằng Mockito để kiểm tra nhánh thành công, lỗi và dữ liệu biên một cách cô lập.',
     'Có thể kiểm tra lỗi phát sinh từ thành phần thật trong môi trường đã dựng; cần chuẩn bị trạng thái/dữ liệu tương ứng. Không có số đo toàn dự án để đối chiếu mức bao phủ nhánh.'),
    ('Khả năng kiểm chứng tương tác',
     'Có thể xác minh lời gọi dependency, số lần gọi và đối số truyền bằng Mockito verify/ArgumentCaptor trong các test áp dụng kỹ thuật này.',
     'Có thể kiểm tra luồng tích hợp thực tế trong phạm vi thành phần được khởi tạo; nhưng thay đổi trạng thái/đầu ra không tự nó chứng minh số lần gọi hoặc đối số của từng dependency.'),
    ('Giới hạn và chi phí bảo trì',
     'Mock không xác minh cấu hình Spring, truy vấn persistence hoặc tích hợp hệ thống bên ngoài; mock/stub cần cập nhật khi hợp đồng dependency thay đổi. Dự án bù đắp bằng test MVC/JPA/direct phù hợp từng tầng.',
     'Khởi tạo dependency thật làm tăng cấu hình và chi phí chạy; H2 vẫn có thể khác MySQL production. Muốn so sánh thời gian/coverage toàn dự án cần xây dựng và đo một bộ không Mock cùng phạm vi.'),
]
for row in rows:
    cells = table.add_row().cells
    for i, value in enumerate(row):
        set_cell(cells[i], value, size=9)

widths = [Cm(4.0), Cm(7.1), Cm(7.1)]
for row in table.rows:
    for i, width in enumerate(widths):
        row.cells[i].width = width

doc.add_paragraph()
p = doc.add_paragraph()
p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
p.paragraph_format.space_after = Pt(0)
set_font(p.add_run('Ghi chú phạm vi: '), 9, True)
set_font(p.add_run('Dự án hiện không có số đo cho toàn bộ bộ test trong cấu hình “không dùng Mock”. Vì vậy cột này mô tả tác động dự kiến và ghi “chưa đo” ở chỉ số toàn dự án. Số 0,171 ms/login (Mock) và khoảng 109 ms/login (Spring + H2) chỉ thuộc phép đối chứng AuthServiceImpl.login; tỷ lệ khoảng 636 lần không đại diện cho toàn bộ dự án. 524 test hiện hành bao gồm nhiều kỹ thuật, không phải 524 test Mockito.'), 9)

doc.core_properties.title = 'Bảng so sánh kiểm thử có Mock và không Mock'
doc.save(OUT)
print(OUT)
