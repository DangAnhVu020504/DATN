from docx import Document
from docx.shared import Pt, Cm
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT, WD_CELL_VERTICAL_ALIGNMENT
from docx.oxml.ns import qn
from pathlib import Path

OUT = Path(__file__).parent / 'Bao_cao_So_sanh_Mock_va_Khong_Mock_v2.docx'


def set_font(run, size=10, bold=False, italic=False):
    run.font.name = 'Times New Roman'
    run.font.size = Pt(size)
    run.bold = bold
    run.italic = italic
    run._element.get_or_add_rPr().rFonts.set(qn('w:eastAsia'), 'Times New Roman')


def set_cell(cell, text, bold=False, size=9):
    cell.text = ''
    p = cell.paragraphs[0]
    p.paragraph_format.space_after = Pt(0)
    p.paragraph_format.line_spacing = 1.0
    set_font(p.add_run(text), size, bold)
    cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER


def para(text, size=10, bold_prefix=None, space_after=6, italic=False):
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
    p.paragraph_format.space_after = Pt(space_after)
    p.paragraph_format.line_spacing = 1.15
    if bold_prefix:
        set_font(p.add_run(bold_prefix), size, True)
    set_font(p.add_run(text), size, italic=italic)
    return p


def bullet(text, size=9.5):
    p = doc.add_paragraph(style='List Bullet')
    p.paragraph_format.space_after = Pt(1)
    p.paragraph_format.line_spacing = 1.05
    set_font(p.add_run(text), size)
    return p


doc = Document()
sec = doc.sections[0]
sec.top_margin = Cm(1.8)
sec.bottom_margin = Cm(1.8)
sec.left_margin = Cm(1.9)
sec.right_margin = Cm(1.9)

normal = doc.styles['Normal']
normal.font.name = 'Times New Roman'
normal.font.size = Pt(10)
normal._element.rPr.rFonts.set(qn('w:eastAsia'), 'Times New Roman')

p = doc.add_paragraph()
p.alignment = WD_ALIGN_PARAGRAPH.CENTER
p.paragraph_format.space_after = Pt(2)
set_font(p.add_run('SO SÁNH KIỂM THỬ CÓ MOCK VÀ KHÔNG MOCK'), 15, True)

p = doc.add_paragraph()
p.alignment = WD_ALIGN_PARAGRAPH.CENTER
p.paragraph_format.space_after = Pt(10)
set_font(p.add_run('Dự án Speed Delivery — số liệu đo ngày 08/11/2026'), 10, italic=True)

para('Thí nghiệm đặt hai cấu hình kiểm thử cạnh nhau trên cùng chức năng đăng nhập AuthServiceImpl.login. Một bên dùng Mockito thuần, bên còn lại chạy trong Spring Boot với H2 in-memory. Cách bố trí này kế thừa thiết kế đối chứng ở mục 3.4.6 của bản thảo Chương 3, nhưng toàn bộ số liệu dưới đây được đo lại, không lấy từ lần chạy cũ.')

para('Ba lệnh thực hiện trong thư mục speed-backend, trên JDK 21.0.10 và Maven 3.9.16:', 9.5, space_after=2)
bullet('mvn -Dtest=MockingDemoTest test — log: bang_chung_so_lieu/run_demo_mock_moi.log')
bullet('mvn -Dtest=SpringContextDemoTest test — log: bang_chung_so_lieu/run_demo_spring_moi.log')
bullet('mvn clean verify — log: bang_chung_so_lieu/run_verify_so_sanh_mock.log; JaCoCo: bang_chung_so_lieu/jacoco_so_sanh_mock.csv')

para('Lần chạy toàn bộ ghi nhận 524/524 test đạt, không có failure hay error; thời gian pipeline 01:17 phút, jacoco:check vượt mọi ngưỡng. Độ bao phủ toàn dự án là 93,44% line và 73,21% branch trên 66 lớp.', 9.5)

p = doc.add_paragraph()
p.paragraph_format.space_before = Pt(5)
p.paragraph_format.space_after = Pt(4)
set_font(p.add_run('Bảng 1. Đối chiếu hai cấu hình kiểm thử'), 11, True)

table = doc.add_table(rows=1, cols=3)
table.style = 'Table Grid'
table.alignment = WD_TABLE_ALIGNMENT.CENTER
table.autofit = False

for i, header in enumerate(['Tiêu chí đánh giá', 'Kiểm thử có sử dụng Mock', 'Kiểm thử không sử dụng Mock (Spring Context / H2)']):
    set_cell(table.rows[0].cells[i], header, True, 9)

