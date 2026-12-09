"""BSEC (sec.gov.bd) checker: parsing, outcomes, the known-check for reused file names,
its own allow-list and request gate, and picking the checker per source.

Everything runs on hand-written HTML shaped like sec.gov.bd's "Act, Rules and Regulations"
table (checked against the live page on 9 Dec 2026). No test talks to sec.gov.bd.
"""
import uuid
from datetime import date

import httpx
import pytest

from backend.app.database.session import AsyncSessionLocal
from backend.app.modules.sources.connector.bangladesh_bank import BangladeshBankConnector
from backend.app.modules.sources.connector.base import ListingOutcome
from backend.app.modules.sources.connector.bsec import BsecConnector
from backend.app.modules.sources.connector.pacing import bb_request_gate, bsec_request_gate
from backend.app.modules.sources.models import Source, SourceDiscovery, SourceRun
from backend.app.modules.sources.service import source_monitoring_service
from backend.app.modules.sources.url_policy import BB_HOSTS, BSEC_HOSTS, DisallowedSourceURL, validate_source_url
from backend.app.tests.factories import make_institution
from sqlalchemy import delete, select

LIST_URL = "https://www.sec.gov.bd/act-rules-and-regulations"
LAWS = "https://www.sec.gov.bd/storage/laws/"


def _row(day: str, title: str, href: str) -> str:
    return (f'<tr> <td>{day}</td> <td style="text-align: left;"> <a href="{href}" target="_blank"> {title} </a> </td>'
            f' <td> <a href="{href}" target="_blank"> <img src="/pdf_icon.png"> </a> </td> </tr>')


def _page(*rows: str) -> str:
    # The real page names the table's class in its CSS first, long before the table.
    return f"""<html><head><style>.securities-laws__table td {{ width: 18%; }}</style></head><body><nav><a href="{LAWS}Menu.pdf">Menu link outside the table</a></nav>
<div id="securitiesLawsResultArea"><table class="table securities-laws__table text-center">
<thead> <tr> <th>Date of Issue</th> <th>Subject</th> <th>Download</th> </tr> </thead>
<tbody> {''.join(rows)} </tbody></table></div></body></html>"""


PAGE = _page(
    _row("December 07, 2026", "Directive regarding eligibility criteria for trading at the SME platform.",
         LAWS + "Directive-SME Platform.pdf"),
    _row("November 12, 2026", "Order regarding Listing of Debt Securities on the Main Board.", LAWS + "Order.pdf"),
    _row("October 18, 2026", "Bangladesh Securities and Exchange Commission (Direct Listing) Rules, 2026 Gazetted copy",
         LAWS + "Rules 2026.pdf"),
    _row("August 17, 2026", "বাংলাদেশ সিকিউরিটিজ অ্যান্ড এক্সচেঞ্জ কমিশন (মার্জিন) বিধিমালা, ২০২৫ এর সংশোধন।",
         LAWS + "Amendment_17.08.2026.pdf"),
    _row("August 13, 2026", "Regarding signatory for Custodian of Mutual Fund.", LAWS + "Directive_112.pdf"),
    _row("June 02, 2025", "Order regarding unfreezing of BO accounts", LAWS + "Order.pdf"),  # same file name, other order
    _row("Not a date", "Row without a date", LAWS + "x.pdf"),
    _row("May 01, 2025", "Row without a PDF", "https://www.sec.gov.bd/some-page"),
    _row("May 02, 2025", "Row pointing at another site", "https://example.com/evil.pdf"),
)


class _Reply:
    def __init__(self, status_code=200, content=b"", headers=None):
        self.status_code = status_code
        self.content = content
        self.text = content.decode("utf-8", errors="ignore")
        self.headers = headers or {}


# ---------------------------------------------------------------------------
# Parsing
# ---------------------------------------------------------------------------
def test_rules_table_is_parsed_into_candidates():
    c = BsecConnector()
    assert c.classify_listing(200, PAGE) == (ListingOutcome.OK, "")
    rows = c.parse_listing_html(PAGE, LIST_URL)
    assert [r.publication_date for r in rows] == [
        date(2026, 12, 7), date(2026, 11, 12), date(2026, 10, 18), date(2026, 8, 17), date(2026, 8, 13), date(2025, 6, 2)
    ]  # no-date, no-PDF and other-site rows are skipped; the menu link outside the table is ignored
    first = rows[0]
    assert first.file_url == LAWS + "Directive-SME%20Platform.pdf"  # space encoded once
    assert first.title == "Directive regarding eligibility criteria for trading at the SME platform."
    assert first.reference_number is None and first.department_code is None
    assert first.language == "English"
    assert [r.publication_type for r in rows] == ["DIRECTIVE", "ORDER", "RULES", "AMENDMENT", "DIRECTIVE", "ORDER"]  # "Regarding ..." -> Directive_112.pdf
    assert rows[3].language == "Bangla"
    assert rows[1].metadata["listing_key"] != rows[5].metadata["listing_key"]  # both are "Order.pdf"


