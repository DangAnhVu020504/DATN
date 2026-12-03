# -*- coding: utf-8 -*-
"""Build a standalone .docx that compares 50 tests using Mockito with 50 tests
that do NOT use Mockito.

Each listed case is a real test method from the Speed Delivery test suite.  The
scenario text is the test's own @DisplayName and the time is the per-test wall
time measured by Surefire (run-10).  The document does NOT print the whole-system
test count; it only compares the two 50-test groups.

Data sources:
  * experiment-results/raw/suite/run-10-surefire/*.xml  (per-test time)
  * speed-backend/src/test/java/**                      (@DisplayName)
"""
import glob
import os
import re
import xml.etree.ElementTree as ET

from docx import Document
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
SUITE = os.path.join(ROOT, "experiment-results", "raw", "suite", "run-10-surefire")
SRC = os.path.join(ROOT, "speed-backend", "src", "test", "java")
OUT = os.path.join(ROOT, "BANG_DOI_CHUNG_50_MOCK_VA_50_KHONG_MOCK.docx")

# ---------------------------------------------------------------------------
# 50 tests that use Mockito (MockitoExtension + BDDMockito), from 12 service classes
# ---------------------------------------------------------------------------
MOCK_SELECT = [
    ("AuthServiceImplTest", "register_Success"),
    ("AuthServiceImplTest", "register_DuplicateEmail"),
    ("AuthServiceImplTest", "login_Success"),
    ("AuthServiceImplTest", "login_WrongPassword"),
    ("AuthServiceImplTest", "refresh_Success"),
    ("AuthServiceImplTest", "logout_NoToken"),
    ("AuthServiceImplTest", "changePassword_Success"),
    ("AuthServiceImplTest", "forgotPassword_Success"),
    ("OrderServiceImplTest", "createOrder_Success"),
    ("OrderServiceImplTest", "createOrder_CustomerNotFound"),
    ("OrderServiceImplTest", "createOrder_WithVoucher"),
    ("OrderServiceImplTest", "createOrder_VerifyOrderSaved"),
    ("OrderServiceImplTest", "cancelOrder_AlreadyDelivered"),
    ("OrderServiceImplTest", "getCustomerOrders_WithPagination"),
    ("OrderServiceImplTest", "assignDriver_Success"),
    ("VoucherServiceImplTest", "validate_Success"),
    ("VoucherServiceImplTest", "validate_Expired"),
    ("VoucherServiceImplTest", "validate_BelowMinOrder"),
    ("VoucherServiceImplTest", "validate_UsageLimitReached"),
    ("VoucherServiceImplTest", "validate_NotFound"),
    ("VoucherServiceImplTest", "apply_Percentage_MaxDiscount"),
    ("DriverServiceImplTest", "toggleAvailability_SetOnline"),
    ("DriverServiceImplTest", "acceptOrder_Success"),
    ("DriverServiceImplTest", "acceptOrder_DriverUnavailable"),
    ("DriverServiceImplTest", "getEarnings_Success"),
    ("DriverServiceImplTest", "completeDelivery_WrongStatus"),
    ("DriverServiceImplTest", "rejectOrder_Success"),
    ("WalletServiceImplTest", "getWallet_Success"),
    ("WalletServiceImplTest", "addEarning_Success"),
    ("WalletServiceImplTest", "withdraw_InsufficientBalance"),
    ("WalletServiceImplTest", "withdraw_NonPositiveAmount"),
    ("WalletServiceImplTest", "getTransactions_Success"),
    ("CustomerServiceImplTest", "getProfile_NotFound"),
    ("CustomerServiceImplTest", "updateProfile_FullName"),
    ("CustomerServiceImplTest", "updateProfile_DuplicatePhone"),
    ("CustomerServiceImplTest", "addAddress_SetDefault_ResetsOldDefaults"),
    ("CustomerServiceImplTest", "updateAddress_WrongCustomer"),
    ("PaymentServiceImplTest", "processPayment_Cash_Success"),
    ("PaymentServiceImplTest", "processPayment_BankTransfer_Success"),
    ("PaymentServiceImplTest", "processPayment_NullAmount"),
    ("PaymentServiceImplTest", "refundPayment_NotFound"),
    ("AdminServiceImplTest", "getUserById_Success"),
    ("AdminServiceImplTest", "getDashboardStats_NullRevenue"),
    ("AdminServiceImplTest", "toggleUserActive_NotFound"),
    ("NotificationServiceImplTest", "sendNotification_Success"),
    ("NotificationServiceImplTest", "markAsRead_NotFound"),
    ("NotificationServiceImplTest", "deleteNotification_NotFound"),
    ("ReviewServiceImplTest", "createReview_Success"),
    ("ReviewServiceImplTest", "createReview_InvalidRating"),
    ("ReviewServiceImplTest", "createReview_AlreadyReviewed"),
]

