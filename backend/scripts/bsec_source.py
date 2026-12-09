"""BSEC (sec.gov.bd) as a source: add it switched off, or see what the checker would find.

    python backend/scripts/bsec_source.py add       # BSEC institution + source, is_active = False
    python backend/scripts/bsec_source.py dry-run   # read the full rules list, download 3 sample PDFs
    python backend/scripts/bsec_source.py on|off    # switch the source's scheduled checks on or off
    python backend/scripts/bsec_source.py import-year [YEAR]   # import one year's documents now (default: this year)

"add" is safe to run again: it only creates what is missing and never switches the source on.
"dry-run" writes nothing to the database; it only reads sec.gov.bd (one request at a time, 10 s apart).
While the source is off the scheduler never checks it. "import-year" puts that year's documents in the library
(seen on the site) without switching the source on. BSEC is in ALERTS_QUIET_INSTITUTIONS, so its documents never
send a "new circular" alert and never go in the daily email.
"""
import asyncio
import os
import sys
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
os.chdir(ROOT)
sys.path.insert(0, str(ROOT))

from sqlalchemy import select  # noqa: E402

import backend.app.database.models  # noqa: E402,F401
from backend.app.database.session import AsyncSessionLocal  # noqa: E402
from backend.app.modules.institutions.models import Institution  # noqa: E402
from backend.app.modules.sources.connector.base import ListingOutcome  # noqa: E402
from backend.app.modules.sources.connector.bsec import BsecConnector  # noqa: E402
from backend.app.modules.sources.models import Source  # noqa: E402

CODE = "BSEC"
SOURCE_NAME = "BSEC Act, Rules and Regulations"


async def add() -> None:
    async with AsyncSessionLocal() as db:
        inst = (await db.execute(select(Institution).where(Institution.code == CODE))).scalars().first()
        if inst is None:
            inst = Institution(
                code=CODE,
                name="Bangladesh Securities and Exchange Commission",
                name_bn="বাংলাদেশ সিকিউরিটিজ অ্যান্ড এক্সচেঞ্জ কমিশন",
                website_url="https://www.sec.gov.bd",
                is_active=True,
            )
            db.add(inst)
            await db.flush()
            print("Added institution BSEC.")
        src = (await db.execute(select(Source).where(Source.institution_id == inst.id))).scalars().first()
        if src is None:
            db.add(Source(
                institution_id=inst.id,
                name=SOURCE_NAME,
                source_type="WEB_CRAWLER",
                monitoring_method="POLLING_HTTP",
                base_url=BsecConnector.DEFAULT_BASE_URL,
                polling_frequency_minutes=60,
                config={"connector": "bsec"},
                is_active=False,
            ))
            print("Added source (switched off).")
        else:
            print(f"Source already there (switched {'on' if src.is_active else 'off'}).")
        await db.commit()


async def switch(on: bool) -> None:
    async with AsyncSessionLocal() as db:
        src = (await db.execute(
            select(Source).join(Institution, Institution.id == Source.institution_id).where(Institution.code == CODE)
        )).scalars().first()
        if src is None:
            sys.exit("No BSEC source yet: run 'add' first.")
        src.is_active = on
        await db.commit()
        print(f"BSEC source switched {'on' if on else 'off'}.")


async def _source_id():
    async with AsyncSessionLocal() as db:
        src = (await db.execute(
            select(Source).join(Institution, Institution.id == Source.institution_id).where(Institution.code == CODE)
        )).scalars().first()
        if src is None:
            sys.exit("No BSEC source yet: run 'add' first.")
        return src.id


async def import_year(year: int) -> None:
    from datetime import date
    from backend.app.modules.sources.service import source_monitoring_service as svc

    source_id = await _source_id()
    connector = BsecConnector()
    found = await connector._check_listing(connector.year_url(year))
    if found.outcome != ListingOutcome.OK:
        sys.exit(f"List check failed: {found.outcome.value} {found.errors}")
    async with AsyncSessionLocal() as db:
        src = await db.get(Source, source_id)
        from backend.app.modules.sources.models import SourceRun
        run = SourceRun(source_id=source_id, run_type="MANUAL_IMPORT", status="STARTED")
        db.add(run)
        await db.commit()
        await db.refresh(run)
        run = await svc._record_discovery_result(db, src, run, found)
        print(f"{year}: {len(found.candidate_publications)} on the list, {run.valid_documents_discovered} new, "
              f"{run.duplicate_count} already known.")
    async with AsyncSessionLocal() as db:
        result = await svc.execute_backfill_batch(db, source_id, batch_size=500, year=year)
    print(f"Imported {result.get('successful', 0)}, same file already stored {result.get('duplicates', 0)}, "
          f"failed {result.get('failed', 0)}.")
    for d in result.get("ingested_documents", [])[:50]:
        print("  ", d.get("title", "")[:100] if isinstance(d, dict) else d)


async def dry_run() -> None:
    connector = BsecConnector()
    result = await connector.full_reconcile()
    print(f"Outcome: {result.outcome.value}  HTTP {result.status_code}  {result.bytes_received:,} bytes")
    if result.outcome != ListingOutcome.OK:
        print("Errors:", result.errors)
        return
    rows = result.candidate_publications
    print(f"Documents on the list: {len(rows)}")
    print("By type:", dict(Counter(r.publication_type for r in rows).most_common()))
    print("By language:", dict(Counter(r.language for r in rows)))
    years = Counter(r.publication_date.year for r in rows)
    print("By year:", ", ".join(f"{y}: {years[y]}" for y in sorted(years, reverse=True)))
    names = Counter(r.file_url.rsplit("/", 1)[-1] for r in rows)
    reused = {n: c for n, c in names.items() if c > 1}
    print(f"File names used by more than one row: {len(reused)}", dict(sorted(reused.items(), key=lambda x: -x[1])[:8]))
    print("\nNewest 15:")
    for r in rows[:15]:
        print(f"  {r.publication_date}  {r.publication_type:<12} {r.title[:95]}")

    recent = await connector.poll_recent()
    print(f"\nRegular check (this year only): {recent.outcome.value}, {len(recent.candidate_publications)} documents")

    print("\nSample downloads:")
    for r in rows[:3]:
        fetched = await connector.fetch_document(r.file_url)
        if fetched.content:
            print(f"  OK   {len(fetched.content):>9,} bytes  {r.file_url}")
        else:
            print(f"  FAIL {fetched.challenge.challenge_type}: {fetched.challenge.details}  {r.file_url}")


if __name__ == "__main__":
    cmd = sys.argv[1] if len(sys.argv) > 1 else ""
    if cmd == "add":
        asyncio.run(add())
    elif cmd == "dry-run":
        asyncio.run(dry_run())
    elif cmd == "import-year":
        from datetime import date as _date
        asyncio.run(import_year(int(sys.argv[2]) if len(sys.argv) > 2 else _date.today().year))
    elif cmd in ("on", "off"):
        asyncio.run(switch(cmd == "on"))
    else:
        sys.exit(__doc__)