def test_already_encoded_and_bangla_file_names():
    c = BsecConnector()
    page = _page(
        _row("January 15, 2026", "Notification", LAWS + "Notification%2020.pdf"),
        _row("January 16, 2026", "প্রজ্ঞাপন", LAWS + "এস.আর.ও.pdf"),
    )
    rows = c.parse_listing_html(page, LIST_URL)
    assert rows[0].file_url == LAWS + "Notification%2020.pdf"  # not double-encoded
    assert rows[1].file_url.startswith(LAWS + "%E0%A6%8F")
    assert [r.publication_type for r in rows] == ["NOTIFICATION", "NOTIFICATION"]


@pytest.mark.parametrize("title,kind", [
    ("Directive regarding the distribution of dividends", "DIRECTIVE"),
    ("Amendment to the Directive No. 53.02.0000", "AMENDMENT"),
    ("Guidelines for Islamic Securities", "GUIDELINE"),
    ("বিনিয়োগকারী সুরক্ষা নির্দেশিকা", "GUIDELINE"),  # the word for guideline starts with the word for directive
    ("নির্দেশনা প্রদান প্রসঙ্গে", "DIRECTIVE"),
    ("Circular on margin loans", "CIRCULAR"),
    ("Regarding CIB report", "OTHER"),
])
def test_document_type_from_subject(title, kind):
    assert BsecConnector.infer_type(title) == kind


def test_document_type_falls_back_to_the_file_name():
    assert BsecConnector.infer_type("Regarding CIB report", LAWS + "Directive_111_.pdf") == "DIRECTIVE"
    assert BsecConnector.infer_type("Regarding BO accounts", LAWS + "Order%20No.%20553.pdf") == "ORDER"
    assert BsecConnector.infer_type("Regarding X", LAWS + "abc.pdf") == "OTHER"


def test_listing_outcomes():
    classify = BsecConnector.classify_listing
    assert classify(200, PAGE)[0] == ListingOutcome.OK
    assert classify(200, "<html><body>Maintenance</body></html>")[0] == ListingOutcome.NO_TABLE
    assert classify(503, PAGE)[0] == ListingOutcome.HTTP_ERROR
    assert classify(429, "")[0] == ListingOutcome.CHALLENGE
    assert classify(200, '<div class="cf-browser-verification">Checking your browser</div>')[0] == ListingOutcome.CHALLENGE


# ---------------------------------------------------------------------------
# Requests: year filter, own allow-list, own gate
# ---------------------------------------------------------------------------
@pytest.mark.asyncio
async def test_regular_check_asks_for_this_year_and_last_year_in_january(monkeypatch):
    asked = []

    async def fake_get(self, url, **kwargs):
        asked.append(url)
        return _Reply(200, PAGE.encode())

    monkeypatch.setattr(httpx.AsyncClient, "get", fake_get)
    c = BsecConnector()
    result = await c.poll_recent(today=date(2026, 12, 9))
    assert result.outcome == ListingOutcome.OK and len(result.candidate_publications) == 6
    assert asked == [LIST_URL + "?law_id=&law_category_id=&year=2026&keyword="]

    asked.clear()
    result = await c.poll_recent(today=date(2027, 1, 3))
    assert [u.rsplit("year=", 1)[1] for u in asked] == ["2027&keyword=", "2026&keyword="]
    assert result.pages_inspected == 2


@pytest.mark.asyncio
async def test_one_failed_year_page_fails_the_whole_check(monkeypatch):
    replies = iter([_Reply(200, PAGE.encode()), _Reply(503, b"down")])

    async def fake_get(self, url, **kwargs):
        return next(replies)

    monkeypatch.setattr(httpx.AsyncClient, "get", fake_get)
    result = await BsecConnector().poll_recent(today=date(2027, 1, 3))
    assert result.outcome == ListingOutcome.HTTP_ERROR


