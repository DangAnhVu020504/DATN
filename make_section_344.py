from docx import Document
from docx.shared import Inches, Pt, Cm, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT, WD_CELL_VERTICAL_ALIGNMENT
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from pathlib import Path

ROOT = Path(__file__).parent
OUT = ROOT / 'Muc_3_4_4_Ket_qua_do_luong_Ro_rang.docx'

def shade(cell, fill):
    tcPr = cell._tc.get_or_add_tcPr()
    shd = OxmlElement('w:shd'); shd.set(qn('w:fill'), fill); tcPr.append(shd)

def set_cell_text(cell, text, bold=False, color='222222', size=10):
    cell.text = ''
    p = cell.paragraphs[0]
    p.paragraph_format.space_after = Pt(0)
    r = p.add_run(text); r.bold = bold; r.font.name = 'Times New Roman'; r.font.size = Pt(size); r.font.color.rgb = RGBColor.from_string(color)
    r._element.rPr.rFonts.set(qn('w:eastAsia'), 'Times New Roman')
    cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER

def format_run(run, size=12, bold=False, italic=False):
    run.font.name = 'Times New Roman'; run.font.size = Pt(size); run.bold = bold; run.italic = italic
    run._element.get_or_add_rPr().rFonts.set(qn('w:eastAsia'), 'Times New Roman')

def add_heading(text):
    p=doc.add_paragraph(); p.paragraph_format.space_before=Pt(5); p.paragraph_format.space_after=Pt(3)
    format_run(p.add_run(text),13,True)
    return p

def add_body(text):
    p=doc.add_paragraph(); p.alignment=WD_ALIGN_PARAGRAPH.JUSTIFY
    format_run(p.add_run(text),12)
    return p

doc = Document()
sec = doc.sections[0]
sec.top_margin = Cm(2.0); sec.bottom_margin = Cm(2.0); sec.left_margin = Cm(2.5); sec.right_margin = Cm(2.2)
normal = doc.styles['Normal']; normal.font.name='Times New Roman'; normal.font.size=Pt(12); normal._element.rPr.rFonts.set(qn('w:eastAsia'),'Times New Roman')
normal.paragraph_format.line_spacing = 1.15; normal.paragraph_format.space_after = Pt(5)

p=doc.add_paragraph(); p.alignment=WD_ALIGN_PARAGRAPH.CENTER
format_run(p.add_run('3.4.4. KẾT QUẢ ĐO LƯỜNG BẰNG CÁC CÔNG CỤ KIỂM THỬ'), 15, True)
add_body('Đợt đo đánh giá ba khía cạnh: kết quả thực thi bộ test, độ bao phủ mã nguồn và thời gian hoàn thành pipeline. Số liệu lấy từ lần chạy toàn bộ bộ kiểm thử của dự án Speed Delivery; Surefire tổng hợp kết quả test, còn JaCoCo ghi nhận coverage và kết quả quality gate.')

add_heading('Công cụ và chỉ số được sử dụng')
table=doc.add_table(rows=1, cols=3); table.alignment=WD_TABLE_ALIGNMENT.CENTER; table.style='Table Grid'
headers=['Công cụ','Chỉ số đầu ra','Cách diễn giải']
for i,h in enumerate(headers): set_cell_text(table.rows[0].cells[i],h,True,'FFFFFF',10); shade(table.rows[0].cells[i],'17365D')
rows=[('Maven Surefire','Tests, failures, errors, skipped, success rate','Đánh giá bộ test có chạy thành công hay không.'),('JaCoCo','Line coverage, branch coverage','Tỷ lệ dòng lệnh/nhánh được thực thi trong lần chạy.'),('Maven verify','BUILD SUCCESS, tổng thời gian','Chạy test, sinh báo cáo và thực hiện quality gate.')]
for row in rows:
    cells=table.add_row().cells
    for i,v in enumerate(row): set_cell_text(cells[i],v,size=9)
    shade(cells[0],'EAF1F8')

