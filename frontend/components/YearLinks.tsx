"use client";
/** Yearly lists (holidays of one year): the previous and next year's list, and "Ended" once the year is over
 * (owner, 2026-11-28). A new year's list does not replace the old one; each covers its own year. */
import { useEffect, useState } from "react";
import Link from "next/link";
import { ChevronLeft, ChevronRight } from "lucide-react";
import { apiFetch } from "@/services/api";

interface Ref {
  id: string;
  reference_number: string | null;
  year: number;
}
interface Series {
  series: string | null;
  year?: number;
  ended?: boolean;
  previous?: Ref | null;
  next?: Ref | null;
}

export default function YearLinks({ documentId }: { documentId: string }) {
  const [s, setS] = useState<Series | null>(null);
  useEffect(() => {
    let alive = true;
    apiFetch(`/relationships/document/${documentId}/series`, { cache: "no-store" })
      .then((r) => (r.ok ? r.json() : null))
      .then((d) => alive && setS(d))
      .catch(() => undefined);
    return () => {
      alive = false;
    };
  }, [documentId]);
  if (!s?.series || !s.year) return null;
  const link = (r: Ref, dir: "prev" | "next") => (
    <Link
      href={`/dashboard?doc=${r.id}`}
      title={r.reference_number || undefined}
      className="inline-flex items-center gap-1 rounded-full border border-line px-3 py-1 text-[13px] font-semibold text-ink-2 hover:border-line-strong hover:text-ink"
    >
      {dir === "prev" && <ChevronLeft className="h-3.5 w-3.5" />}
      {s.series} {r.year}
      {dir === "next" && <ChevronRight className="h-3.5 w-3.5" />}
    </Link>
  );
  return (
    <div className="mt-3 flex flex-wrap items-center gap-2 text-[13px] text-ink-3">
      <span>
        {s.series} for {s.year}
        {s.ended ? ` · Ended: covered ${s.year}` : ""}
      </span>
      {s.previous && link(s.previous, "prev")}
      {s.next && link(s.next, "next")}
    </div>
  );
}