def test_each_checker_stays_on_its_own_site():
    assert validate_source_url("https://www.sec.gov.bd/x.pdf", hosts=BSEC_HOSTS)
    with pytest.raises(DisallowedSourceURL):
        validate_source_url("https://www.sec.gov.bd/x.pdf", hosts=BB_HOSTS)
    with pytest.raises(DisallowedSourceURL):
        validate_source_url("https://www.bb.org.bd/x.pdf", hosts=BSEC_HOSTS)
    with pytest.raises(DisallowedSourceURL):
        BangladeshBankConnector(base_url=LIST_URL)
    with pytest.raises(DisallowedSourceURL):
        BsecConnector(base_url="https://www.bb.org.bd/en/index.php/mediaroom/circular")
    # Both sites are allowed for an admin-entered source address.
    assert validate_source_url(LIST_URL) == LIST_URL


@pytest.mark.asyncio
async def test_download_only_accepts_pdf_and_never_leaves_sec_gov_bd(monkeypatch):
    replies = {
        LAWS + "ok.pdf": _Reply(200, b"%PDF-1.7 body", {"etag": '"abc"'}),
        LAWS + "html.pdf": _Reply(200, b"<html>not a pdf</html>"),
        LAWS + "gone.pdf": _Reply(404, b"missing"),
        LAWS + "away.pdf": _Reply(302, b"", {"location": "https://example.com/x.pdf"}),
    }

    async def fake_get(self, url, **kwargs):
        return replies[url]

    monkeypatch.setattr(httpx.AsyncClient, "get", fake_get)
    c = BsecConnector()
    ok = await c.fetch_document(LAWS + "ok.pdf")
    assert ok.content.startswith(b"%PDF-") and ok.etag == '"abc"'
    assert (await c.fetch_document(LAWS + "html.pdf")).challenge.challenge_type == "INVALID_CONTENT_TYPE"
    assert (await c.fetch_document(LAWS + "gone.pdf")).challenge.challenge_type == "HTTP_ERROR"
    assert (await c.fetch_document(LAWS + "away.pdf")).challenge.challenge_type == "DISALLOWED_URL"
    assert (await c.fetch_document("https://example.com/x.pdf")).challenge.challenge_type == "DISALLOWED_URL"


def test_bsec_has_its_own_gate():
    assert bsec_request_gate is not bb_request_gate
    assert bsec_request_gate.setting == "BSEC_REQUEST_INTERVAL_SECONDS"
    assert bb_request_gate.setting == "BB_REQUEST_INTERVAL_SECONDS"


# ---------------------------------------------------------------------------
# Through the monitoring service
# ---------------------------------------------------------------------------
@pytest.fixture(autouse=True)
async def _remove_test_sources():
    """Other tests take the first listed source as the Bangladesh Bank one, so leave none behind."""
    yield
    async with AsyncSessionLocal() as db:
        ids = (await db.execute(select(Source.id).where(Source.name.like("BSEC test %")))).scalars().all()
        if ids:
            run_ids = (await db.execute(select(SourceRun.id).where(SourceRun.source_id.in_(ids)))).scalars().all()
            if run_ids:
                await db.execute(delete(SourceDiscovery).where(SourceDiscovery.source_run_id.in_(run_ids)))
                await db.execute(delete(SourceRun).where(SourceRun.id.in_(run_ids)))
            await db.execute(delete(Source).where(Source.id.in_(ids)))
            await db.commit()


async def _bsec_source(config=None) -> Source:
    inst = await make_institution()
    async with AsyncSessionLocal() as db:
        src = Source(institution_id=inst.id, name=f"BSEC test {uuid.uuid4().hex[:6]}", base_url=LIST_URL,
                     config=config if config is not None else {"connector": "bsec"})
        db.add(src)
        await db.commit()
        await db.refresh(src)
        return src


def test_checker_is_picked_per_source():
    pick = source_monitoring_service.get_connector_for_source
    assert isinstance(pick(Source(base_url=LIST_URL, config={"connector": "bsec"})), BsecConnector)
    assert isinstance(pick(Source(base_url=LIST_URL, config={})), BsecConnector)  # by host
    assert isinstance(pick(Source(base_url="https://www.bb.org.bd/en/index.php/mediaroom/circular", config={})),
                      BangladeshBankConnector)
    assert isinstance(pick(Source(base_url=None, config=None)), BangladeshBankConnector)