# ---------------------------------------------------------------------------
# 50 tests that do NOT use Mockito: pure-logic services, DTO, entity, exception,
# config, security-provider and JPA slice (real H2, no mocks)
# ---------------------------------------------------------------------------
NOMOCK_SELECT = [
    ("PricingServiceImplTest", "calculateBasePrice"),
    ("PricingServiceImplTest", "distancePrice_OneKm"),
    ("PricingServiceImplTest", "weightSurcharge_ExactThreshold"),
    ("PricingServiceImplTest", "totalPrice_HeavyOrder"),
    ("DistanceServiceImplTest", "samePoint_ZeroDistance"),
    ("DistanceServiceImplTest", "hcm_District1To3"),
    ("DistanceServiceImplTest", "estimateTime_Zero"),
    ("RequestValidationTest", "register_Valid"),
    ("RequestValidationTest", "register_BlankEmail"),
    ("RequestValidationTest", "login_Valid"),
    ("RequestValidationTest", "login_BlankPassword"),
    ("RequestValidationTest", "createOrder_Valid"),
    ("RequestValidationTest", "createOrder_BlankPickupAddress"),
    ("RequestValidationTest", "updateProfile_BoundaryFullNameIsValid"),
    ("RequestValidationTest", "voucher_Valid"),
    ("RequestValidationTest", "voucher_NullStartDate"),
    ("RequestValidationTest", "address_Valid"),
    ("RequestDeserializationTest", "createOrder_ParsesIsoDateAndDecimal"),
    ("RequestDeserializationTest", "createOrder_MissingScheduledTimeIsNull"),
    ("RequestDeserializationTest", "createOrder_InvalidScheduledTimeThrows"),
    ("ApiResponseTest", "successWithData"),
    ("ApiResponseTest", "successWithMessageOnly"),
    ("ApiResponseTest", "nullFieldsAreOmitted"),
    ("ResponseSerializationTest", "order_RoundTrip"),
    ("ResponseSerializationTest", "jwt_RoundTrip"),
    ("ResponseSerializationTest", "user_RoundTrip"),
    ("EntityDefaultsAndLifecycleTest", "order_DefaultsAndCallbacks"),
    ("EntityDefaultsAndLifecycleTest", "voucher_DefaultsAndCallbacks"),
    ("EntityDefaultsAndLifecycleTest", "wallet_DefaultsAndCallbacks"),
    ("EntityDefaultsAndLifecycleTest", "payment_DefaultsAndCallbacks"),
    ("EntityDefaultsAndLifecycleTest", "user_DefaultsAndCallbacks"),
    ("EntityDefaultsAndLifecycleTest", "refreshToken_DefaultsAndCallback"),
    ("DomainExceptionTest", "resourceNotFound_MessageAndStatus"),
    ("DomainExceptionTest", "duplicateResource_MessageAndStatus"),
    ("DomainExceptionTest", "voucherExpired_MessageAndNoStatus"),
    ("GlobalExceptionHandlerTest", "resourceNotFound_Returns404"),
    ("GlobalExceptionHandlerTest", "duplicateResource_Returns409"),
    ("GlobalExceptionHandlerTest", "validationErrors_ReturnsFieldMap"),
    ("GlobalExceptionHandlerTest", "genericException_ReturnsFixedMessage"),
    ("SwaggerConfigTest", "openAPI_InfoIsCorrect"),
    ("SwaggerConfigTest", "openAPI_BearerSecurityScheme"),
    ("JwtTokenProviderTest", "generateAccessToken_FromEmail"),
    ("JwtTokenProviderTest", "generateRefreshToken"),
    ("JwtTokenProviderTest", "validateToken_Valid"),
    ("JwtTokenProviderTest", "validateToken_Invalid"),
    ("UserRepositoryTest", "findByEmail_Found"),
    ("OrderRepositoryTest", "findByOrderCode_Found"),
    ("VoucherRepositoryTest", "findByCode_Found"),
    ("ReviewRepositoryTest", "calculateAverageRatingByDriverId_Average"),
    ("WalletRepositoryTest", "duplicateDriver_Throws"),
]


