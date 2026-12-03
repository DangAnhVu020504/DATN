# -*- coding: utf-8 -*-
import os

from docx import Document
from docx.enum.section import WD_ORIENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml.ns import qn
from docx.shared import Cm, Pt

ROOT = r"C:\Users\ANHVU\LEARNING\DATN\DATN-Project"
FIG = os.path.join(ROOT, "experiment-results", "figures")
IMG = os.path.join(FIG, "uml_kien_truc_controller_service_repository.png")
OUT = os.path.join(ROOT, "SO_DO_KIEN_TRUC_CONTROLLER_SERVICE_REPOSITORY.docx")

doc = Document()
style = doc.styles["Normal"]
style.font.name = "Times New Roman"
style.font.size = Pt(12)
style.element.rPr.rFonts.set(qn("w:eastAsia"), "Times New Roman")

section = doc.sections[0]
section.orientation = WD_ORIENT.LANDSCAPE
section.page_width, section.page_height = section.page_height, section.page_width


def heading(text, size, space_before=6, space_after=6):
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(space_before)
    p.paragraph_format.space_after = Pt(space_after)
    r = p.add_run(text)
    r.font.name = "Times New Roman"
    r._element.get_or_add_rPr().rFonts.set(qn("w:eastAsia"), "Times New Roman")
    r.font.size = Pt(size)
    r.bold = True
    return p


heading("SƠ ĐỒ KIẾN TRÚC CONTROLLER – SERVICE – REPOSITORY", 15, 0, 2)
heading("Hệ thống Speed Delivery (Spring Boot, mô hình 3 lớp)", 12, 0, 8)

p = doc.add_paragraph()
p.alignment = WD_ALIGN_PARAGRAPH.CENTER
p.add_run().add_picture(IMG, width=Cm(16.0))

cap = doc.add_paragraph()
cap.alignment = WD_ALIGN_PARAGRAPH.CENTER
r = cap.add_run("Hình 1. Sơ đồ UML kiến trúc ba lớp Controller – Service – Repository")
r.font.name = "Times New Roman"
r._element.get_or_add_rPr().rFonts.set(qn("w:eastAsia"), "Times New Roman")
r.font.size = Pt(11)
r.italic = True
cap.paragraph_format.space_after = Pt(10)

note = doc.add_paragraph()
note.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
r = note.add_run(
    "Chú thích: các khối chữ nhật là lớp Controller tiếp nhận yêu cầu REST; các hình chữ nhật "
    "nét đứt biểu diễn interface ở tầng Service (nghiệp vụ) và tầng Repository (Spring Data JPA). "
    "Mũi tên liền thể hiện quan hệ Controller ủy nhiệm cho Service; mũi tên nét đứt thể hiện "
    "Service truy cập dữ liệu qua Repository. Tầng Repository ánh xạ xuống các thực thể JPA trong "
    "package entity."
)
r.font.name = "Times New Roman"
r._element.get_or_add_rPr().rFonts.set(qn("w:eastAsia"), "Times New Roman")
r.font.size = Pt(11)

doc.save(OUT)
print("saved", OUT)
