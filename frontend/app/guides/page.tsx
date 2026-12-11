import type { Metadata } from "next";
import Link from "next/link";
import { SITE_URL } from "@/services/serverApi";
import { Breadcrumbs } from "@/components/seo/CircularHub";
import { GUIDES } from "./guides";

const title = "Guides to Bangladesh Bank rules | Amar Circular";
const description =
  "Plain-English guides to Bangladesh Bank rules for bankers, built from the circulars themselves, with a link to every circular they cite.";

export const metadata: Metadata = {
  title,
  description,
  alternates: { canonical: `${SITE_URL}/guides` },
  openGraph: { type: "website", url: `${SITE_URL}/guides`, title, description, siteName: "Amar Circular" },
};

function longDate(value: string) {
  return new Date(`${value}T00:00:00Z`).toLocaleDateString("en-GB", { day: "numeric", month: "long", year: "numeric", timeZone: "UTC" });
}

export default function GuidesPage() {
  return (
    <div className="mx-auto max-w-[920px] py-2 sm:py-6">
      <Breadcrumbs trail={[{ name: "Home", href: "/" }, { name: "Guides" }]} />
      <h1 className="font-serif text-[30px] font-medium leading-[1.15] text-ink sm:text-[40px]">Guides</h1>
      <p className="mt-3 max-w-[680px] text-[16px] leading-relaxed text-ink-2">
        Each guide explains one area of Bangladesh Bank rules in plain English. The rules come from the circulars, and each
        circular a guide mentions links to its own page with the summary and the original PDF.
      </p>
      <ul className="mt-8 divide-y divide-line border-y border-line">
        {GUIDES.map((g) => (
          <li key={g.slug} className="py-5">
            <Link href={`/guides/${g.slug}`} className="group block">
              <h2 className="text-[19px] font-semibold text-ink group-hover:text-accent">{g.title}</h2>
              <p className="mt-1 text-[15px] leading-relaxed text-ink-2">{g.lead}</p>
              <p className="mt-2 text-[13px] text-ink-3">Updated {longDate(g.updated)}</p>
            </Link>
          </li>
        ))}
      </ul>
    </div>
  );
}
