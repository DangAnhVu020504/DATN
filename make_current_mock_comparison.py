from docx import Document
from docx.shared import Pt, Cm, Inches, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT, WD_CELL_VERTICAL_ALIGNMENT
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from pathlib import Path

ROOT=Path(__file__).parent
OUT=ROOT/'Bang_so_sanh_Mock_khong_Mock_du_an_hien_tai.docx'

def set_font(run,size=10,bold=False,italic=False,color='222222'):
    run.font.name='Times New Roman'; run.font.size=Pt(size); run.bold=bold; run.italic=italic
    run.font.color.rgb=RGBColor.from_string(color)
    run._element.get_or_add_rPr().rFonts.set(qn('w:eastAsia'),'Times New Roman')

def shade(cell,fill):
    shd=OxmlElement('w:shd'); shd.set(qn('w:fill'),fill); cell._tc.get_or_add_tcPr().append(shd)

def set_cell(cell,text,bold=False,color='222222',size=9):
    cell.text=''; p=cell.paragraphs[0]; p.paragraph_format.space_after=Pt(0); p.paragraph_format.line_spacing=1.05
    set_font(p.add_run(text),size,bold=bold,color=color)
    cell.vertical_alignment=WD_CELL_VERTICAL_ALIGNMENT.CENTER

def add_table(headers,rows,widths):
    t=doc.add_table(rows=1,cols=len(headers)); t.style='Table Grid'; t.alignment=WD_TABLE_ALIGNMENT.CENTER
    for i,h in enumerate(headers):
        set_cell(t.rows[0].cells[i],h,True,'FFFFFF',9)
        shade(t.rows[0].cells[i],'24476B')
    for row in rows:
        cells=t.add_row().cells
        for i,value in enumerate(row): set_cell(cells[i],value,size=9)
        shade(cells[0],'EAF1F8')
    for row in t.rows:
        for i,w in enumerate(widths): row.cells[i].width=Cm(w)
    return t

def paragraph(text,size=10,bold_start=None):
    p=doc.add_paragraph(); p.alignment=WD_ALIGN_PARAGRAPH.JUSTIFY; p.paragraph_format.space_after=Pt(5); p.paragraph_format.line_spacing=1.1
    if bold_start and text.startswith(bold_start):
        set_font(p.add_run(bold_start),size,True); set_font(p.add_run(text[len(bold_start):]),size)
    else: set_font(p.add_run(text),size)
    return p

doc=Document(); sec=doc.sections[0]
sec.top_margin=Cm(1.8); sec.bottom_margin=Cm(1.8); sec.left_margin=Cm(2.1); sec.right_margin=Cm(2.1)
normal=doc.styles['Normal']; normal.font.name='Times New Roman'; normal.font.size=Pt(10); normal._element.rPr.rFonts.set(qn('w:eastAsia'),'Times New Roman')

p=doc.add_paragraph(); p.alignment=WD_ALIGN_PARAGRAPH.CENTER; p.paragraph_format.space_after=Pt(3)
set_font(p.add_run('BẢNG SO SÁNH KIỂM THỬ CÓ MOCK VÀ KHÔNG MOCK'),15,True,color='17365D')
p=doc.add_paragraph(); p.alignment=WD_ALIGN_PARAGRAPH.CENTER; p.paragraph_format.space_after=Pt(8)
set_font(p.add_run('Số liệu và phạm vi theo dự án Speed Delivery hiện tại'),11,True)

paragraph('Dự án có hai phạm vi đo khác nhau: (1) bộ unit test Mockito ở 12 lớp Service, và (2) thí nghiệm đối chứng cùng chức năng AuthServiceImpl.login giữa Mockito thuần và Spring Context + H2. Để bảo đảm so sánh đúng, bảng dưới đây tách riêng số đo toàn bộ Service và phép đối chứng login; không xem chúng là cùng một phép thử.',10)

