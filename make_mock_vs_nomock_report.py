from docx import Document
from docx.shared import Pt, Cm
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT, WD_CELL_VERTICAL_ALIGNMENT
from docx.oxml.ns import qn
from pathlib import Path

OUT = Path(__file__).parent / 'Bao_cao_So_sanh_Mock_va_Khong_Mock.docx'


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
    p.alignment = WD_ALIGN_PARAGRAPH.LEFT
    set_font(p.add_run(text), size, bold)
    cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER


def para(text, size=10, bold=False, align=WD_ALIGN_PARAGRAPH.JUSTIFY, space_after=5):
    p = doc.add_paragraph()
    p.alignment = align
    p.paragraph_format.space_after = Pt(space_after)
    p.paragraph_format.line_spacing = 1.12
    set_font(p.add_run(text), size, bold)
    return p


def bullet(text, size=10):
    p = doc.add_paragraph(style='List Bullet')
    p.paragraph_format.space_after = Pt(2)
    p.paragraph_format.line_spacing = 1.1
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
set_font(p.add_run('BÁO CÁO SO SÁNH KIỂM THỬ'), 15, True)

p = doc.add_paragraph()
p.alignment = WD_ALIGN_PARAGRAPH.CENTER
p.paragraph_format.space_after = Pt(2)
set_font(p.add_run('CÓ SỬ DỤNG MOCK VÀ KHÔNG SỬ DỤNG MOCK'), 12, True)

p = doc.add_paragraph()
p.alignment = WD_ALIGN_PARAGRAPH.CENTER
p.paragraph_format.space_after = Pt(10)
set_font(p.add_run('Dự án Speed Delivery — số liệu đo ngày 08/11/2026'), 10, italic=True)

para('Báo cáo trình bày kết quả so sánh giữa kiểm thử có sử dụng Mock và kiểm thử không sử dụng Mock trong dự án Speed Delivery. Số liệu dưới đây được đo lại trên máy hiện tại bằng chính bộ kiểm thử của dự án, không dùng số liệu lịch sử. Phần thời gian thực thi so sánh trên cùng chức năng AuthServiceImpl.login để bảo đảm hai cột cùng đối tượng; các chỉ số toàn dự án được ghi rõ phạm vi.')

para('Thiết lập đo: JDK 21.0.10 (Oracle), Apache Maven 3.9.16, Windows 11. Ba lệnh được chạy trong thư mục speed-backend:', 10, space_after=2)
bullet('mvn -Dtest=MockingDemoTest test  → log: bang_chung_so_lieu/run_demo_mock_moi.log')
bullet('mvn -Dtest=SpringContextDemoTest test  → log: bang_chung_so_lieu/run_demo_spring_moi.log')
bullet('mvn clean verify  → log: bang_chung_so_lieu/run_verify_so_sanh_mock.log; JaCoCo: bang_chung_so_lieu/jacoco_so_sanh_mock.csv')

para('Kết quả tổng của lần chạy mvn clean verify: 524/524 test thành công, 0 failure, 0 error, 0 skipped; BUILD SUCCESS; tổng thời gian 01:17 phút; jacoco:check đạt toàn bộ ngưỡng. Độ bao phủ toàn dự án: 93,44% line (1.240/1.327 dòng) và 73,21% branch (164/224 nhánh) trên 66 lớp.', 10)

p = doc.add_paragraph()
p.paragraph_format.space_before = Pt(4)
p.paragraph_format.space_after = Pt(4)
set_font(p.add_run('Bảng so sánh kiểm thử có Mock và không Mock'), 11, True)

table = doc.add_table(rows=1, cols=3)
table.style = 'Table Grid'
table.alignment = WD_TABLE_ALIGNMENT.CENTER
table.autofit = False

headers = ['Tiêu chí đánh giá', 'Kiểm thử có sử dụng Mock', 'Kiểm thử không sử dụng Mock (Spring Context / H2)']
for i, header in enumerate(headers):
    set_cell(table.rows[0].cells[i], header, True, 9)

