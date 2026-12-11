/** The guides list (amarcircular.com/guides). Each guide is its own page under app/guides/<slug>. */
export interface GuideCard {
  slug: string;
  title: string;
  lead: string;
  updated: string; // YYYY-MM-DD
}

export const GUIDES: GuideCard[] = [
  {
    slug: "loan-rescheduling-restructuring-bangladesh",
    title: "Loan rescheduling and restructuring rules in Bangladesh",
    lead:
      "How Bangladesh Bank lets banks reschedule defaulted loans and restructure regular ones: BRPD Circular No. 16/2022, the 2025 and 2026 policy support circulars, and the special exit.",
    updated: "2026-12-11",
  },
];
