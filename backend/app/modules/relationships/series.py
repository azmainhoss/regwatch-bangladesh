"""Yearly lists (owner, 2026-11-28): circulars that cover one calendar year, such as "List of Holidays for the Year 2027".

A new year's list does not replace last year's: each one governs only its own year. So they are never linked as
"supersedes". Instead:
- each list links to the previous and the next year's list of the same series (banks and finance companies have
  separate lists: DOS/SDAD for banks, DFIM/FCRPD for finance companies);
- once its year is over (Dhaka time), a list shows "Ended" instead of "In force".
"""
import re
from dataclasses import dataclass
from datetime import datetime
from typing import Dict, Iterable, List, Optional, Tuple
from uuid import UUID
from zoneinfo import ZoneInfo

from sqlalchemy import or_, select
from sqlalchemy.ext.asyncio import AsyncSession

from backend.app.core.config import settings
from backend.app.modules.documents.models import Document

# (series code, label, title pattern with the year as group 1, SQL LIKE patterns to find candidates)
SERIES = [
    ("HOLIDAYS", "Holiday list", re.compile(r"holidays?\s+(?:for|of)\s+the\s+year\s*[-:]?\s*(\d{4})", re.I),
     ("%oliday%year%",)),
]
_FINANCE_DEPTS = re.compile(r"^\s*(DFIM|FCRPD|FID\b)", re.I)


@dataclass(frozen=True)
class YearlyItem:
    series: str
    label: str
    family: str  # BANKS or FINANCE
    year: int


def yearly_item(title: Optional[str], reference: Optional[str]) -> Optional[YearlyItem]:
    for code, label, pattern, _likes in SERIES:
        m = pattern.search(title or "")
        if m:
            family = "FINANCE" if _FINANCE_DEPTS.match(reference or "") else "BANKS"
            return YearlyItem(code, label, family, int(m.group(1)))
    return None


def current_year() -> int:
    return datetime.now(ZoneInfo(settings.MONITOR_TIMEZONE)).year


def has_ended(item: Optional[YearlyItem], year: Optional[int] = None) -> bool:
    return item is not None and item.year < (year or current_year())


async def series_members(db: AsyncSession, item: YearlyItem, visible) -> Dict[int, Document]:
    """{year: circular} of one series and family (the newest circular when a year has two)."""
    likes = next(s[3] for s in SERIES if s[0] == item.series)
    docs = (await db.execute(
        select(Document).where(or_(*[Document.title.ilike(p) for p in likes]), visible)
    )).scalars().all()
    out: Dict[int, Document] = {}
    for d in docs:
        it = yearly_item(d.title, d.reference_number)
        if it is None or it.series != item.series or it.family != item.family:
            continue
        cur = out.get(it.year)
        if cur is None or (d.publication_date or datetime.min.date()) > (cur.publication_date or datetime.min.date()):
            out[it.year] = d
    return out


async def neighbours(db: AsyncSession, doc: Document, visible) -> Tuple[Optional[YearlyItem], Optional[Document], Optional[Document]]:
    """(item, previous year's circular, next year's circular)."""
    item = yearly_item(doc.title, doc.reference_number)
    if item is None:
        return None, None, None
    members = await series_members(db, item, visible)
    return item, members.get(item.year - 1), members.get(item.year + 1)


async def ended_with_next(db: AsyncSession, docs: Iterable[Document], visible) -> Dict[str, Optional[Document]]:
    """{doc id: next year's circular or None} for the yearly lists among `docs` whose year is over."""
    out: Dict[str, Optional[Document]] = {}
    cache: Dict[Tuple[str, str], Dict[int, Document]] = {}
    for d in docs:
        item = yearly_item(d.title, d.reference_number)
        if not has_ended(item):
            continue
        key = (item.series, item.family)
        if key not in cache:
            cache[key] = await series_members(db, item, visible)
        out[str(d.id)] = cache[key].get(item.year + 1)
    return out
