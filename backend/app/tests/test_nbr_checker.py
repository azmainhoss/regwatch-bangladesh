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
