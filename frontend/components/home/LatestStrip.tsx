import Link from "next/link";
import { CheckCircle2 } from "lucide-react";
import RegulatorTag from "@/components/RegulatorTag";
import { rowLabel } from "@/services/api";
import { refLabel, type ListItem } from "@/services/publicApi";

/** "Newest circulars": the 8 most recent from every regulator, each linking to its page (home page, under the hero). */

export function shortDate(d?: string | null) {
  return d ? new Date(`${d}T00:00:00Z`).toLocaleDateString("en-GB", { day: "numeric", month: "short", timeZone: "UTC" }) : "";
}

export function itemLabel(i: ListItem) {
  const ref = refLabel(i.reference_number, i.publication_date);
  if (ref) return ref;
  return i.regulator && i.regulator !== "BB" ? rowLabel({ issuer_code: i.regulator, document_type: i.kind, department_code: i.division }) : i.department;
}

export default function LatestStrip({ items, total }: { items: ListItem[]; total?: number | null }) {
  if (items.length === 0) return null;
  return (
    <section className="hx-screen" aria-labelledby="hx-latest-h">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <div className="hx-eyebrow">Just in · Bangladesh Bank, BSEC and NBR</div>
          <h2 id="hx-latest-h" className="hx-h2 mt-3">The newest circulars.</h2>
        </div>
        <Link href="/circulars" className="text-[16px] font-semibold text-accent hover:underline">
          See all{total ? ` ${total.toLocaleString("en-US")}` : ""} →
        </Link>
      </div>
      <ul className="mt-8 grid gap-3 md:grid-cols-2">
        {items.map((i) => (
          <li key={i.path}>
            <Link href={i.path} className="block h-full rounded-[14px] transition-colors border border-line bg-surface px-4 py-3.5 hover:border-accent sm:px-5">
              <div className="flex flex-wrap items-center gap-x-2 gap-y-1 text-[13px]">
                <RegulatorTag code={i.regulator} />
                <span className="font-semibold text-accent">{itemLabel(i)}</span>
                <span className="text-ink-3">{shortDate(i.publication_date)}</span>
                {i.analysed && (
                  <span className="inline-flex items-center gap-1 rounded-full bg-ok-soft px-2 py-0.5 text-[12px] font-semibold text-ok">
                    <CheckCircle2 className="h-3 w-3" aria-hidden /> Ready
                  </span>
                )}
              </div>
              <p className="mt-1.5 line-clamp-2 text-[15.5px] leading-snug text-ink">{i.title}</p>
            </Link>
          </li>
        ))}
      </ul>
    </section>
  );
}
