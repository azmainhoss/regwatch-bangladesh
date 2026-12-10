"""NBR (nbr.gov.bd) as a source: add it switched off, see what the checker would find, import, switch on.

    python backend/scripts/nbr_source.py add        # NBR institution, departments (TAX, VAT, CUSTOMS), source off
    python backend/scripts/nbr_source.py dry-run    # read the lists in NBR_LISTS back to NBR_OLDEST_DATE, 2 sample PDFs
    python backend/scripts/nbr_source.py import     # put those documents in the library now (source stays as it is)
    python backend/scripts/nbr_source.py on|off     # switch the hourly check on or off

"add" is safe to run again. "dry-run" writes nothing. Only rows dated on or after NBR_OLDEST_DATE are ever read in.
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
from backend.app.modules.institutions.models import Institution, InstitutionDepartment  # noqa: E402
from backend.app.modules.sources.connector.base import ListingOutcome  # noqa: E402
from backend.app.modules.sources.connector.nbr import NbrConnector, oldest_date  # noqa: E402
from backend.app.modules.sources.models import Source, SourceRun  # noqa: E402

CODE = "NBR"
SOURCE_NAME = "NBR SROs and General Orders"
DEPARTMENTS = [
    ("TAX", "Income Tax", "আয়কর"),
    ("VAT", "VAT", "মূল্য সংযোজন কর (মূসক)"),
    ("CUSTOMS", "Customs", "কাস্টমস"),
]


async def add() -> None:
    async with AsyncSessionLocal() as db:
        inst = (await db.execute(select(Institution).where(Institution.code == CODE))).scalars().first()
        if inst is None:
            inst = Institution(
                code=CODE, name="National Board of Revenue", name_bn="জাতীয় রাজস্ব বোর্ড",
                website_url="https://nbr.gov.bd", is_active=True,
            )
            db.add(inst)
            await db.flush()
            print("Added institution NBR.")
        have = set((await db.execute(
            select(InstitutionDepartment.code).where(InstitutionDepartment.institution_id == inst.id))).scalars().all())
        for code, name, name_bn in DEPARTMENTS:
            if code not in have:
                db.add(InstitutionDepartment(institution_id=inst.id, code=code, name=name, name_bn=name_bn))
                print(f"Added department {code}.")
        src = (await db.execute(select(Source).where(Source.institution_id == inst.id))).scalars().first()
        if src is None:
            db.add(Source(
                institution_id=inst.id, name=SOURCE_NAME, source_type="WEB_CRAWLER", monitoring_method="POLLING_HTTP",
                base_url=NbrConnector.DEFAULT_BASE_URL, polling_frequency_minutes=60, config={"connector": "nbr"},
                is_active=False,
            ))
            print("Added source (switched off).")
        else:
            print(f"Source already there (switched {'on' if src.is_active else 'off'}).")
        await db.commit()


async def _source_id():
    async with AsyncSessionLocal() as db:
        src = (await db.execute(
            select(Source).join(Institution, Institution.id == Source.institution_id).where(Institution.code == CODE)
        )).scalars().first()
        if src is None:
            sys.exit("No NBR source yet: run 'add' first.")
        return src.id


async def switch(on: bool) -> None:
    source_id = await _source_id()
    async with AsyncSessionLocal() as db:
        src = await db.get(Source, source_id)
        src.is_active = on
        await db.commit()
    print(f"NBR source switched {'on' if on else 'off'}.")


async def import_recent() -> None:
    from backend.app.modules.sources.service import source_monitoring_service as svc

    source_id = await _source_id()
    found = await NbrConnector().full_reconcile()
    if found.outcome != ListingOutcome.OK:
        sys.exit(f"List check failed: {found.outcome.value} {found.errors}")
    async with AsyncSessionLocal() as db:
        src = await db.get(Source, source_id)
        run = SourceRun(source_id=source_id, run_type="MANUAL_IMPORT", status="STARTED")
        db.add(run)
        await db.commit()
        await db.refresh(run)
        run = await svc._record_discovery_result(db, src, run, found)
        print(f"Since {oldest_date()}: {len(found.candidate_publications)} on the lists, "
              f"{run.valid_documents_discovered} new, {run.duplicate_count} already known.")
    async with AsyncSessionLocal() as db:
        result = await svc.execute_backfill_batch(db, source_id, batch_size=500)
    print(f"Imported {result.get('successful', 0)}, same file already stored {result.get('duplicates', 0)}, "
          f"failed {result.get('failed', 0)}.")


async def dry_run() -> None:
    connector = NbrConnector()
    result = await connector.full_reconcile()
    print(f"Outcome: {result.outcome.value}  pages {result.pages_inspected}  {result.bytes_received:,} bytes")
    if result.outcome != ListingOutcome.OK:
        print("Errors:", result.errors)
        return
    rows = result.candidate_publications
    print(f"Documents since {oldest_date()}: {len(rows)}")
    print("By department and type:", dict(Counter(f"{r.department_code} {r.publication_type}" for r in rows)))
    print("By language:", dict(Counter(r.language for r in rows)))
    for r in sorted(rows, key=lambda r: r.publication_date, reverse=True)[:12]:
        print(f"  {r.publication_date}  {r.department_code:<4} {(r.reference_number or '')[:28]:<28} {r.title[:70]}")
    print("\nSample downloads:")
    for r in rows[:2]:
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
    elif cmd == "import":
        asyncio.run(import_recent())
    elif cmd in ("on", "off"):
        asyncio.run(switch(cmd == "on"))
    else:
        sys.exit(__doc__)