@pytest.mark.asyncio
async def test_reused_file_name_is_a_new_document_not_a_duplicate(monkeypatch):
    src = await _bsec_source()
    page = {"html": _page(_row("June 02, 2025", "Order regarding unfreezing of BO accounts", LAWS + "Order.pdf"))}

    async def fake_get(self, url, **kwargs):
        return _Reply(200, page["html"].encode())

    monkeypatch.setattr(httpx.AsyncClient, "get", fake_get)

    async def scan(mode="reconcile"):
        async with AsyncSessionLocal() as db:
            return await source_monitoring_service.execute_discovery_scan(
                db=db, source_id=src.id, run_type="TEST", mode=mode)

    first = await scan()
    assert first.status == "COMPLETED" and first.valid_documents_discovered == 1

    again = await scan()
    assert again.valid_documents_discovered == 0 and again.duplicate_count == 1

    # BSEC uploads a different order under the same file name: it is new.
    page["html"] = _page(
        _row("November 12, 2026", "Order regarding Listing of Debt Securities", LAWS + "Order.pdf"),
        _row("June 02, 2025", "Order regarding unfreezing of BO accounts", LAWS + "Order.pdf"),
    )
    third = await scan()
    assert third.valid_documents_discovered == 1 and third.duplicate_count == 1


@pytest.mark.asyncio
async def test_failed_bsec_check_is_failed_retry_not_nothing_new(monkeypatch):
    src = await _bsec_source()

    async def fake_get(self, url, **kwargs):
        return _Reply(200, b"<html><body>Maintenance</body></html>")

    monkeypatch.setattr(httpx.AsyncClient, "get", fake_get)
    async with AsyncSessionLocal() as db:
        run = await source_monitoring_service.execute_discovery_scan(db=db, source_id=src.id, run_type="TEST")
    assert run.status == "FAILED_RETRY" and run.outcome == "NO_TABLE"


@pytest.mark.asyncio
async def test_switched_off_source_is_never_checked(monkeypatch):
    from backend.app.workers.scheduler import monitoring_scheduler
    src = await _bsec_source()
    async with AsyncSessionLocal() as db:
        s = await db.get(Source, src.id)
        s.is_active = False
        await db.commit()
    active = await monitoring_scheduler._active_sources()
    assert src.id not in {s.id for s in active}


# ---------------------------------------------------------------------------
# Quiet regulators: in the library, no "new circular" alert, not in the daily email
# ---------------------------------------------------------------------------
@pytest.mark.asyncio
async def test_quiet_regulator_documents_never_alert_or_go_in_the_daily_email(monkeypatch):
    from datetime import datetime, timedelta, timezone

    from backend.app.core.config import settings
    from backend.app.modules.alerts import sweeps
    from backend.app.modules.alerts.digest import new_circulars
    from backend.app.modules.alerts.emit import circular_published
    from backend.app.modules.documents.models import Document
    from backend.app.modules.institutions.models import Institution
    from backend.app.tests.factories import make_document

    quiet_doc, _, _ = await make_document(status="PUBLISHED_MACHINE_PROCESSED")
    loud_doc, _, _ = await make_document(status="PUBLISHED_MACHINE_PROCESSED")
    today = datetime.now(timezone.utc).date()
    async with AsyncSessionLocal() as db:
        quiet_inst = await db.get(Institution, quiet_doc.institution_id)
        quiet_code = quiet_inst.code
        for d in (quiet_doc, loud_doc):
            row = await db.get(Document, d.id)
            row.is_synthetic_fixture = False  # count as a real shared circular
            row.publication_date = today
        await db.commit()
    monkeypatch.setattr(settings, "ALERTS_QUIET_INSTITUTIONS", f"BSEC, {quiet_code.lower()}")

    async with AsyncSessionLocal() as db:
        assert await circular_published(db, await db.get(Document, quiet_doc.id)) is None
        assert await circular_published(db, await db.get(Document, loud_doc.id)) is not None
        await sweeps.sweep_published(db)  # the safety net does not alert it either
        await db.commit()
        from backend.app.modules.alerts.models import AlertEvent
        keys = set((await db.execute(select(AlertEvent.dedupe_key))).scalars().all())
        assert f"CIRCULAR_PUBLISHED:{quiet_doc.id}" not in keys
        assert f"CIRCULAR_PUBLISHED:{loud_doc.id}" in keys

        now = datetime.now(timezone.utc) + timedelta(minutes=1)
        items = await new_circulars(db, now - timedelta(hours=2), now)
        titles = {i.title for i in items}
        assert loud_doc.title in titles and quiet_doc.title not in titles
        async with AsyncSessionLocal() as db2:  # tidy: these were made non-synthetic
            for d in (quiet_doc, loud_doc):
                (await db2.get(Document, d.id)).is_synthetic_fixture = True
            await db2.commit()