def parse_times():
    times = {}
    for f in glob.glob(os.path.join(SUITE, "TEST-*.xml")):
        root = ET.parse(f).getroot()
        for tc in root.iter("testcase"):
            cn = tc.attrib.get("classname", "")
            top = cn.split("$")[0].split(".")[-1]
            times[(top, tc.attrib.get("name", ""))] = float(tc.attrib.get("time", 0.0))
    return times


def parse_display_names():
    names = {}
    for path in glob.glob(os.path.join(SRC, "**", "*.java"), recursive=True):
        cls = os.path.splitext(os.path.basename(path))[0]
        text = open(path, encoding="utf-8").read()
        per_class = {}
        for m in re.finditer(r'@DisplayName\(\s*"([^"]*)"\s*\)', text):
            seg = text[m.end():m.end() + 800]
            vm = re.search(r"void\s+(\w+)\s*\(", seg)
            if not vm:
                continue
            between = seg[:vm.start()]
            if "{" in between or "}" in between or "class " in between:
                continue
            per_class.setdefault(vm.group(1), m.group(1))
        names[cls] = per_class
    return names


def fmt_sec(x):
    return f"{x:.3f}".replace(".", ",")


def compute(selection, times, names):
    rows = []
    for cls, method in selection:
        t = times.get((cls, method))
        dn = names.get(cls, {}).get(method, method)
        rows.append((cls, method, dn, t))
    total = sum(r[3] for r in rows if r[3] is not None)
    classes = len({r[0] for r in rows})
    return rows, total, classes


# --- docx helpers ----------------------------------------------------------
def set_cell(cell, text, bold=False, size=10.5, align=None, shade=None):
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
    if shade:
        tc_pr = cell._tc.get_or_add_tcPr()
        shd = OxmlElement("w:shd")
        shd.set(qn("w:fill"), shade)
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


def add_heading(doc, text, size, space_before=8, space_after=4):
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.LEFT
    p.paragraph_format.space_before = Pt(space_before)
    p.paragraph_format.space_after = Pt(space_after)
    run = p.add_run(text)
    run.font.name = "Times New Roman"
    run._element.get_or_add_rPr().rFonts.set(qn("w:eastAsia"), "Times New Roman")
    run.font.size = Pt(size)
    run.bold = True
    return p


def add_para(doc, text, size=11, italic=False, align=None):
    p = doc.add_paragraph()
    if align is not None:
        p.alignment = align
    p.paragraph_format.space_before = Pt(0)
    p.paragraph_format.space_after = Pt(2)
    run = p.add_run(text)
    run.font.name = "Times New Roman"
    run._element.get_or_add_rPr().rFonts.set(qn("w:eastAsia"), "Times New Roman")
    run.font.size = Pt(size)
    run.italic = italic
    return p


def catalog_table(doc, rows, prefix):
    header = ["STT", "Mã", "Lớp kiểm thử", "Kịch bản (theo @DisplayName)", "Thời gian (s)"]
    t = doc.add_table(rows=len(rows) + 1, cols=len(header))
    ensure_table_borders(t)
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    widths = [Cm(0.9), Cm(1.3), Cm(3.6), Cm(9.0), Cm(1.9)]
    for j, h in enumerate(header):
        set_cell(t.rows[0].cells[j], h, bold=True, size=10, align=WD_ALIGN_PARAGRAPH.CENTER, shade="D9E2F3")
    for i, (cls, method, dn, tm) in enumerate(rows, start=1):
        cells = t.rows[i].cells
        for j in range(len(header)):
            cells[j].width = widths[j]
        set_cell(cells[0], str(i), size=9.5, align=WD_ALIGN_PARAGRAPH.CENTER)
        set_cell(cells[1], f"{prefix}{i:02d}", size=9.5, align=WD_ALIGN_PARAGRAPH.CENTER)
        set_cell(cells[2], cls, size=9.5)
        set_cell(cells[3], dn, size=9.5)
        set_cell(cells[4], fmt_sec(tm) if tm is not None else "-", size=9.5, align=WD_ALIGN_PARAGRAPH.CENTER)
    return t


