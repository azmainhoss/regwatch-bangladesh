import re
from typing import Any, Dict, List, Optional
from pydantic import BaseModel, Field


# Methods that read the page image instead of the PDF text layer.
VISION_METHODS = ("GEMINI_VISION", "MANUAL_SUBSCRIPTION_READING", "STRONG_VISION")


class PageQualityMetric(BaseModel):
    page_number: int
    char_count: int
    word_count: int
    printable_ratio: float
    replacement_char_count: int
    garbled_char_count: int
    detected_language: str
    ocr_confidence: Optional[float] = None
    extraction_method: str
    status: str
    quality_score: float
    misread_scan: bool = False
    issues: List[str] = Field(default_factory=list)


class DocumentCompletenessReport(BaseModel):
    total_pages: int
    extracted_pages: int
    ocr_processed_pages: int
    empty_pages: int
    failed_pages: int
    low_confidence_pages: int
    missing_page_numbers: List[int] = Field(default_factory=list)
    duplicate_page_numbers: List[int] = Field(default_factory=list)
    tables_detected: int
    tables_extracted: int
    primary_language: str
    overall_quality_score: float
    extraction_completion_percentage: float
    requires_human_review: bool
    page_metrics: List[PageQualityMetric] = Field(default_factory=list)
    quality_summary: str


def text_layer_looks_damaged(metric: PageQualityMetric) -> bool:
    """True when a text-layer page holds broken characters or runs of odd symbols (legacy fonts,
    broken encodings), or is a scan whose built-in OCR read Bangla as English letters, as opposed to a
    page that is merely short. Such a page is read from its image."""
    return (metric.replacement_char_count > 0 or metric.garbled_char_count > 5
            or metric.printable_ratio < 0.98 or metric.misread_scan)


# A scanned Bangla page often carries an invisible OCR layer made by an English-only scanner, which turns the
# Bangla into Latin junk ("roHqlE-fr <l.(Etrfft T{<Frd"). Those tokens rarely look like words and are full of
# odd symbols or case flips inside a word. On the library (10 Dec 2026) real English pages, tables and annexes
# included, stay at or below 2% odd tokens; misread scans start at 11%. Both tests must agree.
_XML_TAG = re.compile(r"</?[A-Za-z][\w:.-]*/?>")
_WORD_SHAPE = re.compile(r"^[(\[\"'\u201c\u2018]*([A-Za-z][a-z]+|[A-Z]{2,}|[A-Z]|[0-9][0-9.,/%:\-]*|[a-z]+)"
                         r"[)\]\"'\u201d\u2019.,;:!?%]*$")
_ODD_IN_WORD = set("{}<>~\\$\u20ac\u00a5\u00ae\u00a9|^`")
_CASE_FLIP = re.compile(r"[a-z][A-Z]")
MISREAD_MIN_TOKENS = 40
MISREAD_MAX_WORD_SHAPE = 0.6
MISREAD_MIN_ODD = 0.08


def looks_like_misread_scan(text: str) -> bool:
    """True when the Latin part of a page's text is mostly junk from an English OCR of a Bangla scan."""
    tokens = [t for t in _XML_TAG.sub(" ", text or "").split()
              if any(c.isalnum() for c in t)
              and not any("\u0980" <= c <= "\u09ff" for c in t)
              and not t.lower().startswith(("http", "www"))]
    if len(tokens) < MISREAD_MIN_TOKENS:
        return False
    shape = sum(1 for t in tokens if _WORD_SHAPE.match(t)) / len(tokens)
    odd = sum(1 for t in tokens if any(c in _ODD_IN_WORD for c in t) or _CASE_FLIP.search(t)) / len(tokens)
    return shape < MISREAD_MAX_WORD_SHAPE and odd >= MISREAD_MIN_ODD