def test_unnumbered_document_of_another_regulator_gets_its_code_in_the_address():
    import uuid as _uuid
    from datetime import date as _date

    from backend.app.modules.documents.models import Document
    from backend.app.modules.library import public

    inst_id = _uuid.uuid4()
    public._OTHER_REGULATORS[str(inst_id)] = "BSEC"
    try:
        bsec = Document(institution_id=inst_id, title="Directive regarding eligibility criteria for trading at the SME platform",
                        publication_date=_date(2026, 12, 7), reference_number=None)
        assert public.dept_code(bsec, None) == "bsec"
        assert public.path_of(bsec, None).startswith("/circular/bsec/2026-")
        bb = Document(institution_id=_uuid.uuid4(), title="Notice", publication_date=_date(2026, 12, 7), reference_number=None)
        assert public.dept_code(bb, None) == "bb"  # Bangladesh Bank keeps its old address
        brpd = Document(institution_id=inst_id, title="x", publication_date=_date(2026, 1, 1), reference_number="BRPD Circular No. 1")
        assert public.dept_code(brpd, None) == "brpd"  # a reference still wins
    finally:
        public._OTHER_REGULATORS.pop(str(inst_id), None)


@pytest.mark.asyncio
async def test_feed_and_search_filter_by_regulator_and_count_each_one():
    from backend.app.modules.documents.models import Document
    from backend.app.modules.documents.search import search_documents
    from backend.app.modules.institutions.models import Institution
    from backend.app.modules.library.feed import feed, feed_counts
    from backend.app.tests.factories import make_document

    doc, _, _ = await make_document(status="PUBLISHED_MACHINE_PROCESSED", title="Zebracrossing disclosure directive")
    async with AsyncSessionLocal() as db:
        row = await db.get(Document, doc.id)
        row.is_synthetic_fixture = False
        code = (await db.get(Institution, row.institution_id)).code
        await db.commit()

    async with AsyncSessionLocal() as db:
        counts = await feed_counts(regulator=None, user=None, db=db)
        assert code in {r.code for r in counts.regulators}
        scoped = await feed_counts(regulator=code, user=None, db=db)
        assert scoped.library == next(r.count for r in counts.regulators if r.code == code)
        page = await feed(period=None, department=None, regulator=code, topic=None, list_id=None, saved=None, q=None,
                          analysed=None, for_you=None, limit=100, offset=0, user=None, db=db)
        assert page.items and all(i.issuer_code == code for i in page.items)
        none = await feed(period=None, department=None, regulator="NOSUCH", topic=None, list_id=None, saved=None, q=None,
                          analysed=None, for_you=None, limit=5, offset=0, user=None, db=db)
        assert none.total == 0
        hits = await search_documents(db, None, "Zebracrossing", regulator=code)
        assert hits.total == 1 and hits.results[0].issuer_code == code
        assert (await search_documents(db, None, "Zebracrossing", regulator="NOSUCH")).total == 0


def test_bsec_analysis_rules_name_bsec_and_capital_market_kinds():
    from backend.app.modules.analysis.prompts import USER_ANALYSIS_PROMPT_TEMPLATE, user_prompt_template_for
    from backend.app.modules.claims.wording import entity_for

    assert user_prompt_template_for("BB") == USER_ANALYSIS_PROMPT_TEMPLATE
    bsec = user_prompt_template_for("BSEC")
    assert "publication pages from Bangladesh Bank" not in bsec
    assert '"institution": "Bangladesh Securities and Exchange Commission"' in bsec
    assert "{document_pages_text}" in bsec and bsec.format(document_pages_text="x")
    assert entity_for("stock exchanges") == "STOCK_EXCHANGE"
    assert entity_for("listed companies") == "LISTED_COMPANY"
    assert entity_for("merchant bankers") == "MERCHANT_BANK"
    assert entity_for("authorized dealers") == "AUTHORIZED_DEALER"  # Bangladesh Bank's kinds are unchanged
    assert entity_for("scheduled banks") == "SCHEDULED_BANK"


def test_bsec_department_is_read_from_the_letterhead():
    from backend.app.modules.institutions.bsec_departments import department_in
    assert department_in("Bangladesh Securities and Exchange Commission Law Division CMRRC Department Regulatory Section") == "CMRRCD"
    assert department_in("বাংলাদেশ সিকিউরিটিজ অ্যান্ড এক্সচেঞ্জ কমিশন সিএমআরআরসি ডিপার্টমেন্ট") == "CMRRCD"
    assert department_in("BSEC Surveillance Department ... Corporate Finance") == "SURVEILLANCE"  # the first one named
    assert department_in("ইন্টারমিডিয়ারিজ ডিপার্টমেন্ট") == "SRMIC"
    assert department_in("Whereas the tenure of the fund shall not be extended") is None


