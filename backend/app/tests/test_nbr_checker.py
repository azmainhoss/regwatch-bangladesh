"""NBR (nbr.gov.bd) checker: list parsing, the oldest-date cut, categories and reader defaults (owner, 10 Dec 2026)."""
from datetime import date

from backend.app.core.config import settings
from backend.app.modules.sources.connector.base import ListingOutcome
from backend.app.modules.sources.connector.nbr import NbrConnector

ROW = """<tr data-index="{i}"><td class="first-td">{i}</td>
<td><a href="https://nbr.gov.bd/uploads/sros/{file}" target='_blank'>{num}</a></td>
<td>{d}</td><td class="text-left">{title}</td><td></td>
<td class="last-td"><a href="https://nbr.gov.bd/uploads/sros/{file}"><img src="x.png" /></a></td></tr>"""


def page(rows):
    return ('<html><table data-toggle="table" data-classes="table"><thead><tr><th>Sl.</th><th>SRO No.</th><th>Date</th>'
            '<th>Description</th><th>Amended by</th><th>Download</th></tr></thead><tbody>' + "".join(rows) + "</tbody></table>")


def test_parses_rows_and_drops_those_before_the_oldest_date(monkeypatch):
    monkeypatch.setattr(settings, "NBR_OLDEST_DATE", "2025-12-01")
    html = page([
        ROW.format(i=1, file="SRO-213,_08_Jun,_2026.pdf", num="S.R.O No 213-Ain/Aykor-4/2026", d="11/06/2026", title="Tax rebate for donations"),
        ROW.format(i=2, file="VAT SRO 9.pdf", num="১১/মুসক/২০২৬", d="১৭/০৯/২০২৬", title="সিগারেটের মূল্য"),
        ROW.format(i=3, file="old.pdf", num="SRO 1", d="02/06/2025", title="Old rule"),
    ])
    c = NbrConnector()
    assert c.classify_listing(200, html)[0] == ListingOutcome.OK
    rows = c.parse_listing_html(html, "https://nbr.gov.bd/regulations/sros/income-tax-sros/eng", "TAX", "SRO")
    assert [r.publication_date for r in rows] == [date(2026, 6, 11), date(2026, 9, 17)]
    first, second = rows
    assert first.reference_number == "S.R.O No 213-Ain/Aykor-4/2026" and first.department_code == "TAX"
    assert first.publication_type == "SRO" and first.language == "English"
    assert "%2C" in first.file_url and second.file_url.endswith("VAT%20SRO%209.pdf")
    assert second.language == "Bangla"


def test_anything_but_the_table_is_a_failure_not_nothing_new():
    c = NbrConnector()
    assert c.classify_listing(200, "<html>maintenance</html>")[0] == ListingOutcome.NO_TABLE
    assert c.classify_listing(503, page([]))[0] == ListingOutcome.HTTP_ERROR
    assert c.classify_listing(429, "")[0] == ListingOutcome.CHALLENGE


def test_only_the_taxes_in_nbr_lists_are_read(monkeypatch):
    from backend.app.modules.sources.connector.nbr import enabled_lists
    monkeypatch.setattr(settings, "NBR_LISTS", "income-tax,vat")
    assert {d for _t, d, _p, _k in enabled_lists()} == {"TAX", "VAT"}
    assert NbrConnector().list_url("sros/vat-sros", 40) == "https://nbr.gov.bd/regulations/sros/vat-sros/40/eng"


def test_nbr_source_gets_the_nbr_checker_and_only_nbr_hosts():
    import pytest
    from backend.app.modules.sources.models import Source
    from backend.app.modules.sources.service import SourceMonitoringService
    from backend.app.modules.sources.url_policy import DisallowedSourceURL
    src = Source(name="x", base_url="https://nbr.gov.bd/regulations", config={"connector": "nbr"})
    assert isinstance(SourceMonitoringService.get_connector_for_source(src), NbrConnector)
    with pytest.raises(DisallowedSourceURL):
        NbrConnector(base_url="https://example.com/regulations")