rows = [
    (
        'Đối tượng áp dụng trong thực nghiệm',
        '180 unit test Mockito của 12 lớp Service; controller dùng mock service, JwtAuthenticationFilter dùng mock dependency. Toàn bộ dự án có 524 test.',
        '81 test JPA slice (@DataJpaTest + H2, repository thật) và 2 test SpringContextDemoTest cho login. Chưa có bộ không Mock thay thế trọn bộ 524 test.'
    ),
    (
        'Thời gian thực thi trung bình',
        '180 test Service: 4,43 giây, trung bình 24,6 ms/test. Login 10.000 lần: 2.268 ms, tức 0,227 ms/lần.',
        '81 test JPA: 3,92 giây, trung bình 48,4 ms/test. Login 10 lần: 1.171 ms, tức 117,1 ms/lần; khởi động Spring Context 15,48 giây.'
    ),
    (
        'Mức độ phụ thuộc môi trường',
        'Không cần Spring Context, cơ sở dữ liệu hay mạng; dependency được giả lập tại ranh giới kiểm thử.',
        'Bắt buộc nạp Spring Context và H2 in-memory. H2 không thay thế được kiểm thử tương thích MySQL production.'
    ),
    (
        'Khả năng mô phỏng nhánh lỗi và biên',
        'Quy định phản hồi lỗi cho từng dependency. DEMO-2 stub DataAccessResourceFailureException để mô phỏng DB sập và xác nhận luồng dừng trước các bước sau.',
        'Lỗi phải dựng trong môi trường Spring + H2; không có bài tương đương DEMO-2 trong bộ hiện tại.'
    ),
    (
        'Khả năng kiểm chứng tương tác',
        'verify/ArgumentCaptor xác nhận lời gọi và đối số. DEMO-1 kiểm tra 10.001 lần gọi authenticate, findByEmail; DEMO-3 xác nhận email/OTP không bị gọi, audit gọi đúng 1 lần.',
        'Xác nhận được kết quả và trạng thái thật, nhưng không đếm được số lần gọi dependency. Muốn làm vậy phải thêm spy hoặc bean ghi nhận.'
    ),
    (
        'Giới hạn và chi phí bảo trì',
        'Bỏ qua Spring wiring, truy vấn JPA/SQL và tương thích MySQL; mock phải sửa khi hợp đồng dependency đổi. Dự án bù bằng test JPA slice và controller MVC.',
        'Chi phí khởi động 15,48 giây, lớn hơn tổng 4,43 giây của 180 unit test Service. Phải seed dữ liệu thủ công và thời gian chạy tăng khi bộ test mở rộng.'
    ),
]

for row in rows:
    cells = table.add_row().cells
    for i, value in enumerate(row):
        set_cell(cells[i], value, size=9)

for row in table.rows:
    for i, width in enumerate([Cm(3.4), Cm(6.9), Cm(6.9)]):
        row.cells[i].width = width

doc.add_paragraph()

para('Khác biệt lớn nhất nằm ở chi phí cố định của môi trường. Một lần login qua Spring + H2 tốn 117,1 ms, trong khi bản Mock chỉ 0,227 ms; tỷ lệ khoảng 516 lần. Con số này không nên đọc như tốc độ thật của nghiệp vụ, bởi bên không Mock còn gánh thời gian dựng context, ánh xạ Hibernate và truy vấn. Phép đo có ý nghĩa ở chỗ cho thấy cái giá phải trả khi kiểm thử một luồng đơn lẻ bằng hạ tầng đầy đủ. Điều đó cũng giải thích vì sao 15,48 giây khởi động Spring lại dài hơn toàn bộ 4,43 giây chạy 180 unit test Service.', bold_prefix='Nhận xét. ')

para('Cách phân tầng của dự án là hợp lý. Mockito đảm nhận phần logic nghiệp vụ và các nhánh lỗi, nơi tốc độ và khả năng cô lập quan trọng hơn tính chân thực của hạ tầng. JPA slice và MVC kiểm tra những chỗ mà mock dễ che lấp: ánh xạ entity, ràng buộc dữ liệu, cấu hình bảo mật. Nếu thay toàn bộ bằng kiểm thử không Mock, thời gian phản hồi sẽ tăng và nhiều lỗi biên khó tái hiện. Ngược lại, nếu chỉ dùng Mock, các lỗi cấu hình và truy vấn sẽ lọt qua.', bold_prefix='Đánh giá. ')

para('Hai hạn chế cần ghi nhận. Thứ nhất, phép đo login so sánh 10.000 lần với 10 lần; chuẩn hóa theo mỗi lần gọi giảm bớt khác biệt nhưng không loại trừ hoàn toàn ảnh hưởng của warm-up và tải máy. Thứ hai, H2 chỉ là môi trường thay thế, không đại diện cho MySQL production. Vì vậy, tỷ lệ 516 lần nên được xem là minh họa bậc độ lớn, không phải benchmark tuyệt đối.', bold_prefix='Giới hạn phép đo. ')

p = doc.add_paragraph()
p.paragraph_format.space_before = Pt(2)
set_font(p.add_run('Nguồn: '), 8.5, True)
set_font(p.add_run('thí nghiệm DEMO-1 đến DEMO-5 trong speed-backend/src/test/java/com/speed/delivery/demo/; thiết kế đối chứng tại mục 3.4.6 của bản thảo Chương 3; số liệu tổng hợp từ run_verify_so_sanh_mock.log và jacoco_so_sanh_mock.csv. Các con số trong bảng do tác giả đo lại ngày 08/11/2026.'), 8.5)

doc.core_properties.title = 'So sánh kiểm thử có Mock và không Mock'
doc.core_properties.subject = 'Kết quả đo lại thí nghiệm Mocking — dự án Speed Delivery'
doc.save(OUT)
print(OUT)
