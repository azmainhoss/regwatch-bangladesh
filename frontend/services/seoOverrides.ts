/**
 * Hand-written search titles and descriptions for a few circular pages whose own titles miss the words people
 * search for (keyword research: docs/seo/KEYWORDS.md). Keyed by the page path. The page itself (h1, body) is unchanged.
 */
export const SEO_OVERRIDES: Record<string, { title: string; description: string }> = {
  // ~480 searches/month for "excise duty circular bangladesh bank 2026" (11 Dec 2026).
  "/circular/ibrpd/1-2026-s-r-o-no-126-law-2026-331": {
    title: "Excise duty circular 2026: Bangladesh Bank IBRPD Circular Letter 01/2026 (SRO 126) | Amar Circular",
    description:
      "Bangladesh Bank IBRPD Circular Letter No. 01/2026 (8 October 2026) tells banks to follow NBR S.R.O. No. 126 on excise duty on bank accounts. Summary and PDF.",
  },
  "/circular/nbr/2026-excise-duty-exemption-on-bank-accounts": {
    title: "Excise duty on bank accounts 2026: NBR S.R.O. No. 126 | Amar Circular",
    description:
      "NBR S.R.O. No. 126-Ain/2026/331-Mushak (11 June 2026) amends the 2024 excise duty order, S.R.O. No. 136, on the excise duty exemption for bank accounts. Summary and PDF.",
  },
};