def test_nbr_categories_prompt_and_reader_defaults():
    from backend.app.modules.analysis.prompts import user_prompt_template_for
    from backend.app.modules.audience.service import followed_regulators
    from backend.app.modules.topics.classify import parse_reply, system_prompt
    from backend.app.modules.topics.taxonomy import topics_for_regulator
    codes = {t.code for t in topics_for_regulator("NBR")}
    assert "TX_SOURCE" in codes and "OTHER" in codes and "CM_MARGIN" not in codes and "AML" not in codes
    assert "National Board of Revenue" in system_prompt("NBR")
    assert parse_reply('{"results": [{"n": 1, "topics": ["TX_SOURCE", "CM_MARGIN"]}]}', 1, "NBR") == {1: ["TX_SOURCE"]}
    assert "S.R.O." in user_prompt_template_for("NBR") and "not by Bangladesh Bank" in user_prompt_template_for("NBR")
    assert followed_regulators({"institution_type": "COMPANY"}) == ("BB", "NBR")
    assert followed_regulators({"institution_type": "AUDITOR"}) == ("BB", "BSEC", "NBR")
    assert followed_regulators({"institution_type": "CONVENTIONAL_BANK"}) == ("BB",)


def test_daily_email_names_every_regulator_in_it():
    from backend.app.modules.alerts.brand import DigestCircular, daily_digest
    mk = lambda r: DigestCircular(reference="x", title="t", date="d", url="u", regulator=r)
    d = daily_digest("https://x", "Wednesday", [mk("BB"), mk("NBR"), mk("NBR"), mk("BSEC")], "u")
    assert d.subject == "4 new documents today: 1 Bangladesh Bank, 1 BSEC, 2 NBR"


def test_nbr_documents_live_under_circular_nbr():
    from types import SimpleNamespace
    from backend.app.modules.library import public
    public._OTHER_REGULATORS["nbr-inst"] = "NBR"
    doc = SimpleNamespace(institution_id="nbr-inst", reference_number="S.R.O No 213-Ain/Aykor-4/2026")
    assert public.dept_code(doc, "Income Tax") == "nbr"


UPD = """<tr> <td>{i}</td> <!-- <td>x</td> --> <td style="text-align: left;">{subject}</td> <td><h5>{d}</h5></td>
<td align="center"><a href="{href}" target="blank"><img src="/uploads/pdf.png"></a> </td> </tr>"""


def updates_page(rows):
    return ('<html><table class="table table-striped table-bordered"><tr><th>Sl.</th><th>Subject</th><th>Issues Date</th>'
            '<th>Download</th></tr>' + "".join(rows) + '</table><table class="table table-sm"><tr><td>x</td></tr></table>')