def main():
    times = parse_times()
    names = parse_display_names()
    mock_rows, mock_total, mock_classes = compute(MOCK_SELECT, times, names)
    nomock_rows, nomock_total, nomock_classes = compute(NOMOCK_SELECT, times, names)

    doc = Document()
    style = doc.styles["Normal"]
    style.font.name = "Times New Roman"
    style.font.size = Pt(12)
    style.element.rPr.rFonts.set(qn("w:eastAsia"), "Times New Roman")

    add_para(
        doc,
        "ĐỐI CHỨNG: 50 TEST DÙNG MOCK VÀ 50 TEST KHÔNG DÙNG MOCK",
        15,
        align=WD_ALIGN_PARAGRAPH.CENTER,
    )
    add_para(
        doc,
        "Số liệu đo từ báo cáo Surefire (run-10) trên đúng phiên bản mã nguồn Git 08bc115 (nhánh version2). "
        "Kịch bản lấy theo @DisplayName của từng test trong mã nguồn; thời gian là thời gian chạy thực tế của "
        "test đó (đơn vị giây).",
        10.5,
        italic=True,
        align=WD_ALIGN_PARAGRAPH.CENTER,
    )

    add_heading(doc, "1. Bảng đối chứng hai nhóm 50 test", 13)
    summary_header = ["Nhóm", "Số lớp", "Số test", "Tổng thời gian (s)", "Trung bình mỗi test (ms)", "Nguồn"]
    st = doc.add_table(rows=3, cols=len(summary_header))
    ensure_table_borders(st)
    st.alignment = WD_TABLE_ALIGNMENT.CENTER
    sw = [Cm(4.8), Cm(1.5), Cm(1.5), Cm(2.8), Cm(3.4), Cm(2.7)]
    for j, h in enumerate(summary_header):
        set_cell(st.rows[0].cells[j], h, bold=True, size=10, align=WD_ALIGN_PARAGRAPH.CENTER, shade="D9E2F3")
    rows = [
        ("50 test dùng Mock (Mockito)", mock_classes, 50, mock_total, "Surefire run-10"),
        ("50 test không dùng Mock", nomock_classes, 50, nomock_total, "Surefire run-10"),
    ]
    for i, (label, ncls, ntest, tot, src) in enumerate(rows, start=1):
        cells = st.rows[i].cells
        for j in range(len(summary_header)):
            cells[j].width = sw[j]
        set_cell(cells[0], label, size=10)
        set_cell(cells[1], str(ncls), size=10, align=WD_ALIGN_PARAGRAPH.CENTER)
        set_cell(cells[2], str(ntest), size=10, align=WD_ALIGN_PARAGRAPH.CENTER)
        set_cell(cells[3], fmt_sec(tot), size=10, align=WD_ALIGN_PARAGRAPH.CENTER)
        set_cell(cells[4], fmt_sec(tot * 1000 / ntest), size=10, align=WD_ALIGN_PARAGRAPH.CENTER)
        set_cell(cells[5], src, size=9.5, align=WD_ALIGN_PARAGRAPH.CENTER)

    ratio = nomock_total / mock_total if mock_total else 0.0
    add_para(
        doc,
        f"Nhóm không dùng Mock chạy tổng {fmt_sec(nomock_total)} s so với {fmt_sec(mock_total)} s của nhóm dùng Mock "
        f"({fmt_sec(ratio)} lần). Lưu ý: nhóm không dùng Mock gồm cả JPA slice (H2 thật) và Spring nên cao hơn vì phải "
        "khởi tạo hạ tầng, không chỉ vì không dùng Mock.",
        10.5,
    )

    add_heading(doc, "2. Danh mục 50 test dùng Mock (Mockito)", 13)
    catalog_table(doc, mock_rows, "M")

    add_heading(doc, "3. Danh mục 50 test không dùng Mock", 13)
    catalog_table(doc, nomock_rows, "N")

    doc.save(OUT)
    print("saved", OUT)
    print(f"mock: {mock_classes} classes, total {mock_total:.3f}s")
    print(f"nomock: {nomock_classes} classes, total {nomock_total:.3f}s")


if __name__ == "__main__":
    main()
