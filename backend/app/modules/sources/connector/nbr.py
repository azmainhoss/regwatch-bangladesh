"""Checker for the National Board of Revenue (nbr.gov.bd), owner 10 Dec 2026.

NBR keeps its rules in separate lists, one per tax and kind, 40 rows a page, newest first:

    https://nbr.gov.bd/regulations/sros/income-tax-sros/eng        (page 2: .../income-tax-sros/40/eng)
    https://nbr.gov.bd/regulations/gos/vat-gos/eng                 (General Orders)

Each table row is: Sl. | number (link to the PDF) | Date (dd/mm/yyyy) | Description | [Amended by] | Download.

Which lists are read is set by NBR_LISTS (income-tax, vat, customs); the department is the tax (TAX, VAT,
CUSTOMS). Rows dated before NBR_OLDEST_DATE are ignored. Until 14 Dec 2026 that was 1 Dec 2025; since then it is
2000-01-01, so NBR's archive is backfilled like BSEC's: the regular check reads page 1 of each list, the daily check
walks every page, and the hourly checks download the waiting rows a few at a time, newest first.

NBR also posts tax instructions, clarifications and circulars (for example the 10 Dec 2026 instruction on cash
subsidies) only in its "Latest Updates" feed, a single list of everything it uploads, staff orders included. That
feed is read too, keeping only rows that are tax rules (`is_tax_rule`): the regular check reads the newest rows on
the home page, the daily check the whole feed (one page, about 10 MB).

Same rules as the other checkers: our own polite name, one request at a time through NBR's own gate, and
anything but a clean table means "failed, try later", never "nothing new".
"""
import asyncio
import re
import unicodedata
from datetime import date, datetime, timezone
from html import unescape
from typing import Dict, List, Optional, Tuple
from urllib.parse import quote, unquote, urljoin, urlsplit, urlunsplit

import httpx

from backend.app.core.config import settings
from backend.app.core.logging import logger
from backend.app.modules.sources.connector.base import (
    AntiBotChallenge,
    BaseSourceConnector,
    CandidatePublication,
    DiscoveryResult,
    FetchedFile,
    ListingOutcome,
)
from backend.app.modules.sources.connector.pacing import nbr_request_gate
from backend.app.modules.sources.url_policy import NBR_HOSTS, DisallowedSourceURL, validate_source_url

MAX_REDIRECTS = 5
REDIRECT_STATUSES = (301, 302, 303, 307, 308)
PAGE_SIZE = 40
MAX_PAGES = 100  # safety stop for the daily walk (4,000 rows a list; customs SROs alone pass 760)
_SITE_COOKIES = httpx.Cookies()

# (tax setting name, department code, list path, document type)
LISTS: List[Tuple[str, str, str, str]] = [
    ("income-tax", "TAX", "sros/income-tax-sros", "SRO"),
    ("income-tax", "TAX", "gos/income-tax-gos", "GENERAL_ORDER"),
    ("vat", "VAT", "sros/vat-sros", "SRO"),
    ("vat", "VAT", "gos/vat-gos", "GENERAL_ORDER"),
    ("customs", "CUSTOMS", "sros/customs-sros", "SRO"),
    ("customs", "CUSTOMS", "gos/customs-gos", "GENERAL_ORDER"),
]

# "Latest Updates": the home page shows its newest rows, the feed page all of them (owner, 10 Dec 2026).
UPDATES_HOME_URL = "https://nbr.gov.bd/eng"
UPDATES_FEED_URL = "https://nbr.gov.bd/information-library/latest_updates/eng"

_BN = "\u0980-\u09FF"
# A rule, not news: an instruction, clarification or circular ...
_RULE_KIND = re.compile(r"নির্দেশনা|নির্দেশিকা|স্পষ্টীকরণ|ব্যাখ্যা|পরিপত্র|অগ্রিম রুলিং|সময়সীমা বৃদ্ধি|সময় বৃদ্ধি|"
                        r"instruction|clarification|circular", re.IGNORECASE)
