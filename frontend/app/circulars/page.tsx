import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { SITE_URL } from "@/services/serverApi";
import { getHubs, getList } from "@/services/publicApi";
import { Breadcrumbs, CircularRows, HubLinks, RegulatorCards } from "@/components/seo/CircularHub";

// Rendered on request: at build time the backend may still be the old version.
export const dynamic = "force-dynamic";

const TITLE = "Latest Bangladesh Bank, BSEC and NBR circulars (BRPD, FEPD, DOS, BFIU, BSEC, NBR) | Amar Circular";
const DESC =
  "Every new Bangladesh Bank circular, BSEC directive and NBR tax order in one list, newest first, with a plain-English summary, deadlines and a link to the original PDF. বাংলাদেশ ব্যাংক, বিএসইসি ও এনবিআরের সর্বশেষ সার্কুলার।";

/** "A", "A and B", "A, B and C". */
function joinNames(names: string[], last = " and "): string {
  return names.length < 2 ? names.join("") : `${names.slice(0, -1).join(", ")}${last}${names[names.length - 1]}`;
}

const BANGLA_NAME: Record<string, string> = { BSEC: "বিএসইসি", NBR: "এনবিআর" };

export const metadata: Metadata = {
  title: TITLE,
  description: DESC,
  alternates: { canonical: `${SITE_URL}/circulars` },
  openGraph: { type: "website", url: `${SITE_URL}/circulars`, title: TITLE, description: DESC, siteName: "Amar Circular" },
};

export default async function CircularsIndex() {
  const [hubs, latest] = await Promise.all([getHubs(), getList("latest", "all")]);
  if (!hubs || !latest) notFound();
  const regs = hubs.regulators ?? [];
  const others = regs.filter((r) => r.code !== "BB");
  if (others.length === 0) return <BankOnly hubs={hubs} latest={latest} />;
  return (
    <div className="mx-auto max-w-[920px] py-2 sm:py-6">
      <Breadcrumbs trail={[{ name: "Home", href: "/" }, { name: "Circulars" }]} />
      <h1 className="font-serif text-[30px] font-medium leading-[1.15] text-ink sm:text-[40px]">
        Latest {joinNames(["Bangladesh Bank", ...others.map((r) => r.code)])} circulars
      </h1>
      <p lang="bn" className="mt-1 font-bangla text-[17px] text-ink-2">
        {joinNames(["বাংলাদেশ ব্যাংক", ...others.map((r) => BANGLA_NAME[r.code] ?? r.code)], " ও ")}-এর সর্বশেষ সার্কুলার ও নির্দেশনা
      </p>
      <p className="mt-3 max-w-[680px] text-[16px] leading-relaxed text-ink-2">
        {hubs.total.toLocaleString("en")} documents from {joinNames(["Bangladesh Bank", ...others.map((r) => `the ${r.name}`)])}, newest
        first. New circulars appear here within the hour. {hubs.analysed.toLocaleString("en")} are Ready, with a
        plain-English summary: what changed, who must act, deadlines, and the page of the original each point comes from.
      </p>
      <RegulatorCards hubs={hubs} />
      <CircularRows list={latest} heading="Newest" />
      <HubLinks hubs={hubs} />
    </div>
  );
}

function BankOnly({ hubs, latest }: { hubs: NonNullable<Awaited<ReturnType<typeof getHubs>>>; latest: NonNullable<Awaited<ReturnType<typeof getList>>> }) {
  return (
    <div className="mx-auto max-w-[920px] py-2 sm:py-6">
      <Breadcrumbs trail={[{ name: "Home", href: "/" }, { name: "Circulars" }]} />
      <h1 className="font-serif text-[30px] font-medium leading-[1.15] text-ink sm:text-[40px]">Latest Bangladesh Bank circulars</h1>
      <p lang="bn" className="mt-1 font-bangla text-[17px] text-ink-2">
        বাংলাদেশ ব্যাংকের সর্বশেষ সার্কুলার ও প্রজ্ঞাপন
      </p>
      <p className="mt-3 max-w-[680px] text-[16px] leading-relaxed text-ink-2">
        {hubs.total.toLocaleString("en")} circulars from every Bangladesh Bank department, newest first. New circulars from
        bb.org.bd appear here within the hour. {hubs.analysed.toLocaleString("en")} of them are Ready, with a plain-English summary: what
        changed, what banks must do, deadlines, and the page of the original each point comes from.
      </p>
      <CircularRows list={latest} heading="Newest circulars" />
      <HubLinks hubs={hubs} />
    </div>
  );
}
