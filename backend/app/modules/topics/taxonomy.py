"""The fixed list of subject categories a circular can belong to.

A circular can sit in several categories at once (they are not mutually exclusive). The list is
fixed in code so filters, search and the classifier always agree on the names.

`words` are the short forms and plain phrases bank staff type when they look for the subject. Search
uses them too: typing "ECL" also finds circulars that only say "expected credit loss".
"""
from typing import Dict, List, NamedTuple, Tuple


class Topic(NamedTuple):
    code: str
    label: str
    hint: str  # what belongs here, for the classifier
    words: Tuple[str, ...] = ()
    regulators: Tuple[str, ...] = ("BB",)  # whose documents may get it


BOTH = ("BB", "BSEC")
REGULATOR_CODES = ("BB", "BSEC", "NBR")
ALL_REGULATORS = REGULATOR_CODES


TOPICS: List[Topic] = [
    Topic("ECL", "Expected credit loss (ECL)", "IFRS 9 expected credit loss, staging of loans, ECL models and provisioning under IFRS 9",
          ("ECL", "expected credit loss", "IFRS 9", "IFRS-9")),
    Topic("PROVISION", "Loan classification and provisioning", "loan classification (SMA, SS, DF, BL), provisioning rates, specific and general provision",
          ("provision", "provisioning", "loan classification", "classified loan", "SMA", "bad loan", "শ্রেণীকরণ", "প্রভিশন", "সঞ্চিতি")),
    Topic("DEFAULT_LOANS", "Rescheduling, write-off and default loans", "rescheduling, restructuring, write-off, exit, recovery of defaulted or stressed loans",
          ("reschedule", "rescheduling", "restructuring", "write-off", "write off", "defaulter", "default loan", "NPL", "non-performing", "পুনঃতফসিল", "অবলোপন", "খেলাপি")),
    Topic("CAPITAL", "Capital adequacy (Basel)", "capital adequacy ratio, Basel III, CRAR, capital buffers, leverage ratio, ICAAP, SRP",
          ("capital adequacy", "CRAR", "Basel", "CAR", "leverage ratio", "ICAAP", "capital conservation buffer", "মূলধন")),
    Topic("LIQUIDITY", "Liquidity, CRR and SLR", "cash reserve ratio, statutory liquidity ratio, LCR, NSFR, ADR/IDR, liquidity support",
          ("CRR", "SLR", "LCR", "NSFR", "ADR", "IDR", "liquidity", "cash reserve", "advance deposit ratio", "তারল্য")),
    Topic("INTEREST_RATE", "Interest rates and pricing", "lending and deposit interest rates, SMART rate, rate caps, spread, pricing of loans",
          ("interest rate", "SMART", "lending rate", "deposit rate", "spread", "rate of interest", "সুদহার")),
    Topic("CREDIT", "Lending and credit risk", "general credit policy, large loans, single borrower limit, credit risk management, loan approval, collateral",
          ("credit risk", "large loan", "single borrower", "exposure limit", "collateral", "credit policy", "loan", "ঋণ")),
    Topic("SME_AGRI", "SME, agriculture and refinance schemes", "CMSME, SME finance, agricultural and rural credit, refinance and stimulus schemes, women entrepreneurs",
          ("SME", "CMSME", "MSME", "agricultural credit", "agri", "refinance", "stimulus", "কৃষি", "এসএমই", "পুনঃঅর্থায়ন")),
    Topic("GREEN", "Green and sustainable finance", "green banking, sustainable finance, climate risk, ESG, environmental risk management",
          ("green", "sustainable finance", "climate", "ESG", "environmental risk", "সবুজ", "টেকসই"), BOTH),
    Topic("FOREX", "Foreign exchange and remittance", "foreign exchange transactions, exchange rate, FX accounts, inward remittance, outward remittance, nostro, exchange houses",
          ("foreign exchange", "FX", "forex", "remittance", "exchange rate", "nostro", "foreign currency", "বৈদেশিক মুদ্রা", "রেমিট্যান্স")),
    Topic("TRADE", "Import, export and trade", "import and export payments, LC, export retention quota, EDF, trade finance, deferred payment",
          ("import", "export", "LC", "letter of credit", "ERQ", "EDF", "trade finance", "আমদানি", "রপ্তানি")),
    Topic("AML", "AML, CFT and KYC", "anti money laundering, combating terrorist financing, KYC/CDD, STR/CTR, sanctions screening (often BFIU)",
          ("AML", "CFT", "KYC", "CDD", "money laundering", "terrorist financing", "STR", "CTR", "BFIU", "sanctions", "মানিলন্ডারিং"), BOTH),
    Topic("PAYMENTS", "Payment systems, MFS and digital banking", "payment systems, MFS, mobile and internet banking, RTGS, BEFTN, NPSB, digital banks, e-wallets, PSO/PSP",
          ("payment system", "MFS", "mobile financial", "RTGS", "BEFTN", "NPSB", "BACH", "digital bank", "internet banking", "e-wallet", "PSO", "PSP", "QR")),
    Topic("CARDS", "Credit and debit cards", "credit cards, debit cards, prepaid cards, card limits and card charges",
          ("credit card", "debit card", "prepaid card", "card", "কার্ড")),
    Topic("ICT", "ICT and cyber security", "ICT security, cyber security, IT risk, data protection, outsourcing of IT, cloud",
          ("ICT", "cyber", "IT security", "information security", "data protection", "cloud"), BOTH),
    Topic("GOVERNANCE", "Corporate governance and board", "board of directors, MD/CEO, appointment of senior officials, bank company act governance rules, shareholders",
          ("governance", "board of directors", "director", "MD", "CEO", "managing director", "chairman", "পরিচালক"), BOTH),
    Topic("INTERNAL_AUDIT", "Internal audit and internal control", "internal control and compliance, internal audit, ICC, audit committee, risk-based internal audit",
          ("internal audit", "internal control", "ICC", "audit committee", "compliance", "অভ্যন্তরীণ নিরীক্ষা")),
    Topic("FINANCIAL_STATEMENTS", "Financial statements and external audit", "preparation of financial statements, annual accounts, external auditors, disclosures, dividend declaration",
          ("financial statement", "annual report", "external audit", "auditor", "balance sheet", "dividend", "disclosure", "IFRS", "আর্থিক বিবরণী"), BOTH),
    Topic("REPORTING", "Regulatory reporting and returns", "returns and statements banks must submit to Bangladesh Bank, reporting formats, reporting deadlines",
          ("return", "reporting", "statement submission", "report submission", "format", "রিটার্ন", "প্রতিবেদন")),
    Topic("RISK", "Risk management and stress testing", "core risk management, stress testing, risk appetite, market risk, operational risk",
          ("risk management", "stress test", "stress testing", "risk appetite", "market risk", "operational risk", "ঝুঁকি")),
    Topic("BRANCHES", "Branches, agent and sub-branch banking", "opening or closing branches, sub-branches, agent banking, booths, ATMs",
          ("branch", "sub-branch", "agent banking", "agent", "outlet", "booth", "ATM", "শাখা", "এজেন্ট")),
    Topic("CUSTOMER", "Customer protection and complaints", "customer service, complaint handling, financial inclusion, fair treatment, school banking, accounts for the poor",
          ("customer", "complaint", "financial inclusion", "consumer protection", "grievance", "গ্রাহক")),
    Topic("DEPOSITS", "Deposits and accounts", "deposit products, savings schemes, account opening rules, dormant accounts, deposit insurance",
          ("deposit", "savings", "account opening", "dormant", "unclaimed", "deposit insurance", "আমানত", "হিসাব")),
    Topic("CHARGES", "Bank charges and fees", "service charges, fees, schedule of charges, excise duty, waivers",
          ("charge", "fee", "service charge", "schedule of charges", "চার্জ", "ফি")),
    Topic("ISLAMIC", "Islamic banking", "Shariah-based banking, Islamic windows, mudaraba, sukuk, Islamic bank rules",
          ("Islamic", "Shariah", "Shari'ah", "mudaraba", "sukuk", "ইসলামী", "শরীয়াহ"), BOTH),
    Topic("TREASURY", "Treasury, money market and securities", "money market, call money, repo, government bills and bonds, capital market investment by banks",
          ("treasury", "money market", "call money", "repo", "treasury bill", "bond", "capital market", "investment", "শেয়ার")),
    Topic("CURRENCY", "Currency notes and coins", "currency management, banknotes, soiled notes, coins, cash handling, currency chest",
          ("currency note", "banknote", "note", "coin", "soiled", "cash", "নোট", "মুদ্রা")),
    Topic("NBFI", "NBFIs and finance companies", "rules for non-bank financial institutions and finance companies (DFIM)",
          ("NBFI", "finance company", "financial institution", "DFIM", "leasing", "আর্থিক প্রতিষ্ঠান")),
    Topic("HR", "Staff, HR and training", "staff salary, recruitment, training, code of conduct, staff loans",
          ("staff", "employee", "recruitment", "training", "salary", "HR", "কর্মকর্তা", "কর্মচারী")),
    Topic("OPERATIONS", "Bank hours, holidays and operations", "banking hours, holidays, office timing, general operations and housekeeping",
          ("holiday", "banking hours", "office time", "closure", "ছুটি", "লেনদেন সময়")),
    # Capital market (BSEC) subjects.
    Topic("CM_LISTING", "Listing, IPOs and raising capital", "IPOs, direct listing, rights and bonus issues, private placement, raising or reducing paid-up capital, listing on boards of the exchanges",
          ("IPO", "listing", "direct listing", "rights issue", "public offer", "private placement", "raising of capital"), ("BSEC",)),
    Topic("CM_DISCLOSURE", "Listed company disclosure", "price sensitive information, periodic and quarterly reports of listed companies, disclosure to shareholders and exchanges",
          ("PSI", "price sensitive information", "disclosure", "quarterly financial statements"), ("BSEC",)),
    Topic("CM_DIVIDEND", "Dividends and shareholders", "dividend declaration and distribution, unclaimed dividends, shareholders' rights, AGMs of listed companies",
          ("dividend", "cash dividend", "unclaimed dividend", "shareholder", "AGM", "লভ্যাংশ"), ("BSEC",)),
    Topic("CM_TRADING", "Trading, categories and market controls", "trading rules, A/B/G/N/Z categories, circuit breakers, floor prices, trade suspension, SME/ATB/OTC boards, surveillance",
          ("Z category", "floor price", "circuit breaker", "market control", "trade suspension"), ("BSEC",)),
    Topic("CM_INTERMEDIARIES", "Brokers, dealers and merchant banks", "stock brokers, stock dealers, merchant bankers, depository participants, custodians, their capital, negative equity and conduct",
          ("stock broker", "stock dealer", "merchant bank", "merchant banker", "broker", "TREC", "negative equity", "custodian"), ("BSEC",)),
    Topic("CM_MARGIN", "Margin financing", "margin loans, margin accounts, margin ratios, margin calls, margin rules",
          ("margin", "margin loan", "margin financing", "margin account", "মার্জিন"), ("BSEC",)),
    Topic("CM_FUNDS", "Mutual funds and asset managers", "mutual funds, unit funds, closed-end and open-end schemes, asset managers, trustees of funds, AIFs",
          ("mutual fund", "asset manager", "unit fund", "closed-end", "open-end", "AIF", "মিউচুয়াল ফান্ড"), ("BSEC",)),
    Topic("CM_BONDS", "Bonds, sukuk and debt securities", "corporate bonds, sukuk, green and sustainable bonds, debt securities rules, government securities on the exchanges",
          ("bond", "sukuk", "debt securities", "green bond", "সুকুক"), ("BSEC",)),
    Topic("CM_INVESTORS", "Investors, BO accounts and investor protection", "BO accounts, investor categories and qualified investors, investor protection and education, whistleblowing, complaints",
          ("BO account", "qualified investor", "investor protection", "investor education", "whistleblower", "বিনিয়োগকারী"), ("BSEC",)),
    # Tax (NBR documents), owner 10 Dec 2026.
    Topic("TX_SOURCE", "Tax deducted at source", "withholding and advance tax, tax deducted or collected at source (TDS/AIT), rates and who must deduct, deposit and certificates",
          ("tax at source", "TDS", "AIT", "withholding", "advance tax", "উৎসে কর", "উৎসে কর্তন"), ("NBR",)),
    Topic("TX_VAT_SOURCE", "VAT deducted at source", "VAT deducted or collected at source (VDS), withholding entities, VAT on services and supplies paid for by institutions",
          ("VDS", "VAT deduction at source", "উৎসে মূসক", "উৎসে কর্তন"), ("NBR",)),
    Topic("TX_RATES", "Tax and VAT rates, exemptions and rebates", "tax or VAT rates, reduced rates, exemptions, rebates, tax holidays and concessions, supplementary duty, surcharges",
          ("exemption", "rebate", "reduced rate", "surcharge", "supplementary duty", "অব্যাহতি", "রেয়াত", "সম্পূরক শুল্ক"), ("NBR",)),
    Topic("TX_RETURNS", "Returns, filing and payment", "tax and VAT returns, e-return, e-VAT, filing dates and extensions, challans and payment of tax, PSR, TIN and BIN registration",
          ("return", "e-return", "e-VAT", "challan", "PSR", "TIN", "BIN", "দাখিলপত্র", "রিটার্ন"), ("NBR",)),
    Topic("TX_RULES", "Tax rules and procedures", "income tax or VAT rules, their amendments, assessment, audit, appeals, penalties, powers and procedures of tax offices",
          ("rules", "amendment", "assessment", "audit", "appeal", "penalty", "বিধিমালা", "সংশোধন"), ("NBR",)),
    Topic("TX_TRADE", "Customs, import and export", "customs duty, import and export, bonded warehouses, tariff headings (HS codes), minimum import values",
          ("customs", "import", "export", "HS code", "bond", "tariff", "কাস্টমস", "আমদানি", "রপ্তানি"), ("NBR",)),
    Topic("OTHER", "Other", "anything that fits none of the categories above", (), REGULATOR_CODES),
]

