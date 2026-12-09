"""Checker for the Bangladesh Securities and Exchange Commission (sec.gov.bd).

BSEC lists every market rule it issues (directives, orders, notifications, circulars,
guidelines, amendments, rules) in one table on its "Act, Rules and Regulations" page:

    Date of Issue | Subject (link to the PDF) | Download

The page takes GET filters (law_category_id, year), so the regular check asks for this
year only (plus last year in January); the daily full check reads the whole table, about
570 rows back to 2008.

The "Office Order / Circular" page is not used: it holds BSEC's own staff orders.

BSEC reuses generic file names ("Order.pdf", "Directive.pdf") for different documents,
so a row is known by its date, subject and file together (metadata "listing_key"), never
by the file address alone. The same rules as the Bangladesh Bank checker apply otherwise:
its own polite name, one request at a time through its own gate, and anything but a clean
table means "failed, try later", never "nothing new".
"""
import asyncio
import re
from datetime import date, datetime, timezone
from html import unescape
from typing import Dict, List, Optional, Tuple
from urllib.parse import quote, unquote, urlencode, urljoin, urlsplit, urlunsplit
from zoneinfo import ZoneInfo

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
from backend.app.modules.sources.connector.pacing import bsec_request_gate
from backend.app.modules.sources.url_policy import BSEC_HOSTS, DisallowedSourceURL, validate_source_url

MAX_REDIRECTS = 5
REDIRECT_STATUSES = (301, 302, 303, 307, 308)
_SITE_COOKIES = httpx.Cookies()

_BANGLA = re.compile(r"[ঀ-৿]")
_ROW = re.compile(r"<tr[^>]*>(.*?)</tr>", re.DOTALL | re.IGNORECASE)
_CELL = re.compile(r"<td[^>]*>(.*?)</td>", re.DOTALL | re.IGNORECASE)
# The table itself, not the page's CSS (".securities-laws__table td {...}" comes earlier in a <style> block).
_TABLE = re.compile(r"<table\b[^>]*securities-laws__table[^>]*>(.*?)</table>", re.DOTALL | re.IGNORECASE)
_LINK = re.compile(r"""<a\s[^>]*href\s*=\s*["']([^"']+)["'][^>]*>(.*?)</a>""", re.DOTALL | re.IGNORECASE)

# Document type from the first words of the subject, English then Bangla. First match wins
# (guideline before directive: the Bangla for guideline, নির্দেশিকা, starts with the word for directive).
_TYPES: List[Tuple[str, re.Pattern]] = [
    ("AMENDMENT", re.compile(r"^\s*(amendment|corrigendum)\b|সংশোধন", re.IGNORECASE)),
    ("GUIDELINE", re.compile(r"^\s*guidelines?\b|নির্দেশিকা|নীতিমালা", re.IGNORECASE)),
    ("DIRECTIVE", re.compile(r"^\s*(directive|direction)\b|নির্দেশনা|নির্দেশ", re.IGNORECASE)),
    ("ORDER", re.compile(r"^\s*order\b|আদেশ", re.IGNORECASE)),
    ("NOTIFICATION", re.compile(r"^\s*notification\b|প্রজ্ঞাপন", re.IGNORECASE)),
    ("CIRCULAR", re.compile(r"^\s*circular\b|পরিপত্র", re.IGNORECASE)),
    ("RULES", re.compile(r"\b(rules|regulations)\s*,\s*\d{4}|বিধিমালা|প্রবিধানমালা", re.IGNORECASE)),
]


def _clean(cell_html: str) -> str:
    return re.sub(r"\s+", " ", unescape(re.sub(r"<[^>]+>", " ", cell_html))).strip()


def _encode_url(url: str) -> str:
    """Spaces and Bangla letters in BSEC file names, percent-encoded once (already-encoded parts kept)."""
    parts = urlsplit(url)
    path = quote(unquote(parts.path), safe="/-_.~()!*'+,;=@&$")
    return urlunsplit((parts.scheme, parts.netloc, path, parts.query, ""))


def _header(resp, name: str) -> Optional[str]:
    headers = getattr(resp, "headers", None)
    try:
        value = headers.get(name) if headers is not None else None
    except Exception:
        return None
    return value if isinstance(value, str) else None