def test_bsec_documents_get_capital_market_categories_and_banks_do_not():
    from backend.app.modules.topics.classify import parse_reply, system_prompt
    from backend.app.modules.topics.taxonomy import topics_for, topics_for_regulator
    bsec = {t.code for t in topics_for_regulator("BSEC")}
    bb = {t.code for t in topics_for_regulator("BB")}
    assert {"CM_MARGIN", "CM_FUNDS", "GOVERNANCE", "OTHER"} <= bsec and "CAPITAL" not in bsec
    assert "CM_MARGIN" not in bb and "CAPITAL" in bb
    assert "CM_MARGIN: margin loans" in system_prompt("BSEC") and "CM_MARGIN" not in system_prompt("BB")
    reply = '{"results": [{"n": 1, "topics": ["CAPITAL", "CM_MARGIN"]}]}'
    assert parse_reply(reply, 1, "BSEC") == {1: ["CM_MARGIN"]}
    assert parse_reply(reply, 1, "BB") == {1: ["CAPITAL"]}
    assert topics_for("margin") == ["CM_MARGIN"]


def test_margin_does_not_match_marginalised():
    import re
    from backend.app.modules.documents.search import whole_word_only, word_regex
    assert whole_word_only("margin")
    assert re.search(word_regex("margin"), "Margin loans and margins", re.I)
    assert not re.search(word_regex("margin"), "financial inclusion of marginalised people", re.I)


def test_bsec_address_stays_bsec_after_its_department_is_known():
    from types import SimpleNamespace
    from backend.app.modules.library import public
    public._OTHER_REGULATORS["inst-bsec"] = "BSEC"
    try:
        doc = SimpleNamespace(institution_id="inst-bsec", reference_number=None, title="Directive", publication_date=None)
        assert public.dept_code(doc, "SURVEILLANCE") == "bsec"
    finally:
        public._OTHER_REGULATORS.pop("inst-bsec", None)


def test_regulators_followed_default_by_institution_type_and_choice():
    from backend.app.modules.audience.kinds import audiences_for
    from backend.app.modules.audience.service import followed_regulators
    assert followed_regulators(None) == ("BB",)
    assert followed_regulators({"institution_type": "CONVENTIONAL_BANK"}) == ("BB",)
    assert followed_regulators({"institution_type": "CONVENTIONAL_BANK", "listed": True}) == ("BB", "BSEC")
    assert followed_regulators({"institution_type": "STOCK_BROKER"}) == ("BB", "BSEC")
    assert followed_regulators({"institution_type": "STOCK_BROKER", "regulators": ["BSEC"]}) == ("BSEC",)
    assert followed_regulators({"regulators": []}) == ()
    assert "LISTED_COMPANY" in audiences_for("ISLAMIC_BANK", True, True)
    assert "LISTED_COMPANY" not in audiences_for("ISLAMIC_BANK", True, False)
    assert audiences_for("MERCHANT_BANK", None) == frozenset({"MERCHANT_BANK"})


def test_institution_kinds_are_grouped_banks_first():
    from backend.app.modules.audience.router import _kinds
    groups = [k.group for k in _kinds()]
    assert groups[0] == "Banks" and "Capital market" in groups
    assert groups == sorted(groups, key=["Banks", "Finance companies", "Capital market", "Other"].index)
    merchant = next(k for k in _kinds() if k.code == "MERCHANT_BANK")
    assert merchant.group == "Capital market" and merchant.listable


def test_daily_email_names_both_regulators_when_bsec_is_in_it():
    from backend.app.modules.alerts.brand import DigestCircular, daily_digest
    bb = DigestCircular(reference="BRPD Circular No. 1", title="Lockers", date="9 Dec 2026", url="u")
    bsec = DigestCircular(reference="BSEC Directive", title="SME board", date="9 Dec 2026", url="u", regulator="BSEC")
    assert daily_digest("https://x", "Wednesday", [bb, bsec, bsec], "u").subject == "3 new documents today: 1 Bangladesh Bank, 2 BSEC"
    assert daily_digest("https://x", "Wednesday", [bb], "u").subject.startswith("1 new Bangladesh Bank circular today")
