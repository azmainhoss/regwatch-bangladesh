"""Yearly lists (owner, 2026-11-28): the holiday list of each year links to the previous and next year's list,
and shows "Ended" once its year is over. A new year's list never "supersedes" the old one."""
import uuid
from datetime import date

import pytest
from httpx import ASGITransport, AsyncClient

from backend.app.database.session import AsyncSessionLocal
from backend.app.main import app
from backend.app.modules.documents.models import Document
from backend.app.modules.relationships.series import has_ended, yearly_item
from backend.app.modules.relationships.status import ENDED, IN_FORCE, bulk_in_force
from backend.app.tests.factories import make_institution, make_user

API = "/api/v1"


def test_yearly_item_reads_year_and_family():
    it = yearly_item("SDAD Circular Letter No. 25: List of Holidays for the Year 2027.", "SDAD Circular Letter No. 25")
    assert (it.series, it.family, it.year) == ("HOLIDAYS", "BANKS", 2027)
    it = yearly_item("DFIM Circular Letter No. 20: List of Holidays for the Year 2026.", "DFIM Circular Letter No. 20/2025")
    assert (it.family, it.year) == ("FINANCE", 2026)
    assert yearly_item("DOS Circular Letter No. 30:Holidays of the year 2020.", "DOS Circular Letter No. 30/2019").year == 2020
    assert yearly_item("BRPD Circular No. 7: Loan classification", "BRPD Circular No. 7") is None
    assert has_ended(yearly_item("Holidays for the year 2025", "DOS 1"), year=2026)
    assert not has_ended(yearly_item("Holidays for the year 2026", "DOS 1"), year=2026)


async def _doc(inst, title, ref, pub):
    async with AsyncSessionLocal() as db:
        d = Document(institution_id=inst.id, title=title, reference_number=ref, publication_date=pub,
                     publication_status="PUBLISHED_MACHINE_VERIFIED", is_synthetic_fixture=False)
        db.add(d)
        await db.commit()
        await db.refresh(d)
        return d


async def test_old_year_ends_and_links_to_next(monkeypatch):
    from backend.app.modules.relationships import series

    monkeypatch.setattr(series, "current_year", lambda: 2091)
    inst = await make_institution()
    tag = uuid.uuid4().hex[:4]
    y89 = await _doc(inst, f"DOS Circular Letter No. {tag}: List of Holidays for the Year 2089.", f"DOS Circular Letter No. {tag}/2088", date(2088, 11, 16))
    y90 = await _doc(inst, f"DOS Circular Letter No. {tag}b: List of Holidays for the Year 2090.", f"DOS Circular Letter No. {tag}b/2089", date(2089, 11, 16))
    y91 = await _doc(inst, f"SDAD Circular Letter No. {tag}c: List of Holidays for the Year 2091.", f"SDAD Circular Letter No. {tag}c", date(2090, 11, 29))
    fin = await _doc(inst, f"DFIM Circular Letter No. {tag}: List of Holidays for the Year 2090.", f"DFIM Circular Letter No. {tag}/2089", date(2089, 11, 18))
    async with AsyncSessionLocal() as db:
        st = await bulk_in_force(db, [y89.id, y90.id, y91.id, fin.id], None)
    assert st[str(y89.id)].status == ENDED and st[str(y89.id)].by.id == y90.id
    assert st[str(y90.id)].status == ENDED and st[str(y90.id)].by.id == y91.id
    assert st[str(y91.id)].status == IN_FORCE  # the current year's list is still in force
    assert st[str(fin.id)].status == ENDED and st[str(fin.id)].by is None  # finance companies' series is separate

    _user, token = await make_user()
    async with AsyncClient(transport=ASGITransport(app=app), base_url="http://test") as c:
        r = (await c.get(f"{API}/relationships/document/{y90.id}/series", headers={"Authorization": f"Bearer {token}"})).json()
    assert r["year"] == 2090 and r["ended"] is True
    assert r["previous"]["id"] == str(y89.id) and r["next"]["id"] == str(y91.id) and r["next"]["year"] == 2091
