"""Scanned pages whose hidden text layer is noise from a bad OCR run go to page-image reading."""
import pymupdf

from backend.app.modules.extraction.page_router import (REASON_SCRAMBLED_TEXT, TEXT_LAYER, VISION,
                                                         looks_like_scrambled_text, route_page)

# Real text layers from NBR scans (income tax order 03/2026, VAT order 11/Mushak/2026).
SCRAMBLED = [
    "Erfl{I, sM €Ts qrm-< a$i-cil {ls ('ff'l-n < q'TsT qfi$r\"t aq\"irq< TTa q{ $tFr x(EBrq< dq.tciloil "
    "nBfft-+ aTI\"rf (evidence) <ifu-<ro t3.sr-\\et qtrs e1-{ ars-dr{ <t ffifue glslT{r ?il-f,ffi a1a {1TI-{ "
    "sfunT qrc<lrffi Ce futc< frr<f'E'g qq-=r< ill u I lfrqkAuqtrg ({ (FG Csffif TnqTsl <1 <TIEK ffr",
    "rl Tsd F'iisl-<-{ fr'tftrc ftGa filr'ai( \\e <rlgr{l-(E-< Sa$sal <K{l-{ frFus'+-< qffiq qRrm qtmtrr( "
    "fufr Qqr< 1?r<Es qtr< n-1\"1 c r 6ftvm8 c< cr,Ta cslrqt q{qr.9l <t <ifb-< a{{ft qlcK rc1r{] qls "
    "('fit{ <l qqi5l\"\"tfiqrci eT'fr{3 +T{ +-f, $tf,o l<sBE q{ c{m,To aqe {]<ltr qRrrql -ql(.Tl(\"rn",
]

CLEAN = [
    "Bangladesh Bank Head Office Dhaka. BRPD Circular No. 15. All scheduled banks are hereby informed that "
    "the loan classification and provisioning rules shall be followed with effect from the date of issue of "
    "this circular. Banks must report the amounts to the Department within fifteen days of each quarter.",
    # A list of names and titles: few common words, but nothing scrambled.
    "Editorial Panel Md. Shah Alam General Manager Md. Rafiqul Islam Deputy General Manager Abu Hena Mohd. "
    "Razee Hassan Deputy Governor Nurun Nahar Executive Director Mahfuzur Rahman Chief Coordinator Sultana "
    "Begum Joint Director Kamrul Hasan Assistant Director Tanvir Ahmed Deputy Director Farida Yasmin",
    # An XML sample in an annex.
    "<BHR> <ServiceClassCode>225</ServiceClassCode> <CompanyName>Company Name</CompanyName> "
    "<CompanyIdentification>1234567890</CompanyIdentification> <StandardEntryClass>PPD</StandardEntryClass> "
    "<CompanyEntryDescription>PAYROLL</CompanyEntryDescription> <EffectiveEntryDate>240101</EffectiveEntryDate> "
    "<OriginatingDFI>12345678</OriginatingDFI> <BatchNumber>0000001</BatchNumber> </BHR>",
]


def test_scrambled_layers_are_caught():
    assert all(looks_like_scrambled_text(t) for t in SCRAMBLED)


def test_real_english_is_left_alone():
    assert not any(looks_like_scrambled_text(t) for t in CLEAN)


def _pdf(text: str) -> bytes:
    doc = pymupdf.open()
    page = doc.new_page()
    page.insert_textbox(pymupdf.Rect(40, 40, 560, 800), text, fontname="helv", fontsize=9)
    data = doc.tobytes()
    doc.close()
    return data


def test_scrambled_page_is_routed_to_the_page_image():
    with pymupdf.open(stream=_pdf(SCRAMBLED[0]), filetype="pdf") as doc:
        route = route_page(doc[0])
    assert route.route == VISION and route.reason == REASON_SCRAMBLED_TEXT
    with pymupdf.open(stream=_pdf(CLEAN[0]), filetype="pdf") as doc:
        assert route_page(doc[0]).route == TEXT_LAYER