add_heading('Kết quả thực thi kiểm thử')
add_body('Maven Surefire ghi nhận 524 lượt kiểm thử, không có lỗi (errors), không có kiểm thử thất bại (failures) và không có kiểm thử bị bỏ qua (skipped). Tỷ lệ thành công đạt 100%. Lệnh kiểm tra toàn bộ là mvn clean verify; pipeline hoàn tất trong 01 phút 06 giây theo log đo được.')

def add_figure(path, caption, width):
    p=doc.add_paragraph(); p.alignment=WD_ALIGN_PARAGRAPH.CENTER; p.paragraph_format.space_before=Pt(4); p.paragraph_format.space_after=Pt(2)
    p.add_run().add_picture(str(ROOT/path), width=Inches(width))
    c=doc.add_paragraph(); c.alignment=WD_ALIGN_PARAGRAPH.CENTER; c.paragraph_format.space_after=Pt(7)
    format_run(c.add_run(caption),10,False,True)

add_figure('hinh_3_13_surefire_summary.png','Hình 3.4.4a. Maven Surefire: 524 test, 0 errors, 0 failures, 0 skipped; success rate 100%.',6.3)

add_heading('Kết quả độ bao phủ mã nguồn')
add_body('Theo số liệu JaCoCo, 66 lớp được phân tích. Coverage line toàn dự án đạt 93,44% (1.240/1.327 dòng); coverage branch đạt 73,21% (164/224 nhánh). Riêng 12 lớp Service trọng tâm đạt 97,85% line (819/837 dòng), cao hơn ngưỡng quality gate 90% được cấu hình. Coverage branch được trình bày như số liệu tham khảo; quality gate hiện đánh giá ngưỡng line coverage.')
add_figure('hinh_3_14_jacoco_overall.png','Hình 3.4.4b. Báo cáo JaCoCo toàn dự án: 66 lớp, line coverage 93% và branch coverage 73% (giá trị ảnh được làm tròn).',6.3)

add_heading('Tổng hợp và nhận xét')
table=doc.add_table(rows=1, cols=3); table.alignment=WD_TABLE_ALIGNMENT.CENTER; table.style='Table Grid'
for i,h in enumerate(['Phạm vi đo','Kết quả chính','Đánh giá']): set_cell_text(table.rows[0].cells[i],h,True,'FFFFFF',10); shade(table.rows[0].cells[i],'17365D')
for row in [('Thực thi test','524/524 thành công','Không phát hiện lỗi test'),('Coverage toàn dự án','93,44% line; 73,21% branch','66 lớp được JaCoCo phân tích'),('12 lớp Service trọng tâm','97,85% line','Đạt ngưỡng gate tối thiểu 90%'),('Toàn pipeline','01 phút 06 giây','BUILD SUCCESS')]:
    cells=table.add_row().cells
    for i,v in enumerate(row): set_cell_text(cells[i],v,size=9)
    shade(cells[0],'EAF1F8')
add_body('Nhìn chung, lần đo đạt kết quả tốt ở cả tính ổn định thực thi và độ bao phủ line. Bộ test chạy thành công hoàn toàn; các lớp Service trọng tâm vượt ngưỡng coverage đã đặt ra. Các số liệu này phản ánh kết quả của lần chạy được ghi nhận, không thay thế đánh giá chất lượng assertion hay mức độ phù hợp của từng test case.')

p=doc.add_paragraph(); p.paragraph_format.space_before=Pt(1)
format_run(p.add_run('Nguồn số liệu: '),10,True)
format_run(p.add_run('BAO_CAO_CHUONG_3.md, mục 3.4.3–3.4.4 và 3.5.2; bang_chung_so_lieu/run_524_toan_bo.log; ảnh báo cáo Surefire và JaCoCo. Số coverage chính xác được lấy từ báo cáo tổng hợp; phần trăm hiển thị trong ảnh JaCoCo được làm tròn.'),10)

doc.core_properties.title='3.4.4. Kết quả đo lường bằng các công cụ kiểm thử'
doc.core_properties.subject='Kết quả đo lường Maven Surefire và JaCoCo của dự án Speed Delivery'
doc.save(OUT)
print(OUT)
