"""Institution types a reader picks, and which circular audiences each one receives."""
from typing import Dict, FrozenSet, Optional, Tuple

ALL = "ALL"

# Labels used in reasons and on the circular page ("Applies to authorised dealers").
ENTITY_LABELS: Dict[str, str] = {
    "SCHEDULED_BANK": "all scheduled banks",
    "AUTHORIZED_DEALER": "authorised dealers (AD branches)",
    "NBFI": "finance companies (NBFIs)",
    "ISLAMIC_BANK": "Islamic banks",
    "STATE_OWNED_BANK": "state-owned banks",
    "SPECIALIZED_BANK": "specialised banks",
    "FOREIGN_BANK": "foreign banks",
    "PRIVATE_COMMERCIAL_BANK": "private commercial banks",
    "MOBILE_FINANCIAL_SERVICE": "mobile financial services",
    "PAYMENT_SERVICE_PROVIDER": "payment service providers",
    "MONEY_CHANGER": "money changers",
    "OFFSHORE_BANKING_UNIT": "offshore banking units",
    "EXCHANGE_HOUSE": "exchange houses",
    "MICROFINANCE_INSTITUTION": "microfinance institutions",
    "LISTED_COMPANY": "listed companies",
    "STOCK_EXCHANGE": "stock exchanges",
    "STOCK_BROKER": "stock brokers and dealers",
    "MERCHANT_BANK": "merchant banks",
    "ASSET_MANAGER": "asset managers and mutual funds",
    "DEPOSITORY_PARTICIPANT": "depository participants",
}
KNOWN_ENTITIES = frozenset(ENTITY_LABELS)

# code -> (label, "your institution is ..." phrase, audiences, is a bank that can hold an AD licence)
INSTITUTION_TYPES: Dict[str, tuple] = {
    "CONVENTIONAL_BANK": ("Conventional bank", "a conventional bank", {"SCHEDULED_BANK", "PRIVATE_COMMERCIAL_BANK"}, True),
    "ISLAMIC_BANK": ("Islamic bank", "an Islamic bank", {"SCHEDULED_BANK", "ISLAMIC_BANK", "PRIVATE_COMMERCIAL_BANK"}, True),
    "STATE_OWNED_BANK": ("State-owned bank", "a state-owned bank", {"SCHEDULED_BANK", "STATE_OWNED_BANK"}, True),
    "SPECIALIZED_BANK": ("Specialised bank (not scheduled)", "a specialised bank", {"SPECIALIZED_BANK"}, False),
    "FOREIGN_BANK": ("Foreign bank", "a foreign bank", {"SCHEDULED_BANK", "FOREIGN_BANK"}, True),
    "NBFI": ("NBFI / finance company", "a finance company", {"NBFI"}, False),
    "MFS_PSP": ("MFS / payment provider", "a payment or mobile financial service provider", {"MOBILE_FINANCIAL_SERVICE", "PAYMENT_SERVICE_PROVIDER"}, False),
    "MONEY_CHANGER": ("Money changer", "a money changer", {"MONEY_CHANGER"}, False),
    # Capital market (BSEC rules), 9 Dec 2026.
    "MERCHANT_BANK": ("Merchant bank", "a merchant bank", {"MERCHANT_BANK"}, False),
    "STOCK_BROKER": ("Stock broker / dealer", "a stock broker or dealer", {"STOCK_BROKER", "DEPOSITORY_PARTICIPANT"}, False),
    "ASSET_MANAGER": ("Asset manager", "an asset manager", {"ASSET_MANAGER"}, False),
    "LISTED_COMPANY": ("Other listed company", "a listed company", {"LISTED_COMPANY"}, False),
    "AUDITOR": ("Auditor / consultant", "an auditor or consultant", {ALL}, False),
    "COMPANY": ("Company (importer / exporter)", "an importer or exporter", {"AUTHORIZED_DEALER"}, False),
    "OTHER": ("Other", "", set(), False),
}

# How the picker groups the types (banks stay first).
GROUP_OF: Dict[str, str] = {
    "CONVENTIONAL_BANK": "Banks", "ISLAMIC_BANK": "Banks", "STATE_OWNED_BANK": "Banks", "SPECIALIZED_BANK": "Banks",
    "FOREIGN_BANK": "Banks",
    "NBFI": "Finance companies", "MFS_PSP": "Finance companies", "MONEY_CHANGER": "Finance companies",
    "MERCHANT_BANK": "Capital market", "STOCK_BROKER": "Capital market", "ASSET_MANAGER": "Capital market",
    "LISTED_COMPANY": "Capital market",
}
CAPITAL_MARKET_TYPES = frozenset(k for k, g in GROUP_OF.items() if g == "Capital market")
# Types that can themselves be listed on DSE / CSE ("My bank is listed" adds BSEC's rules for listed companies).
LISTABLE_TYPES = frozenset({"CONVENTIONAL_BANK", "ISLAMIC_BANK", "STATE_OWNED_BANK", "FOREIGN_BANK", "NBFI",
                            "MERCHANT_BANK", "STOCK_BROKER", "ASSET_MANAGER", "COMPANY"})

# Regulators a reader can follow for alerts and the daily email.
REGULATORS = ("BB", "BSEC", "NBR")


def default_regulators(kind: Optional[str], listed: Optional[bool]) -> Tuple[str, ...]:
    """Until the reader chooses: Bangladesh Bank for everyone; BSEC too for capital-market types, listed
    institutions and auditors; NBR too for auditors and companies (importers / exporters). Others are offered
    BSEC and NBR on the dashboard."""
    out = ["BB"]
    if kind in CAPITAL_MARKET_TYPES or listed or kind == "AUDITOR":
        out.append("BSEC")
    if kind in ("AUDITOR", "COMPANY"):
        out.append("NBR")
    return tuple(out)


# Workspace (organisation) entity types, for members who have not picked a type themselves.
ORG_TYPE_MAP = {
    "COMMERCIAL_BANK": ("CONVENTIONAL_BANK", True),
    "ISLAMIC_BANK": ("ISLAMIC_BANK", True),
    "NBFI": ("NBFI", False),
    "LAW_FIRM": ("AUDITOR", False),
    "CONSULTING_FIRM": ("AUDITOR", False),
}


def audiences_for(kind: Optional[str], has_ad: Optional[bool], listed: Optional[bool] = False) -> FrozenSet[str]:
    if not kind or kind not in INSTITUTION_TYPES:
        return frozenset()
    out = set(INSTITUTION_TYPES[kind][2])
    if listed and kind in LISTABLE_TYPES:
        out.add("LISTED_COMPANY")
    if has_ad and INSTITUTION_TYPES[kind][3]:
        out |= {"AUTHORIZED_DEALER", "OFFSHORE_BANKING_UNIT"}
    return frozenset(out)
