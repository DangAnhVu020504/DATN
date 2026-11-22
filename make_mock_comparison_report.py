from docx import Document
from docx.shared import Inches, Pt, Cm, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT, WD_CELL_VERTICAL_ALIGNMENT
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from pathlib import Path

ROOT=Path(__file__).parent
OUT=ROOT/'Bao_cao_So_sanh_Kiem_thu_Co_va_Khong_Mock.docx'

def font(run,size=11,bold=False,italic=False,color='222222'):
    run.font.name='Times New Roman'; run.font.size=Pt(size); run.bold=bold; run.italic=italic
    run.font.color.rgb=RGBColor.from_string(color)
    run._element.get_or_add_rPr().rFonts.set(qn('w:eastAsia'),'Times New Roman')

def shade(cell,fill):
    pr=cell._tc.get_or_add_tcPr(); s=OxmlElement('w:shd'); s.set(qn('w:fill'),fill); pr.append(s)

def cell_text(cell,text,bold=False,color='222222',size=9):
    cell.text=''; p=cell.paragraphs[0]; p.paragraph_format.space_after=Pt(0)
    font(p.add_run(text),size,bold,color=color); cell.vertical_alignment=WD_CELL_VERTICAL_ALIGNMENT.CENTER

def body(text):
    p=doc.add_paragraph(); p.alignment=WD_ALIGN_PARAGRAPH.JUSTIFY
    p.paragraph_format.space_after=Pt(5); p.paragraph_format.line_spacing=1.15
    font(p.add_run(text),11)
    return p

def heading(text,level=1):
    p=doc.add_paragraph(); p.paragraph_format.space_before=Pt(8 if level==1 else 5); p.paragraph_format.space_after=Pt(3)
    font(p.add_run(text),13 if level==1 else 11.5,True,color='17365D')
    return p

def table(headers,rows,widths=None):
    t=doc.add_table(rows=1,cols=len(headers)); t.style='Table Grid'; t.alignment=WD_TABLE_ALIGNMENT.CENTER
    for i,h in enumerate(headers): cell_text(t.rows[0].cells[i],h,True,'FFFFFF',9); shade(t.rows[0].cells[i],'17365D')
    for row in rows:
        cs=t.add_row().cells
        for i,v in enumerate(row): cell_text(cs[i],v,size=9)
        shade(cs[0],'EAF1F8')
    if widths:
        for row in t.rows:
            for i,w in enumerate(widths): row.cells[i].width=Cm(w)
    return t

doc=Document(); sec=doc.sections[0]
sec.top_margin=Cm(1.8); sec.bottom_margin=Cm(1.8); sec.left_margin=Cm(2.3); sec.right_margin=Cm(2.1)
normal=doc.styles['Normal']; normal.font.name='Times New Roman'; normal.font.size=Pt(11); normal._element.rPr.rFonts.set(qn('w:eastAsia'),'Times New Roman')

p=doc.add_paragraph(); p.alignment=WD_ALIGN_PARAGRAPH.CENTER; p.paragraph_format.space_after=Pt(3)
font(p.add_run('BÁO CÁO SO SÁNH KIỂM THỬ'),16,True,color='17365D')
p=doc.add_paragraph(); p.alignment=WD_ALIGN_PARAGRAPH.CENTER; p.paragraph_format.space_after=Pt(10)
font(p.add_run('CÓ SỬ DỤNG MOCK VÀ KHÔNG SỬ DỤNG MOCK TRONG DỰ ÁN SPEED DELIVERY'),12,True)

heading('1. Mục tiêu và phạm vi')
body('Báo cáo so sánh hai cách kiểm thử cùng một luồng nghiệp vụ đăng nhập AuthServiceImpl.login trong dự án Speed Delivery. Mục tiêu là làm rõ khác biệt về tốc độ thực thi, chi phí khởi động, mức độ cô lập và loại bằng chứng mà mỗi cách kiểm thử cung cấp. Số liệu được trích từ thí nghiệm đối chứng trong mục 3.4.6 của báo cáo Chương 3 và các tệp bằng chứng đi kèm dự án.')

heading('2. Thiết kế thí nghiệm')
table(['Tiêu chí','Có sử dụng Mock','Không sử dụng Mock'],[
('Bài kiểm thử','MockingDemoTest','SpringContextDemoTest'),
('Cách chạy','Mockito thuần; gọi logic đăng nhập với dependency được giả lập','Spring Boot @SpringBootTest và cơ sở dữ liệu H2 in-memory'),
('Phụ thuộc hạ tầng','Không khởi động Spring Context hoặc cơ sở dữ liệu','Khởi động Spring Context; dùng H2'),
('Đo lường login','Lặp 10.000 lần login','Thực hiện 10 lần đăng nhập thật qua ngữ cảnh Spring + H2'),
('Thời gian lớp test','3 test: khoảng 2,6 giây','2 test: khoảng 13,2 giây')],[3.4,6.1,6.1])
body('Hai cấu hình không có cùng số lần gọi: phép đo có Mock lặp 10.000 lần, trong khi phép đo không Mock thực hiện 10 lần và bao gồm chi phí khởi động Spring. Vì vậy, so sánh theo thời gian mỗi lần login chỉ mang tính tham khảo trong điều kiện thí nghiệm này; thời gian cả lớp thể hiện thêm chi phí của từng cấu hình.')