TOPIC_BY_CODE: Dict[str, Topic] = {t.code: t for t in TOPICS}
CODES = [t.code for t in TOPICS]


def topics_for_regulator(code: str) -> List[Topic]:
    """The categories a regulator's documents may get (BSEC: capital market and shared ones)."""
    reg = code if code in REGULATOR_CODES else "BB"
    return [t for t in TOPICS if reg in t.regulators]


# Short forms and their spelled-out names. Search treats every name in a group as the same word.
SYNONYMS: List[Tuple[str, ...]] = [
    ("ECL", "expected credit loss", "IFRS 9", "IFRS-9"),
    ("CRR", "cash reserve ratio", "cash reserve requirement"),
    ("SLR", "statutory liquidity ratio", "statutory liquidity requirement"),
    ("LCR", "liquidity coverage ratio"),
    ("NSFR", "net stable funding ratio"),
    ("ADR", "advance deposit ratio", "advance-deposit ratio"),
    ("IDR", "investment deposit ratio"),
    ("CRAR", "capital to risk weighted asset ratio", "capital adequacy ratio"),
    ("CAR", "capital adequacy ratio"),
    ("ICAAP", "internal capital adequacy assessment process"),
    ("KYC", "know your customer"),
    ("CDD", "customer due diligence"),
    ("AML", "anti money laundering", "anti-money laundering", "money laundering"),
    ("CFT", "combating the financing of terrorism", "terrorist financing"),
    ("STR", "suspicious transaction report"),
    ("SAR", "suspicious activity report"),
    ("CTR", "cash transaction report"),
    ("MFS", "mobile financial service", "mobile financial services"),
    ("NPL", "non-performing loan", "nonperforming loan", "classified loan"),
    ("SMA", "special mention account"),
    # Loan classification grades (BRPD master circulars on classification and provisioning).
    ("STD", "standard", "unclassified"),
    ("SS", "sub-standard", "substandard"),
    ("DF", "doubtful"),
    ("BL", "bad/loss", "bad loss", "bad & loss"),
    ("UC", "unclassified"),
    ("SME", "small and medium enterprise", "CMSME", "MSME"),
    ("CMSME", "cottage, micro, small and medium", "SME"),
    ("LC", "letter of credit", "letters of credit"),
    ("ERQ", "export retention quota"),
    ("EDF", "export development fund"),
    ("ICC", "internal control and compliance"),
    ("RTGS", "real time gross settlement"),
    ("BEFTN", "electronic fund transfer network"),
    ("NPSB", "national payment switch"),
    ("PSO", "payment system operator"),
    ("PSP", "payment service provider"),
    ("FX", "foreign exchange", "forex"),
    ("MD", "managing director"),
    ("CEO", "chief executive officer", "managing director"),
    ("CAMLCO", "chief anti money laundering compliance officer"),
    ("BAMLCO", "branch anti money laundering compliance officer"),
    ("NBFI", "non-bank financial institution", "finance company"),
    ("provision", "provisioning", "প্রভিশন", "সঞ্চিতি"),
    ("reschedule", "rescheduling", "পুনঃতফসিল"),
    ("write-off", "write off", "written off", "অবলোপন"),
]