# ... about tax, VAT or customs ...
_TAX_WORD = re.compile(
    rf"আয়কর|উৎসে|করদাতা|রিটার্ন|দানকর|ভ্যাট|মূসক|মূল্য সংযোজন|শুল্ক|কাস্টমস|আমদানি|রপ্তানি|ট্যারিফ|এইচ\.?এস|বন্ড|"
    rf"স্ট্যাম্প|ব্যান্ডরোল|(?<![{_BN}])কর(?![{_BN}])|\be?vat\b|customs|income tax|\btax", re.IGNORECASE)
# ... and never about staff or office life.
_STAFF = re.compile(
    r"বদলি|transfer|posting|পদোন্নতি|ছুটি|পিআরএল|বরখাস্ত|নিয়োগ|দিবস|সম্মেলন|প্রশিক্ষণ|training|scholarship|"
    r"tender|দরপত্র|কমিটি|কর্মকর্তা|কর্মচারী|অফিস আদেশ|উপস্থিত|সভা", re.IGNORECASE)
_CUSTOMS_WORD = re.compile(r"কাস্টমস|শুল্ক|আমদানি|রপ্তানি|ট্যারিফ|এইচ\.?এস|বন্ড|customs", re.IGNORECASE)
_VAT_WORD = re.compile(r"ভ্যাট|মূসক|মূল্য সংযোজন|\be?vat\b|স্ট্যাম্প|ব্যান্ডরোল", re.IGNORECASE)
_UPDATES_TABLE = re.compile(r"<table\b[^>]*>(.*?)</table>", re.DOTALL | re.IGNORECASE)


def _nfc(text: str) -> str:
    """NBR writes some Bangla letters as one character and some as two (য় = য + ়): compare in one form."""
    return unicodedata.normalize("NFC", text or "")


for _name in ("_RULE_KIND", "_TAX_WORD", "_STAFF", "_CUSTOMS_WORD", "_VAT_WORD"):
    _p = globals()[_name]
    globals()[_name] = re.compile(_nfc(_p.pattern), _p.flags)


def is_tax_rule(subject: str) -> bool:
    """A Latest Updates row worth reading in: a tax, VAT or customs instruction, clarification or circular."""
    subject = _nfc(subject)
    return bool(_RULE_KIND.search(subject) and _TAX_WORD.search(subject) and not _STAFF.search(subject))


def update_department(subject: str) -> str:
    subject = _nfc(subject)
    if _CUSTOMS_WORD.search(subject):
        return "CUSTOMS"
    if _VAT_WORD.search(subject):
        return "VAT"
    return "TAX"


def update_type(subject: str) -> str:
    subject = _nfc(subject)
    if re.search(_nfc(r"স্পষ্টীকরণ|ব্যাখ্যা|clarification"), subject, re.IGNORECASE):
        return "CLARIFICATION"
    if re.search(_nfc(r"পরিপত্র|circular"), subject, re.IGNORECASE):
        return "CIRCULAR"
    if re.search(_nfc(r"নির্দেশিকা"), subject):
        return "GUIDELINE"
    if re.search(_nfc(r"অগ্রিম রুলিং"), subject):
        return "ADVANCE_RULING"
    if re.search(_nfc(r"সময়সীমা বৃদ্ধি|সময় বৃদ্ধি"), subject):
        return "NOTICE"
    return "INSTRUCTION"


_BANGLA = re.compile(r"[ঀ-৿]")
_TABLE = re.compile(r"<table\b[^>]*data-toggle=[\"']table[\"'][^>]*>(.*?)</table>", re.DOTALL | re.IGNORECASE)
_ROW = re.compile(r"<tr[^>]*>(.*?)</tr>", re.DOTALL | re.IGNORECASE)
_CELL = re.compile(r"<td[^>]*>(.*?)</td>", re.DOTALL | re.IGNORECASE)
_HEAD = re.compile(r"<th[^>]*>(.*?)</th>", re.DOTALL | re.IGNORECASE)
_LINK = re.compile(r"""<a\s[^>]*href\s*=\s*["']([^"']+)["'][^>]*>(.*?)</a>""", re.DOTALL | re.IGNORECASE)
_BN_DIGITS = str.maketrans("০১২৩৪৫৬৭৮৯", "0123456789")


