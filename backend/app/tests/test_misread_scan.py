"""Scans whose built-in OCR read Bangla as English letters are read again from the page image."""
from backend.app.modules.extraction.quality import (
    ExtractionQualityAssessor,
    looks_like_misread_scan,
    text_layer_looks_damaged,
)

# Real text layers from NBR and Bangladesh Bank scans (10 Dec 2026), repeated to page length.
MISREAD = (
    "\"roHqlE-fr <l.(Etrfft T{<Frd sl€H KM-E c{N6 uts.tt r!4rqfuul qFflfiqt(lFt;r<-st "
    "{ct$qMfr <t( Ekq{ T<-s r{ Tfrtk{q R-on www.cabinet.gov.bd ^ 5b'qlql.u "
    "Erfl{I, sM €Ts qrm-< a$i-cil {ls ('ff'l-n < q'TsT qfi$r\"t aq\"irq< TTa q{ $tFr x( "
) * 4

ENGLISH = (
    "Banks shall submit the statement to the Department of Offsite Supervision within 15 days after the end "
    "of each quarter. The Board of Directors must ensure that the policy is reviewed every year and that "
    "any deviation is reported to Bangladesh Bank with reasons. "
) * 3

RATING_TABLE = (
    "Annex-1 Short Term Rating Category Mapping S1 F1+ P1 ST-1 ST-1 S2 F1 P2 ST-2 ST-2 S3 F2 P3 ST-3 "
    "ST-3 S4 F3 NP ST-4 ST-4 Annex 10: Financial Statements (Ref. Section 4.3.3) Attachment-1 BB "
    "rating grade 1 2 3 4 5 6 AAA AA+ AA AA- A+ A A- BBB+ BBB BBB- "
) * 3

XML_SPEC = (
    "<EFT> <FHR> <ImmediateDestinationName>BACH</ImmediateDestinationName> <FileIdModifier>7</FileIdModifier> "
    "<FormatCode>1</FormatCode> <BatchNumber>0000001</BatchNumber> <EntryAddendaCount>000002</EntryAddendaCount> "
    "<TraceNumber>025278880000017</TraceNumber> </FHR> "
) * 6

BANGLA = "বাংলাদেশ ব্যাংক সকল তফসিলি ব্যাংককে নির্দেশ দিচ্ছে যে প্রতি মাসের বিবরণী ১০ তারিখের মধ্যে পাঠাতে হবে। " * 10


def test_misread_scan_is_caught():
    assert looks_like_misread_scan(MISREAD)
    metric = ExtractionQualityAssessor.assess_page(1, MISREAD, "TEXT_LAYER")
    assert metric.misread_scan and metric.status == "NEEDS_HUMAN_REVIEW"
    assert text_layer_looks_damaged(metric)


def test_real_text_is_left_alone():
    for text in (ENGLISH, RATING_TABLE, XML_SPEC, BANGLA, ""):
        assert not looks_like_misread_scan(text)
    assert not ExtractionQualityAssessor.assess_page(1, RATING_TABLE, "TEXT_LAYER").misread_scan


def test_short_text_is_not_judged():
    assert not looks_like_misread_scan(MISREAD[:120])


def test_pages_read_from_the_image_are_not_flagged_by_assess_page():
    assert not ExtractionQualityAssessor.assess_page(1, MISREAD, "GEMINI_VISION").misread_scan