def test_latest_updates_keeps_tax_instructions_and_drops_staff_orders(monkeypatch):
    """The 10 Dec 2026 cash-subsidy instruction was only in NBR's Latest Updates feed, never in an SRO or GO list."""
    monkeypatch.setattr(settings, "NBR_OLDEST_DATE", "2025-12-01")
    monkeypatch.setattr(settings, "NBR_LISTS", "income-tax,vat,customs")
    html = updates_page([
        UPD.format(i=13686, subject="Transfer/Posting order of BCS (Customs &amp; Excise) [AdC]", d="10-12-2026",
                   href="https://nbr.gov.bd/uploads/TransferPostingVat/a.pdf"),
        UPD.format(i=13679, subject="আয়কর আইন, ২০২৩ এর ধারা ৬৬ এর দফা (খ) এর আওতায় ‘সরকার প্রদত্ত নগদ ভর্তুকি বা নগদ প্রণোদনা’-এর আয়ের খাত নির্ধারণ বিষয়ক নির্দেশনা",
                   d="10-12-2026", href="https://nbr.gov.bd/uploads/publications/নগদ_ভর্তুকি_(ইস্যু_নং-১৮৪).pdf"),
        UPD.format(i=13677, subject="মোঃ আমিরুল ইসলাম জীবন, প্রোগ্রামার-এর শ্রান্তি বিনোদন ছুটির অফিস আদেশ", d="10-12-2026",
                   href="https://nbr.gov.bd/uploads/x/leave.pdf"),
        UPD.format(i=13319, subject="“স্টার্টআপ স্যান্ডবক্স” সংক্রান্ত সংবিধিবদ্ধ বিধানসমূহের প্রয়োগ, কার্যকর বাস্তবায়ন এবং কর পরিপালন সংক্রান্ত নির্দেশনা",
                   d="28-10-2026", href="https://nbr.gov.bd/uploads/publications/startup.pdf"),
        UPD.format(i=13159, subject="\"ডেঙ্গু মশা নিধন কর্মসূচি\" বাস্তবায়ন সংক্রান্ত নির্দেশনা", d="17-09-2026",
                   href="https://nbr.gov.bd/uploads/x/dengue.pdf"),
        UPD.format(i=12972, subject="সৌর বিদ্যুৎ উৎপাদনের নিমিত্ত বিভিন্ন পণ্য শুল্ক -কর রেয়াতি সুবিধায় আমদানির ক্ষেত্রে স্পষ্টীকরণ",
                   d="17-08-2026", href="https://nbr.gov.bd/uploads/publications/solar.pdf"),
        UPD.format(i=12622, subject="VAT Instruction", d="11-06-2026", href="https://nbr.gov.bd/uploads/publications/VAT.pdf"),
        UPD.format(i=13200, subject="আ\u09dfকর পরিপত্র, ২০২৬-২০২৭", d="24-09-2026",
                   href="https://nbr.gov.bd/uploads/news-scroller/Aykor_Poripothro.pdf"),
        UPD.format(i=13300, subject="eVAT সিস্টেমে অক্টোবর/২০২৬ খ্রিঃ মাসের অনলাইন রিটার্ন দাখিলের সময়সীমা বৃদ্ধিকরণ", d="17-11-2026",
                   href="https://nbr.gov.bd/uploads/public-notice/Time_Extension_eVAT.pdf"),
        UPD.format(i=13110, subject="আমদানিতব্য পণ্যের \"অগ্রিম রুলিং \" সংক্রান্ত সভা আহ্বান", d="21-09-2026",
                   href="https://nbr.gov.bd/uploads/x/meeting.pdf"),
        UPD.format(i=11000, subject="আয়কর বিষয়ক নির্দেশনা", d="01-01-2025", href="https://nbr.gov.bd/uploads/publications/old.pdf"),
    ])
    c = NbrConnector()
    assert c.classify_listing(200, html)[0] == ListingOutcome.NO_TABLE and c.updates_table(html) is not None
    rows = c.parse_updates_html(html, "https://nbr.gov.bd/eng")
    got = [(r.publication_date, r.department_code, r.publication_type) for r in rows]
    assert got == [
        (date(2026, 12, 10), "TAX", "INSTRUCTION"),
        (date(2026, 10, 28), "TAX", "INSTRUCTION"),
        (date(2026, 8, 17), "CUSTOMS", "CLARIFICATION"),
        (date(2026, 6, 11), "VAT", "INSTRUCTION"),
        (date(2026, 9, 24), "TAX", "CIRCULAR"),
        (date(2026, 11, 17), "VAT", "NOTICE"),
    ]
    assert rows[0].reference_number is None and rows[0].language == "Bangla"
    assert rows[0].metadata["listing_key"].startswith("UPDATES|https://nbr.gov.bd/uploads/publications/")
    monkeypatch.setattr(settings, "NBR_LISTS", "income-tax,vat")
    assert "CUSTOMS" not in {r.department_code for r in c.parse_updates_html(html, "https://nbr.gov.bd/eng")}


def test_check_reads_the_updates_feed_and_fails_when_it_is_missing(monkeypatch):
    import asyncio
    from backend.app.modules.sources.connector import nbr as mod
    from backend.app.modules.sources.connector.base import DiscoveryResult
    monkeypatch.setattr(settings, "NBR_OLDEST_DATE", "2025-12-01")
    monkeypatch.setattr(settings, "NBR_LISTS", "income-tax")
    good_list = page([ROW.format(i=1, file="a.pdf", num="SRO 1", d="11/06/2026", title="Rule")])
    feed = updates_page([UPD.format(i=1, subject="আয়কর বিষয়ক নির্দেশনা", d="10-12-2026",
                                    href="https://nbr.gov.bd/uploads/publications/i.pdf")])
    seen = []

    async def fake_read(self, url, updates=False):
        seen.append(url)
        r = DiscoveryResult()
        html = feed if updates else good_list
        r.outcome = ListingOutcome.OK if (not updates or self.updates_table(html)) else ListingOutcome.NO_TABLE
        return r, html

    monkeypatch.setattr(mod.NbrConnector, "_read_page", fake_read)
    res = asyncio.run(NbrConnector().poll_recent())
    assert res.outcome == ListingOutcome.OK and seen[-1] == mod.UPDATES_HOME_URL
    assert "INSTRUCTION" in {c.publication_type for c in res.candidate_publications}
    asyncio.run(NbrConnector().full_reconcile())
    assert seen[-1] == mod.UPDATES_FEED_URL
    feed = "<html>maintenance</html>"
    assert asyncio.run(NbrConnector().poll_recent()).outcome == ListingOutcome.NO_TABLE