def _clean(cell_html: str) -> str:
    return re.sub(r"\s+", " ", unescape(re.sub(r"<[^>]+>", " ", cell_html))).strip()


def _encode_url(url: str) -> str:
    """Spaces, commas and Bangla letters in NBR file names, percent-encoded once."""
    parts = urlsplit(url)
    path = quote(unquote(parts.path), safe="/-_.~()!*'+;=@&$")
    return urlunsplit((parts.scheme, parts.netloc, path, parts.query, ""))


def _header(resp, name: str) -> Optional[str]:
    headers = getattr(resp, "headers", None)
    try:
        value = headers.get(name) if headers is not None else None
    except Exception:
        return None
    return value if isinstance(value, str) else None


def oldest_date() -> date:
    try:
        return date.fromisoformat(str(settings.NBR_OLDEST_DATE))
    except ValueError:
        return date(2025, 12, 1)


def enabled_lists() -> List[Tuple[str, str, str, str]]:
    wanted = {w.strip().lower() for w in str(settings.NBR_LISTS or "").split(",") if w.strip()}
    return [entry for entry in LISTS if entry[0] in wanted]


class NbrConnector(BaseSourceConnector):
    DEFAULT_BASE_URL = "https://nbr.gov.bd/regulations"

    def __init__(self, base_url: Optional[str] = None, user_agent: Optional[str] = None):
        self.base_url = validate_source_url(base_url or self.DEFAULT_BASE_URL, hosts=NBR_HOSTS).rstrip("/")
        self.user_agent = user_agent or settings.BB_CRAWLER_USER_AGENT

    def _headers(self) -> Dict[str, str]:
        return {"User-Agent": self.user_agent, "Accept": "text/html,application/pdf,*/*"}

    def list_url(self, path: str, offset: int = 0) -> str:
        return f"{self.base_url}/{path}/{offset}/eng" if offset else f"{self.base_url}/{path}/eng"

    # ------------------------------------------------------------------ parsing

    @staticmethod
    def parse_date(text: str) -> Optional[date]:
        cleaned = (text or "").strip().translate(_BN_DIGITS)
        for fmt in ("%d/%m/%Y", "%d-%m-%Y", "%d.%m.%Y", "%Y-%m-%d"):
            try:
                return datetime.strptime(cleaned, fmt).date()
            except ValueError:
                continue
        return None

    @staticmethod
    def classify_listing(status_code: int, html: str) -> Tuple[ListingOutcome, str]:
        low = (html or "").lower()
        if status_code == 429:
            return ListingOutcome.CHALLENGE, "HTTP 429 from the NBR list (rate limit)."
        if "cf-browser-verification" in low or "challenge-platform" in low:
            return ListingOutcome.CHALLENGE, "Bot check page instead of the NBR list."
        if status_code != 200:
            return ListingOutcome.HTTP_ERROR, f"HTTP {status_code} from the NBR list."
        m = _TABLE.search(html or "")
        heads = [_clean(h).lower() for h in _HEAD.findall(m.group(1))] if m else []
        if not m or "date" not in heads or "description" not in heads:
            return ListingOutcome.NO_TABLE, "Reply has no NBR table (No. | Date | Description | Download)."
        return ListingOutcome.OK, ""

    def parse_listing_html(self, html: str, page_url: str, department: str, doc_type: str) -> List[CandidatePublication]:
        """One candidate per row with a PDF link and a date. Rows older than NBR_OLDEST_DATE are left out."""
        m = _TABLE.search(html or "")
        table = m.group(1) if m else ""
        cutoff = oldest_date()
        out: List[CandidatePublication] = []
        seen = set()
        for row in _ROW.findall(table):
            cells = _CELL.findall(row)
            if len(cells) < 4:
                continue
            link = _LINK.search(cells[1]) or _LINK.search(cells[-1])
            pub_date = self.parse_date(_clean(cells[2]))
            if not link or not pub_date or pub_date < cutoff:
                continue
            href = unescape(link.group(1)).strip()
            if ".pdf" not in href.lower():
                continue
            number = _clean(link.group(2)) or _clean(cells[1])
            title = _clean(cells[3]) or number
            try:
                file_url = validate_source_url(_encode_url(urljoin(page_url, href)), upgrade_http=True, hosts=NBR_HOSTS)
            except DisallowedSourceURL:
                continue
            if file_url in seen:
                continue
            seen.add(file_url)
            out.append(CandidatePublication(
                title=title,
                reference_number=number[:200] if number else None,
                department_code=department,
                publication_date=pub_date,
                detail_url=page_url,
                file_url=file_url,
                language="Bangla" if _BANGLA.search(title) else "English",
                publication_type=doc_type,
                metadata={"listing_key": f"{department}|{doc_type}|{file_url}", "raw_date": _clean(cells[2]),
                          "nbr_list": page_url},
            ))
        return out

    @staticmethod
    def updates_table(html: str) -> Optional[str]:
        """The Latest Updates table: headers Sl. | Subject | Issue(s) Date | Download."""
        for m in _UPDATES_TABLE.finditer(html or ""):
            heads = " ".join(_clean(h).lower() for h in _HEAD.findall(m.group(1)))
            if "subject" in heads and "date" in heads and "download" in heads:
                return m.group(1)
        return None

    def parse_updates_html(self, html: str, page_url: str) -> List[CandidatePublication]:
        """Tax rules from the Latest Updates table; staff orders and anything before NBR_OLDEST_DATE left out."""
        # NBR leaves an old serial cell commented out in every row: drop comments before counting cells.
        table = re.sub(r"<!--.*?-->", "", self.updates_table(html) or "", flags=re.DOTALL)
        cutoff = oldest_date()
        wanted = {d for _t, d, _p, _k in enabled_lists()}
        out: List[CandidatePublication] = []
        seen = set()
        for row in _ROW.findall(table):
            cells = _CELL.findall(row)
            if len(cells) < 4:
                continue
            subject = _clean(cells[1])
            pub_date = self.parse_date(_clean(cells[2]))
            link = _LINK.search(cells[3])
            if not subject or not pub_date or pub_date < cutoff or not link or not is_tax_rule(subject):
                continue
            department = update_department(subject)
            if department not in wanted:
                continue
            href = unescape(link.group(1)).strip()
            if ".pdf" not in href.lower():
                continue
            try:
                file_url = validate_source_url(_encode_url(urljoin(page_url, href)), upgrade_http=True, hosts=NBR_HOSTS)
            except DisallowedSourceURL:
                continue
            if file_url in seen:
                continue
            seen.add(file_url)
            doc_type = update_type(subject)
            out.append(CandidatePublication(
                title=subject,
                reference_number=None,
                department_code=department,
                publication_date=pub_date,
                detail_url=UPDATES_FEED_URL,
                file_url=file_url,
                language="Bangla" if _BANGLA.search(subject) else "English",
                publication_type=doc_type,
                metadata={"listing_key": f"UPDATES|{file_url}", "raw_date": _clean(cells[2]),
                          "nbr_list": UPDATES_FEED_URL},
            ))
        return out

    @staticmethod
    def _page_rows(html: str) -> Tuple[int, List[date]]:
        """(table rows on the page, the dates that could be read)."""
        m = _TABLE.search(html or "")
        rows, dates = 0, []
        for row in _ROW.findall(m.group(1) if m else ""):
            cells = _CELL.findall(row)
            if len(cells) >= 4:
                rows += 1
                d = NbrConnector.parse_date(_clean(cells[2]))
                if d:
                    dates.append(d)
        return rows, dates

    # ----------------------------------------------------------------- requests

    async def _get(self, client: httpx.AsyncClient, url: str) -> httpx.Response:
        """GET on nbr.gov.bd only, following redirects only within nbr.gov.bd, each hop paced."""
        current = validate_source_url(url, upgrade_http=True, hosts=NBR_HOSTS)
        for _ in range(MAX_REDIRECTS + 1):
            async with nbr_request_gate.slot():
                resp = await client.get(current, headers=self._headers())
            if getattr(resp, "status_code", None) in REDIRECT_STATUSES:
                location = _header(resp, "location")
                if not location:
                    return resp
                current = validate_source_url(urljoin(current, location), upgrade_http=True, hosts=NBR_HOSTS)
                continue
            return resp
        raise DisallowedSourceURL(f"Too many redirects while fetching {url}")

    async def _read_page(self, url: str, updates: bool = False) -> Tuple[DiscoveryResult, str]:
        result = DiscoveryResult()
        try:
            async with httpx.AsyncClient(timeout=120.0, follow_redirects=False, cookies=_SITE_COOKIES) as client:
                resp = await self._get(client, url)
            _SITE_COOKIES.update(client.cookies)
        except (httpx.RequestError, httpx.TimeoutException) as err:
            logger.error(f"Network error checking {url}: {err}")
            result.outcome = ListingOutcome.NETWORK_ERROR
            result.errors.append(f"Network error: {type(err).__name__}: {err}")
            return result, ""
        except DisallowedSourceURL as err:
            result.outcome = ListingOutcome.HTTP_ERROR
            result.errors.append(str(err))
            return result, ""
        result.pages_inspected = 1
        status_code = getattr(resp, "status_code", 0)
        html = resp.text if isinstance(getattr(resp, "text", None), str) else ""
        result.status_code = status_code
        result.bytes_received = len(html.encode("utf-8", "replace"))
        outcome, detail = self.classify_listing(status_code, html)
        if updates and outcome == ListingOutcome.NO_TABLE:
            outcome, detail = (ListingOutcome.OK, "") if self.updates_table(html) is not None else (
                ListingOutcome.NO_TABLE, "Reply has no NBR Latest Updates table (Subject | Date | Download).")
        result.outcome = outcome
        if outcome != ListingOutcome.OK:
            if outcome == ListingOutcome.CHALLENGE:
                result.anti_bot_challenge = AntiBotChallenge(
                    is_blocked=True,
                    challenge_type="RATE_LIMIT_429" if status_code == 429 else "CLOUDFLARE_CHALLENGE",
                    status_code=status_code, details=detail,
                )
            logger.warning(f"NBR list check of {url} failed: {outcome.value} ({detail})")
            result.errors.append(detail)
        return result, html

    async def _check(self, pages_per_list: int) -> DiscoveryResult:
        """Reads each enabled list; stops a list early once a whole page is older than NBR_OLDEST_DATE.
        Any failed page fails the whole check."""
        combined = DiscoveryResult()
        combined.outcome = ListingOutcome.OK
        cutoff = oldest_date()
        for _tax, department, path, doc_type in enabled_lists():
            for page in range(pages_per_list):
                url = self.list_url(path, page * PAGE_SIZE)
                result, html = await self._read_page(url)
                if result.outcome != ListingOutcome.OK:
                    return result
                combined.pages_inspected += 1
                combined.bytes_received += result.bytes_received
                combined.status_code = result.status_code
                combined.candidate_publications = combined.candidate_publications + self.parse_listing_html(
                    html, url, department, doc_type)
                rows, dates = self._page_rows(html)
                if rows < PAGE_SIZE or not any(d >= cutoff for d in dates):
                    break  # last page, or the list has gone past the oldest date we keep
        # Instructions, clarifications and circulars: only in the Latest Updates feed.
        updates_url = UPDATES_FEED_URL if pages_per_list > 1 else UPDATES_HOME_URL
        result, html = await self._read_page(updates_url, updates=True)
        if result.outcome != ListingOutcome.OK:
            return result
        combined.pages_inspected += 1
        combined.bytes_received += result.bytes_received
        known = {c.file_url for c in combined.candidate_publications}
        combined.candidate_publications = combined.candidate_publications + [
            c for c in self.parse_updates_html(html, updates_url) if c.file_url not in known]
        logger.info(f"NBR check found {len(combined.candidate_publications)} documents on {combined.pages_inspected} pages")
        return combined

    async def poll_recent(self) -> DiscoveryResult:
        """Regular check: page 1 of each list (40 newest rows each)."""
        return await self._check(pages_per_list=1)

    async def full_reconcile(self) -> DiscoveryResult:
        """Daily double-check: every page back to NBR_OLDEST_DATE."""
        return await self._check(pages_per_list=MAX_PAGES)

    async def discover_publications(self, max_pages: int = 1, mode: str = "poll") -> DiscoveryResult:
        if mode == "reconcile":
            return await self.full_reconcile()
        return await self.poll_recent()

    # ---------------------------------------------------------------- downloads

    async def fetch_document(self, file_url: str, max_retries: int = 3, backoff_base_seconds: float = 1.0) -> FetchedFile:
        """Downloads one PDF (paced). Only real PDF bytes count; anything else says why it failed."""
        def problem(kind: str, status: int, details: str, blocked: bool = False) -> FetchedFile:
            return FetchedFile(url=file_url, challenge=AntiBotChallenge(
                is_blocked=blocked, challenge_type=kind, status_code=status, details=details))

        try:
            file_url = validate_source_url(_encode_url(file_url), upgrade_http=True, hosts=NBR_HOSTS)
        except DisallowedSourceURL as err:
            return problem("DISALLOWED_URL", 0, str(err))

        last: Optional[FetchedFile] = None
        async with httpx.AsyncClient(timeout=90.0, follow_redirects=False, cookies=_SITE_COOKIES) as client:
            for attempt in range(max_retries):
                try:
                    resp = await self._get(client, file_url)
                except DisallowedSourceURL as err:
                    return problem("DISALLOWED_URL", 0, str(err))
                except (httpx.RequestError, httpx.TimeoutException) as err:
                    last = problem("NETWORK_EXCEPTION", 0, f"Network exception downloading file: {err}")
                else:
                    status = getattr(resp, "status_code", 0)
                    content = getattr(resp, "content", b"")
                    if status == 200 and isinstance(content, bytes) and content.lstrip()[:5] == b"%PDF-":
                        return FetchedFile(
                            url=file_url, content=content.lstrip(),
                            etag=_header(resp, "etag"), last_modified=_header(resp, "last-modified"),
                            fetched_at=datetime.now(timezone.utc),
                        )
                    text = resp.text if isinstance(getattr(resp, "text", None), str) else ""
                    challenge = self.detect_anti_bot_challenge(text, status)
                    if challenge:
                        return FetchedFile(url=file_url, challenge=challenge)
                    if status == 200:
                        return problem("INVALID_CONTENT_TYPE", status, "The link did not return a PDF.")
                    if status not in (500, 502, 503, 504):
                        return problem("HTTP_ERROR", status, f"Download failed with HTTP status {status}")
                    last = problem("HTTP_SERVER_ERROR", status, f"Transient HTTP {status} error from source.")
                if attempt < max_retries - 1:
                    await asyncio.sleep(backoff_base_seconds * (2 ** attempt))
        return last or problem("MAX_RETRIES_EXCEEDED", 0, f"Failed to download after {max_retries} attempts.")

    async def download_document(self, file_url: str) -> Tuple[Optional[bytes], Optional[AntiBotChallenge]]:
        fetched = await self.fetch_document(file_url)
        return fetched.content, fetched.challenge