class ExtractionQualityAssessor:
    """
    Computes deterministic page-level and document-level quality scores
    for regulatory text extractions.
    """

    REPLACEMENT_CHARS_PATTERN = re.compile(r"[\ufffd\u25a1\u0000-\u0008\u000b\u000c\u000e-\u001f]")
    # Runs of 3+ odd symbols. Fill-in lines on forms ("Name: ……………", "_____") and curly quotes or dashes
    # are normal printed text, not broken characters, so they never count.
    # Bangla letters and vowel signs (U+0980-U+09FF, danda U+0964/5) are real text too: Python does not count
    # every vowel sign as a word character, so clean Bangla used to look "garbled".
    GARBLED_PUNCT_PATTERN = re.compile(
        r"([^\w\s.,;:\-()\'\"*\u2026\u2018\u2019\u201c\u201d\u2013\u2014\u0980-\u09ff\u0964\u0965]{3,})")
    # Invisible joiners inside normal Bangla, and soft hyphens: not printable, but not damage either.
    # Word's Symbol-font bullets and spaces (U+F020-U+F0FF) are allowed as well.
    INVISIBLE_OK = ("\u200c", "\u200d", "\u00ad", "\ufeff")

    @classmethod
    def assess_page(
        cls,
        page_number: int,
        raw_text: str,
        extraction_method: str,
        ocr_confidence: Optional[float] = None,
        has_tables: bool = False
    ) -> PageQualityMetric:
        issues: List[str] = []
        text = raw_text.strip()
        char_count = len(text)
        word_count = len(text.split())

        # 1. Empty Check
        if char_count == 0:
            return PageQualityMetric(
                page_number=page_number,
                char_count=0,
                word_count=0,
                printable_ratio=0.0,
                replacement_char_count=0,
                garbled_char_count=0,
                detected_language="unknown",
                ocr_confidence=ocr_confidence,
                extraction_method=extraction_method,
                status="EMPTY",
                quality_score=0.0,
                issues=["Page is completely blank or no text extracted"]
            )

        # 2. Language Detection
        bangla_chars = sum(1 for c in text if 0x0980 <= ord(c) <= 0x09FF)
        english_chars = sum(1 for c in text if c.isalpha() and ord(c) < 128)
        
        if bangla_chars > 0 and english_chars > 0:
            detected_lang = "mixed"
        elif bangla_chars > 0:
            detected_lang = "bn"
        elif english_chars > 0:
            detected_lang = "en"
        else:
            detected_lang = "unknown"

        # 3. Artifact & Garbled Character Count
        rep_matches = cls.REPLACEMENT_CHARS_PATTERN.findall(text)
        rep_count = len(rep_matches)
        if rep_count > 0:
            issues.append(f"Found {rep_count} replacement/control characters")

        garbled_matches = cls.GARBLED_PUNCT_PATTERN.findall(text)
        garbled_count = sum(len(g) for g in garbled_matches)
        if garbled_count > 5:
            issues.append(f"High frequency of garbled symbols ({garbled_count})")

        # 4. Printable ratio
        printable_count = sum(1 for c in text if c.isprintable() or c.isspace() or c in cls.INVISIBLE_OK
                              or "\uf020" <= c <= "\uf0ff")
        printable_ratio = round(printable_count / max(char_count, 1), 4)

        # 5. Compute deterministic quality score (0.0 to 1.0)
        density_factor = min(word_count / 50.0, 1.0)  # expect at least 50 words on a normal page
        penalty = min((rep_count + garbled_count) / 20.0, 0.4)
        
        base_score = (printable_ratio * 0.50) + (density_factor * 0.50) - penalty

        quality_score = max(0.0, min(1.0, round(base_score, 4)))

        # 6. Status Determination
        if extraction_method in VISION_METHODS:
            # Read from the page image: the text is a transcription, not a text layer.
            status = "SUCCESS_VISION_MANUAL" if extraction_method == "MANUAL_SUBSCRIPTION_READING" else "SUCCESS_VISION"
        elif quality_score >= 0.80 and word_count >= 30:
            status = "SUCCESS_NATIVE"
        elif word_count < 30 and not has_tables:
            status = "PARTIAL"
            issues.append(f"Minimal text density ({word_count} words)")
        elif rep_count > 10 or garbled_count > 15:
            status = "NEEDS_HUMAN_REVIEW"
        else:
            status = "SUCCESS_NATIVE"

        if quality_score < 0.65 and status not in ("LOW_CONFIDENCE", "EMPTY") and extraction_method not in VISION_METHODS:
            status = "NEEDS_HUMAN_REVIEW"

        misread_scan = extraction_method not in VISION_METHODS and looks_like_misread_scan(text)
        if misread_scan:
            issues.append("Text layer looks like an English OCR of a Bangla scan")
            status = "NEEDS_HUMAN_REVIEW"

        return PageQualityMetric(
            page_number=page_number,
            char_count=char_count,
            word_count=word_count,
            printable_ratio=printable_ratio,
            replacement_char_count=rep_count,
            garbled_char_count=garbled_count,
            detected_language=detected_lang,
            ocr_confidence=ocr_confidence,
            extraction_method=extraction_method,
            status=status,
            quality_score=quality_score,
            misread_scan=misread_scan,
            issues=issues
        )

    @classmethod
    def assess_document(
        cls,
        page_metrics: List[PageQualityMetric],
        tables_detected: int = 0,
        tables_extracted: int = 0
    ) -> DocumentCompletenessReport:
        total_pages = len(page_metrics)
        if total_pages == 0:
            return DocumentCompletenessReport(
                total_pages=0,
                extracted_pages=0,
                ocr_processed_pages=0,
                empty_pages=0,
                failed_pages=0,
                low_confidence_pages=0,
                tables_detected=0,
                tables_extracted=0,
                primary_language="unknown",
                overall_quality_score=0.0,
                extraction_completion_percentage=0.0,
                requires_human_review=True,
                page_metrics=[],
                quality_summary="Document has no pages."
            )

        # A page still waiting for page-image reading has no text yet: it counts as empty.
        empty_pages = sum(1 for p in page_metrics if p.status in ("EMPTY", "PENDING_VISION"))
        ocr_pages = sum(1 for p in page_metrics if p.extraction_method in VISION_METHODS)
        low_conf_pages = sum(1 for p in page_metrics if p.status in ("LOW_CONFIDENCE", "NEEDS_HUMAN_REVIEW"))
        failed_pages = sum(1 for p in page_metrics if p.status == "FAILED")
        extracted_pages = total_pages - empty_pages - failed_pages

        # Check page continuity and duplicates
        seen_pages = set()
        duplicate_pages = []
        page_numbers = []
        for p in page_metrics:
            p_no = p.page_number
            if p_no in seen_pages:
                duplicate_pages.append(p_no)
            seen_pages.add(p_no)
            page_numbers.append(p_no)

        missing_pages = []
        if page_numbers:
            min_p = min(page_numbers)
            max_p = max(page_numbers)
            expected_set = set(range(min_p, max_p + 1))
            missing_pages = sorted(list(expected_set - seen_pages))

        avg_score = round(sum(p.quality_score for p in page_metrics) / total_pages, 4)
        completion_pct = round((extracted_pages / total_pages) * 100.0, 1)

        # Primary language
        langs = [p.detected_language for p in page_metrics if p.detected_language != "unknown"]
        if langs:
            primary_lang = max(set(langs), key=langs.count)
        else:
            primary_lang = "unknown"

        # Review requirement
        requires_review = (
            completion_pct < 90.0 or
            low_conf_pages > 0 or
            failed_pages > 0 or
            avg_score < 0.75 or
            len(missing_pages) > 0 or
            len(duplicate_pages) > 0
        )

        summary = (
            f"{extracted_pages}/{total_pages} pages extracted ({completion_pct}%). "
            f"Average quality score: {avg_score:.2f}. "
            f"Language: {primary_lang}. "
            f"{f'Missing pages: {missing_pages}. ' if missing_pages else ''}"
            f"{f'Duplicate pages: {duplicate_pages}. ' if duplicate_pages else ''}"
            f"{'Flagged for human review' if requires_review else 'Passed quality gate'}."
        )

        return DocumentCompletenessReport(
            total_pages=total_pages,
            extracted_pages=extracted_pages,
            ocr_processed_pages=ocr_pages,
            empty_pages=empty_pages,
            failed_pages=failed_pages,
            low_confidence_pages=low_conf_pages,
            missing_page_numbers=missing_pages,
            duplicate_page_numbers=duplicate_pages,
            tables_detected=tables_detected,
            tables_extracted=tables_extracted,
            primary_language=primary_lang,
            overall_quality_score=avg_score,
            extraction_completion_percentage=completion_pct,
            requires_human_review=requires_review,
            page_metrics=page_metrics,
            quality_summary=summary
        )