def words_for(term: str) -> List[str]:
    """Other ways to write a search word. "ECL" gives ["expected credit loss", "IFRS 9", "IFRS-9"].

    Only an exact (case-insensitive) match of a listed name counts, so ordinary words are not expanded.
    """
    low = term.strip().lower()
    out: List[str] = []
    for group in SYNONYMS:
        if any(w.lower() == low for w in group):
            for w in group:
                if w.lower() != low and w not in out:
                    out.append(w)
    return out


def topics_for(term: str) -> List[str]:
    """Category codes a search word names: "ECL" -> ["ECL"], "provision" -> ["PROVISION"]."""
    low = term.strip().lower()
    if len(low) < 2:
        return []
    found = []
    for t in TOPICS:
        if t.code.lower() == low or any(w.lower() == low for w in t.words):
            found.append(t.code)
    return found


# Short forms such as ECL or CRR. Search matches these as whole words only (with an optional plural "s"),
# so "ECL" never matches inside "declaration". Ordinary short words ("loan") still match inside longer ones.
ACRONYMS = {
    w.upper()
    for group in [*SYNONYMS, *(t.words for t in TOPICS)]
    for w in group
    if 2 <= len(w) <= 6 and w.replace("-", "").isalnum() and w.upper() == w and not any("ঀ" <= ch <= "৿" for ch in w)
}