heading('3. Kết quả định lượng')
table(['Chỉ số','Có Mock','Không Mock (Spring + H2)','Diễn giải'],[
('Số lần login trong phép đo','10.000','10','Quy mô mẫu không đồng nhất'),
('Thời gian các lần login','1,711 ms tổng','1.088 ms tổng','Theo số liệu ghi nhận trong báo cáo'),
('Thời gian trung bình/login','0,171 ms (171 µs)','khoảng 109 ms','Mock nhanh hơn khoảng 636 lần trong phép đo'),
('Chi phí khởi động Spring','Xấp xỉ 0 ms','13.173 ms','Mock không cần dựng Spring Context'),
('Thời gian cả lớp test','khoảng 2,6 giây (3 test)','khoảng 13,2 giây (2 test)','Bao gồm setup và chạy các test trong lớp')],[3.4,3.4,4.0,4.8])

heading('4. Phân tích so sánh')
heading('4.1. Tốc độ và chi phí khởi động',2)
body('Trong lần đo này, thời gian trung bình cho một login với Mock là khoảng 0,171 ms; cấu hình Spring + H2 ghi nhận khoảng 109 ms/login. Tỷ lệ tính từ hai giá trị là xấp xỉ 636 lần. Báo cáo dự án cũng ghi nhận tỷ lệ dao động 223–636 lần giữa các lần đo do tải máy. Chênh lệch lớn chủ yếu phản ánh việc cấu hình không Mock phải khởi động và vận hành thêm Spring Context cùng lớp lưu trữ H2; đây không phải phép đo hiệu năng production của ứng dụng.')
heading('4.2. Mức độ cô lập và loại lỗi phát hiện',2)
body('Mock thay thế dependency tại ranh giới của AuthServiceImpl, nhờ đó tập trung xác minh nhánh xử lý nghiệp vụ nhanh và lặp lại ổn định. Cách này phù hợp cho unit test nhưng không xác nhận tích hợp thực tế với Spring wiring hay cơ sở dữ liệu. Ngược lại, Spring Context + H2 kiểm tra thêm việc cấu hình ứng dụng và tương tác với persistence trong phạm vi môi trường thử nghiệm, nhưng thời gian chạy và phạm vi phụ thuộc lớn hơn.')
heading('4.3. Tác dụng phụ và tính lặp lại',2)
body('Trong các bài kiểm thử dùng Mock, dịch vụ ngoài như email, SMS, OTP và thanh toán được thay thế hoặc mô phỏng, tránh gửi thông báo hay thực hiện giao dịch thật. H2 là cơ sở dữ liệu trong bộ nhớ dùng cho kiểm thử tích hợp, không phải cơ sở dữ liệu MySQL production. Mỗi lựa chọn phục vụ mục tiêu khác nhau và không nên xem là thay thế hoàn toàn cho lựa chọn còn lại.')

heading('5. Ưu điểm, hạn chế và phạm vi áp dụng')
table(['Phương pháp','Ưu điểm','Hạn chế','Nên sử dụng khi'],[
('Có Mock','Nhanh; cô lập logic; không cần Spring/DB; dependency ngoài không tạo tác dụng phụ','Không chứng minh wiring, truy vấn hoặc tích hợp thật hoạt động','Kiểm tra quy tắc nghiệp vụ và nhánh xử lý trong tầng Service'),
('Không Mock (Spring + H2)','Kiểm tra tương tác giữa nhiều thành phần trong Spring và persistence H2','Khởi động chậm hơn; phụ thuộc context và cấu hình; không tương đương MySQL production','Kiểm tra tích hợp cần Spring/JPA/DB trong phạm vi môi trường kiểm thử')],[3.0,4.4,4.5,4.0])

heading('6. Kết luận')
body('Thí nghiệm của dự án cho thấy kiểm thử có Mock phù hợp để kiểm tra nhanh logic đăng nhập: 10.000 lần gọi mất 1,711 ms, tương đương khoảng 0,171 ms/lần; lớp Mock chạy khoảng 2,6 giây. Kiểm thử Spring + H2 bao phủ thêm khởi tạo ứng dụng và tích hợp persistence, nhưng lớp test mất khoảng 13,2 giây, trong đó riêng khởi động Spring Context khoảng 13.173 ms. Tỷ lệ khoảng 636 lần nhanh hơn là kết quả của thí nghiệm cụ thể, không nên khái quát thành tỷ lệ hiệu năng chung cho mọi chức năng.')
body('Khuyến nghị áp dụng cả hai phương pháp theo tầng: ưu tiên unit test có Mock cho logic nghiệp vụ cần chạy thường xuyên; bổ sung số lượng phù hợp các kiểm thử tích hợp Spring + H2 để xác nhận cấu hình và tương tác persistence. Cách phối hợp này cân bằng tốc độ phản hồi và mức độ xác minh hệ thống.')

heading('Nguồn số liệu')
body('BAO_CAO_CHUONG_3.md, mục 3.4.6 và 3.5.1; BAO_CAO_DO_AN_TOT_NGHIEP.md, mục đối chứng CÓ/KHÔNG Mock; bộ kiểm thử demo tại speed-backend/src/test/java/com/speed/delivery/demo/ (MockingDemoTest và SpringContextDemoTest); bằng chứng chạy trong bang_chung_so_lieu/.')

doc.core_properties.title='Báo cáo so sánh kiểm thử có Mock và không Mock'
doc.core_properties.subject='Thí nghiệm đối chứng Mocking trong dự án Speed Delivery'
doc.save(OUT)
print(OUT)
