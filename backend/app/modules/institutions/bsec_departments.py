"""BSEC documents carry no department in the regulator's list, but page 1 names it in the letterhead
("Law Division / CMRRC Department", "Surveillance Department", "ইন্টারমিডিয়ারিজ ডিপার্টমেন্ট" ...).

`assign_bsec_departments` reads the start of page 1 of every BSEC document that has no department yet,
picks the department named first, and files the document under it (creating the department row the
first time). It runs after each check, next to category sorting, so the Department menu works for BSEC.
"""
import re
from typing import Dict, List, Optional, Tuple

from sqlalchemy import select
from sqlalchemy.ext.asyncio import AsyncSession

from backend.app.core.logging import logger
from backend.app.modules.documents.models import Document, DocumentPage
from backend.app.modules.institutions.models import Institution, InstitutionDepartment

HEADER_CHARS = 800

# code, English name, Bangla name, words that name it in a letterhead. Codes stay clear of Bangladesh
# Bank's (BB already uses CGD and SD).
DEPARTMENTS: List[Tuple[str, str, str, Tuple[str, ...]]] = [
    ("CMRRCD", "Capital Market Regulatory Reforms & Compliance Department", "সিএমআরআরসি ডিপার্টমেন্ট",
     ("CMRRC", "Capital Market Regulatory Reforms", "সিএমআরআরসি", "সিএমআরসি")),
    ("SRMIC", "Market Intermediaries Department", "ইন্টারমিডিয়ারিজ ডিপার্টমেন্ট",
     ("Intermediaries", "Intermediary", "SRMIC", "ইন্টারমিডিয়ারিজ")),
    ("SURVEILLANCE", "Surveillance Department", "সার্ভেইল্যান্স ডিপার্টমেন্ট", ("Surveillance", "সার্ভেইল্যান্স")),
    ("CORPGOV", "Corporate Governance Department", "কর্পোরেট গভর্ন্যান্স ডিপার্টমেন্ট",
     ("Corporate Governance Department", "গভর্ন্যান্স ডিপার্টমেন্ট")),
    ("CORPFIN", "Corporate Finance Department", "কর্পোরেট ফাইন্যান্স ডিপার্টমেন্ট",
     ("Corporate Finance", "Capital Restructuring", "কর্পোরেট ফাইন্যান্স")),
    ("MUTUALFUND", "Investment Management Department (Mutual Funds)", "ইনভেস্টমেন্ট ম্যানেজমেন্ট ডিপার্টমেন্ট",
     ("Investment Management Department", "Mutual Fund Department", "ইনভেস্টমেন্ট ম্যানেজমেন্ট")),
    ("FLD", "Financial Literacy Division", "ফিন্যান্সিয়াল লিটারেসি বিভাগ",
     ("Financial Literacy", "লিটারেসি বিভাগ", "লিটারেসি")),
]
NAMES: Dict[str, str] = {code: name for code, name, _, _ in DEPARTMENTS}


def department_in(text: str) -> Optional[str]:
    """The code of the department the letterhead names first, or None."""
    head = (text or "")[:HEADER_CHARS]
    best: Optional[Tuple[int, str]] = None
    for code, _, _, words in DEPARTMENTS:
        for w in words:
            m = re.search(re.escape(w), head, flags=re.IGNORECASE)
            if m and (best is None or m.start() < best[0]):
                best = (m.start(), code)
    return best[1] if best else None


async def assign_bsec_departments(db: AsyncSession) -> int:
    """Files BSEC documents without a department under the one page 1 names. Returns how many."""
    bsec = (await db.execute(select(Institution).where(Institution.code == "BSEC"))).scalar_one_or_none()
    if bsec is None:
        return 0
    rows = (await db.execute(
        select(Document, DocumentPage.cleaned_text, DocumentPage.raw_text)
        .join(DocumentPage, DocumentPage.document_version_id == Document.current_version_id)
        .where(Document.institution_id == bsec.id, Document.department_id.is_(None), DocumentPage.page_number == 1)
    )).all()
    if not rows:
        return 0
    have = {d.code: d for d in (await db.execute(
        select(InstitutionDepartment).where(InstitutionDepartment.institution_id == bsec.id)
    )).scalars().all()}
    done = 0
    for doc, cleaned, raw in rows:
        code = department_in(cleaned or raw or "")
        if not code:
            continue
        dept = have.get(code)
        if dept is None:
            _, name, name_bn, _ = next(d for d in DEPARTMENTS if d[0] == code)
            dept = InstitutionDepartment(institution_id=bsec.id, code=code, name=name, name_bn=name_bn)
            db.add(dept)
            await db.flush()
            have[code] = dept
        doc.department_id = dept.id
        done += 1
    await db.commit()
    if done:
        logger.info(f"BSEC departments: {done} documents filed.")
    return done