p=doc.add_paragraph(); p.paragraph_format.space_before=Pt(3); p.paragraph_format.space_after=Pt(3)
set_font(p.add_run('Bảng 1. Đối chứng cùng chức năng đăng nhập'),12,True,color='17365D')
add_table(['Tiêu chí','Có sử dụng Mock','Không sử dụng Mock'],[
('Bộ test','MockingDemoTest — Mockito thuần','SpringContextDemoTest — @SpringBootTest + H2 in-memory'),
('Chức năng được so sánh','AuthServiceImpl.login','AuthServiceImpl.login'),
('Phép đo login','10.000 lần trong 1,711 ms; trung bình ≈ 0,171 ms (171 µs)/lần','10 lần trong 1.088 ms; trung bình ≈ 109 ms/lần'),
('Khởi động môi trường','Không khởi động Spring Context; chi phí khoảng 0 ms','Spring Context khoảng 13.173 ms'),
('Thời gian toàn lớp test','3 test khoảng 2,6 giây','2 test khoảng 13,2 giây'),
('Tỷ lệ theo thời gian trung bình/login','Trong phép đo này nhanh hơn khoảng 636 lần','Làm mốc so sánh; thời gian gồm xử lý trong Spring + H2')],[4.1,6.0,6.0])

p=doc.add_paragraph(); p.paragraph_format.space_before=Pt(6); p.paragraph_format.space_after=Pt(3)
set_font(p.add_run('Bảng 2. Kết quả bộ unit test Mockito tầng Service'),12,True,color='17365D')
add_table(['Phạm vi','Số lớp test','Số test','Tổng thời gian','Trung bình'],[
('12 lớp Service dùng Mockito', '12','180','1,877 giây','10,4 ms/test')],[4.1,2.5,2.2,3.6,3.7])
paragraph('Số liệu Bảng 2 mô tả bộ Service tổng hợp, không phải phép đối chứng trực tiếp với một bộ 180 test không Mock. Dự án không cung cấp trong số liệu hiện hành một phép đo cùng phạm vi, cùng số test để so sánh thời gian toàn bộ Service có Mock và không Mock.',9)

p=doc.add_paragraph(); p.paragraph_format.space_before=Pt(3); p.paragraph_format.space_after=Pt(3)
set_font(p.add_run('So sánh về đặc tính kiểm thử'),12,True,color='17365D')
add_table(['Tiêu chí','Có sử dụng Mock','Không sử dụng Mock trong đối chứng'],[
('Mục tiêu chính','Cô lập logic đăng nhập và dependency; thực thi nhanh, lặp lại được','Kiểm tra luồng đăng nhập khi chạy trong Spring Context và H2'),
('Phụ thuộc môi trường','Không cần Spring Context hoặc cơ sở dữ liệu cho demo Mockito thuần','Cần khởi tạo Spring Context và H2 in-memory'),
('Giá trị xác minh','Hành vi nghiệp vụ với các dependency được giả lập','Tương tác của ứng dụng trong cấu hình Spring + persistence H2'),
('Giới hạn','Không chứng minh Spring wiring hay tích hợp persistence thật','H2 không thay thế phép kiểm tra tương thích với MySQL production')],[3.5,6.3,6.3])

paragraph('Kết luận: Với thí nghiệm login hiện có, Mock giúp rút ngắn rõ rệt thời gian thực thi mỗi lần gọi và loại bỏ chi phí khởi động Spring Context. Tuy nhiên, đây là kết quả của hai cấu hình và số lần gọi cụ thể trong dự án, không phải benchmark tuyệt đối. Nên dùng unit test có Mock cho logic nghiệp vụ và bổ sung kiểm thử Spring + H2 khi cần xác nhận tích hợp.',10,bold_start='Kết luận:')

paragraph('Nguồn: BAO_CAO_CHUONG_3.md (mục 3.4.4, 3.4.6, 3.5.1); MockingDemoTest và SpringContextDemoTest; bằng chứng kiểm thử trong bang_chung_so_lieu/. Số liệu bộ Service: 12 lớp, 180 test, 1,877 giây. Thí nghiệm login: 10.000 lần có Mock và 10 lần Spring + H2.',8)

doc.core_properties.title='Bảng so sánh kiểm thử có Mock và không Mock — số liệu dự án hiện tại'
doc.core_properties.subject='Bảng số liệu đối chứng và phạm vi Mockito trong Speed Delivery'
doc.save(OUT); print(OUT)