rows = [
    (
        'Đối tượng áp dụng trong thực nghiệm',
        'Mockito được dùng cho 180 unit test của 12 lớp Service (Auth, Order, Wallet, Voucher, Customer, Driver, Admin, Notification, Review, Pricing, Distance, Payment). Ngoài ra, controller test dùng mock service và JwtAuthenticationFilter test dùng mock dependency; toàn dự án hiện có 524 test.',
        'Có 81 test JPA slice dùng @DataJpaTest + H2 trên 16 repository (repository thật, không mock) và 2 test SpringContextDemoTest chạy AuthServiceImpl.login trong Spring Boot + H2. Dự án chưa có bộ không Mock thay thế toàn bộ 524 test.'
    ),
    (
        'Thời gian thực thi trung bình',
        '12 lớp Service: 180 test trong 4,430 giây, trung bình 24,6 ms/test. Phép đo login (MockingDemoTest, DEMO-1): 10.000 lần trong 2.268 ms, tương đương 226,8 µs/lần (0,2268 ms/lần); lớp demo 3 test chạy 3,27 giây.',
        '81 test JPA slice: 3,922 giây, trung bình 48,4 ms/test. Phép đo login (SpringContextDemoTest, DEMO-5): 10 lần trong 1.171 ms, tương đương 117,1 ms/lần; khởi động Spring Context 15.482 ms; lớp demo 2 test chạy 15,56 giây.'
    ),
    (
        'Mức độ phụ thuộc môi trường',
        'Unit test Mockito không cần Spring Context, cơ sở dữ liệu hay mạng; dependency được giả lập tại ranh giới. Cùng một lần chạy 524 test chỉ cần JVM và các thư viện test, trong đó 5 test demo được tách riêng khi đo.',
        'Phép đối chứng login bắt buộc nạp toàn bộ Spring Context và H2 in-memory; thời gian khởi động 15.482 ms. H2 không phải MySQL production, nên kết quả không thay thế kiểm thử tương thích với hệ quản trị thật.'
    ),
    (
        'Khả năng mô phỏng nhánh lỗi và biên',
        'Có thể quy định dependency trả dữ liệu hoặc ném ngoại lệ cho từng kịch bản. DEMO-2 stub AuthenticationManager ném DataAccessResourceFailureException (mô phỏng "DB sập") và kiểm chứng fail-fast: các bước phía sau không được gọi. Có thể tạo nhánh biên mà không cần dựng hạ tầng lỗi thật.',
        'Chỉ kiểm tra được lỗi/biên trong môi trường Spring + H2 đã dựng; muốn mô phỏng sự cố hạ tầng như DB sập phải thay đổi cấu hình hoặc dựng môi trường lỗi. Trong phép đo hiện có không có bài tương đương DEMO-2.'
    ),
    (
        'Khả năng kiểm chứng tương tác',
        'Mockito verify/ArgumentCaptor xác minh được lời gọi, số lần gọi và đối số. DEMO-1 kiểm chứng authenticate và findByEmail được gọi 10.001 lần; DEMO-3 kiểm chứng email/OTP không bị gọi và audit log được gọi đúng 1 lần.',
        'Kiểm chứng được kết quả và trạng thái thật trong Spring + H2 (ví dụ token trả về hợp lệ), nhưng không trực tiếp chứng minh số lần gọi/đối số của từng dependency. Muốn kiểm chứng tương tác phải thêm spy hoặc bean ghi nhận, tức quay lại kỹ thuật mock/spy.'
    ),
    (
        'Giới hạn và chi phí bảo trì',
        'Không xác minh cấu hình Spring, truy vấn JPA/SQL hoặc tương thích MySQL; mock phải cập nhật khi hợp đồng dependency thay đổi. Dự án bù đắp bằng 81 test JPA slice, controller MVC và các test trực tiếp khác. Chi phí chạy thấp: 180 test Service chỉ 4,430 giây.',
        'Chi phí khởi tạo cao: 15.482 ms cho Spring Context, lớn hơn toàn bộ 4,430 giây của 180 unit test Service. Phải seed dữ liệu thủ công; thời gian chạy tăng khi số test/ngữ cảnh tăng; vẫn có khoảng cách với MySQL production. Chưa có số đo toàn bộ dự án ở cấu hình không Mock.'
    ),
]

for row in rows:
    cells = table.add_row().cells
    for i, value in enumerate(row):
        set_cell(cells[i], value, size=9)

widths = [Cm(3.4), Cm(6.9), Cm(6.9)]
for row in table.rows:
    for i, width in enumerate(widths):
        row.cells[i].width = width

doc.add_paragraph()

p = doc.add_paragraph()
p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
p.paragraph_format.space_after = Pt(4)
set_font(p.add_run('Nhận xét kết quả đo: '), 10, True)
set_font(p.add_run('Trong lần đo ngày 08/11/2026, login có Mock nhanh hơn khoảng 516 lần so với login chạy Spring + H2 (117,1 ms so với 0,2268 ms mỗi lần). Tỷ lệ này chỉ đúng cho thí nghiệm hiện tại và thay đổi theo tải máy; lần đo trước ghi nhận khoảng 636 lần. Chi phí khởi động Spring Context (15,48 giây) đã lớn hơn tổng thời gian 180 unit test Service (4,43 giây).'), 10)

p = doc.add_paragraph()
p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
p.paragraph_format.space_after = Pt(4)
set_font(p.add_run('Kết luận và khuyến nghị: '), 10, True)
set_font(p.add_run('Kiểm thử có Mock phù hợp để kiểm tra nhanh logic nghiệp vụ, nhánh lỗi và tương tác giữa các thành phần. Kiểm thử không Mock với Spring + H2 phù hợp để xác nhận cấu hình và tích hợp persistence, nhưng chi phí chạy cao hơn rõ rệt. Dự án nên duy trì unit test Mockito làm lớp kiểm thử chính và bổ sung có chọn lọc test Spring + H2 cho các luồng tích hợp quan trọng.'), 10)

p = doc.add_paragraph()
p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
p.paragraph_format.space_before = Pt(3)
set_font(p.add_run('Ghi chú phạm vi: '), 9, True)
set_font(p.add_run('Các chỉ số 226,8 µs/login và 117,1 ms/login thuộc cùng chức năng AuthServiceImpl.login nhưng khác cấu hình chạy; không đại diện cho toàn bộ 524 test. Số liệu toàn dự án (524/524 PASS, 01:17 phút, coverage 93,44% line) đến từ lần chạy mvn clean verify cùng ngày. Tệp bằng chứng: bang_chung_so_lieu/run_demo_mock_moi.log, run_demo_spring_moi.log, run_verify_so_sanh_mock.log, jacoco_so_sanh_mock.csv.'), 9)

doc.core_properties.title = 'Báo cáo so sánh kiểm thử có Mock và không Mock'
doc.core_properties.subject = 'Kết quả đo lại thí nghiệm Mocking — dự án Speed Delivery'
doc.save(OUT)
print(OUT)