class BsecConnector(BaseSourceConnector):
    DEFAULT_BASE_URL = "https://www.sec.gov.bd/act-rules-and-regulations"

    def __init__(self, base_url: Optional[str] = None, user_agent: Optional[str] = None):
        self.base_url = validate_source_url(base_url or self.DEFAULT_BASE_URL, hosts=BSEC_HOSTS)
        self.user_agent = user_agent or settings.BB_CRAWLER_USER_AGENT

    def _headers(self) -> Dict[str, str]:
        return {"User-Agent": self.user_agent, "Accept": "text/html,application/pdf,*/*"}

    # ------------------------------------------------------------------ parsing

    @staticmethod
    def parse_date(text: str) -> Optional[date]:
        cleaned = re.sub(r"\s+", " ", (text or "").strip())
        for fmt in ("%B %d, %Y", "%b %d, %Y", "%d %B %Y", "%d/%m/%Y", "%d-%m-%Y", "%Y-%m-%d"):
            try:
                return datetime.strptime(cleaned, fmt).date()
            except ValueError:
                continue
        return None

    @staticmethod
    def infer_type(title: str, file_url: str = "") -> str:
        """From the subject; if that says nothing ("Regarding ..."), from the file name ("Directive_112.pdf")."""
        for kind, pattern in _TYPES:
            if pattern.search(title or ""):
                return kind
        name = unquote(file_url.rsplit("/", 1)[-1]).replace("_", " ").replace("-", " ")
        for kind, pattern in _TYPES:
            if pattern.search(name):
                return kind
        return "OTHER"

    @staticmethod
    def listing_key(pub_date: Optional[date], title: str, file_url: str) -> str:
        """What makes a row "already known": date + subject + file together."""
        words = re.sub(r"\s+", " ", (title or "").strip().lower())
        return f"{pub_date.isoformat() if pub_date else '?'}|{words}|{file_url}"

    @staticmethod
    def classify_listing(status_code: int, html: str) -> Tuple[ListingOutcome, str]:
        low = (html or "").lower()
        if status_code == 429:
            return ListingOutcome.CHALLENGE, "HTTP 429 from the rules list (rate limit)."
        if "cf-browser-verification" in low or "challenge-platform" in low or "what code is in the image" in low:
            return ListingOutcome.CHALLENGE, "Bot check page instead of the rules list."
        if status_code != 200:
            return ListingOutcome.HTTP_ERROR, f"HTTP {status_code} from the rules list."
        m = _TABLE.search(html or "")
        head = m.group(1)[:3000].lower() if m else ""
        if not m or "date of issue" not in head or "subject" not in head:
            return ListingOutcome.NO_TABLE, "Reply has no rules table (Date of Issue | Subject | Download)."
        return ListingOutcome.OK, ""

    def parse_listing_html(self, html: str, page_url: str) -> List[CandidatePublication]:
        """One candidate per table row with a PDF link. Rows without a date or a PDF are skipped."""
        m = _TABLE.search(html or "")
        table = m.group(1) if m else ""
        out: List[CandidatePublication] = []
        seen = set()
        for row in _ROW.findall(table):
            cells = _CELL.findall(row)
            if len(cells) < 2:
                continue
            pub_date = self.parse_date(_clean(cells[0]))
            link = _LINK.search(cells[1]) or (_LINK.search(cells[2]) if len(cells) > 2 else None)
            if not pub_date or not link:
                continue
            href = unescape(link.group(1)).strip()
            if ".pdf" not in href.lower():
                continue
            title = _clean(link.group(2)) or _clean(cells[1])
            if len(title) < 4:
                continue
            try:
                file_url = validate_source_url(_encode_url(urljoin(page_url, href)), upgrade_http=True, hosts=BSEC_HOSTS)
            except DisallowedSourceURL:
                continue
            key = self.listing_key(pub_date, title, file_url)
            if key in seen:
                continue
            seen.add(key)
            out.append(CandidatePublication(
                title=title,
                reference_number=None,  # BSEC numbers are inside the PDF, not on the list
                department_code=None,
                publication_date=pub_date,
                detail_url=page_url,
                file_url=file_url,
                language="Bangla" if _BANGLA.search(title) else "English",
                publication_type=self.infer_type(title, file_url),
                metadata={"listing_key": key, "raw_date": _clean(cells[0]), "relative_href": href},
            ))
        return out

    # ----------------------------------------------------------------- requests

    async def _get(self, client: httpx.AsyncClient, url: str, method: str = "GET") -> httpx.Response:
        """GET/HEAD on sec.gov.bd only, following redirects only within sec.gov.bd, each hop paced."""
        current = validate_source_url(url, upgrade_http=True, hosts=BSEC_HOSTS)
        for _ in range(MAX_REDIRECTS + 1):
            async with bsec_request_gate.slot():
                if method == "HEAD":
                    resp = await client.head(current, headers=self._headers())
                else:
                    resp = await client.get(current, headers=self._headers())
            if getattr(resp, "status_code", None) in REDIRECT_STATUSES:
                location = _header(resp, "location")
                if not location:
                    return resp
                current = validate_source_url(urljoin(current, location), upgrade_http=True, hosts=BSEC_HOSTS)
                continue
            return resp
        raise DisallowedSourceURL(f"Too many redirects while fetching {url}")

    async def _check_listing(self, url: str) -> DiscoveryResult:
        result = DiscoveryResult()
        try:
            async with httpx.AsyncClient(timeout=120.0, follow_redirects=False, cookies=_SITE_COOKIES) as client:
                resp = await self._get(client, url)
            _SITE_COOKIES.update(client.cookies)
        except (httpx.RequestError, httpx.TimeoutException) as err:
            logger.error(f"Network error checking {url}: {err}")
            result.outcome = ListingOutcome.NETWORK_ERROR
            result.errors.append(f"Network error: {type(err).__name__}: {err}")
            return result
        except DisallowedSourceURL as err:
            result.outcome = ListingOutcome.HTTP_ERROR
            result.errors.append(str(err))
            return result

        result.pages_inspected = 1
        status_code = getattr(resp, "status_code", 0)
        html = resp.text if isinstance(getattr(resp, "text", None), str) else ""
        result.status_code = status_code
        result.bytes_received = len(html.encode("utf-8", "replace"))
        outcome, detail = self.classify_listing(status_code, html)
        result.outcome = outcome
        if outcome != ListingOutcome.OK:
            if outcome == ListingOutcome.CHALLENGE:
                result.anti_bot_challenge = AntiBotChallenge(
                    is_blocked=True,
                    challenge_type="RATE_LIMIT_429" if status_code == 429 else "CLOUDFLARE_CHALLENGE",
                    status_code=status_code,
                    details=detail,
                )
            logger.warning(f"BSEC list check of {url} failed: {outcome.value} ({detail})")
            result.errors.append(detail)
            return result
        result.candidate_publications = self.parse_listing_html(html, self.base_url)
        logger.info(f"BSEC list check found {len(result.candidate_publications)} documents on {url}")
        return result

    def year_url(self, year: int) -> str:
        return f"{self.base_url}?{urlencode({'law_id': '', 'law_category_id': '', 'year': str(year), 'keyword': ''})}"

    async def poll_recent(self, today: Optional[date] = None) -> DiscoveryResult:
        """Regular check: this year's rows (and last year's too in January, so late-December items are not missed)."""
        today = today or datetime.now(ZoneInfo(settings.MONITOR_TIMEZONE)).date()
        years = [today.year] + ([today.year - 1] if today.month == 1 else [])
        combined: Optional[DiscoveryResult] = None
        for year in years:
            result = await self._check_listing(self.year_url(year))
            if result.outcome != ListingOutcome.OK:
                return result  # any failed page fails the whole check
            if combined is None:
                combined = result
            else:
                combined.pages_inspected += result.pages_inspected
                combined.bytes_received += result.bytes_received
                combined.candidate_publications = combined.candidate_publications + result.candidate_publications
        return combined

    async def full_reconcile(self) -> DiscoveryResult:
        """Daily double-check: the whole table (every year)."""
        return await self._check_listing(self.base_url)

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
            file_url = validate_source_url(_encode_url(file_url), upgrade_http=True, hosts=BSEC_HOSTS)
        except DisallowedSourceURL as err:
            return problem("DISALLOWED_URL", 0, str(err))

        last: Optional[FetchedFile] = None
        async with httpx.AsyncClient(timeout=60.0, follow_redirects=False, cookies=_SITE_COOKIES) as client:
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
                    if status == 200 and isinstance(content, bytes) and content.startswith(b"%PDF-"):
                        return FetchedFile(
                            url=file_url, content=content,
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
