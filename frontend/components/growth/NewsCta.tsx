"use client";

import Link from "next/link";
import { ArrowRight, Check } from "lucide-react";
import { growthEvent, markSeen, openInvite, type NewsItem } from "@/services/growth";

const SEARCH_INPUT_ID = "circular-search"; // AppHeader.SEARCH_INPUT_ID (not imported: AppHeader imports this)

/** Focuses the dashboard's question box, or goes there first. */
export function goAsk() {
  const el = document.getElementById(SEARCH_INPUT_ID) as HTMLInputElement | null;
  if (el) {
    el.scrollIntoView({ behavior: "smooth", block: "center" });
    el.focus();
  } else window.location.href = "/dashboard#ask";
}

/** The button on a news card, popup or corner card: a link, the invite dialog or the question box. */
export default function NewsCta({ item, surface, onDone, className = "btn-primary h-9 px-3.5 text-[13.5px]" }: { item: NewsItem; surface: string; onDone?: () => void; className?: string }) {
  const cta = item.cta;
  if (!cta) return null;
  const click = () => {
    growthEvent("clicked", item.id, surface);
    markSeen(item.id);
    onDone?.();
    if (cta.action === "invite") openInvite(`${surface}:${item.id}`);
    if (cta.action === "ask") setTimeout(goAsk, 60);
  };
  const inner = (
    <>
      {cta.label}
      <ArrowRight className="h-4 w-4" strokeWidth={2} />
    </>
  );
  return cta.href ? (
    <Link href={cta.href} onClick={click} className={`${className} inline-flex items-center gap-1.5`}>
      {inner}
    </Link>
  ) : (
    <button type="button" onClick={click} className={`${className} inline-flex items-center gap-1.5`}>
      {inner}
    </button>
  );
}

/** The ticked feature points of a news item. The part before the first colon is bold. */
export function NewsBullets({ items, className = "" }: { items?: string[]; className?: string }) {
  if (!items?.length) return null;
  return (
    <ul className={`grid gap-2 ${className}`}>
      {items.map((t) => {
        const i = t.indexOf(":");
        return (
          <li key={t} className="flex items-start gap-2 text-[13.5px] leading-snug text-ink-2">
            <span className="mt-[1px] grid h-[18px] w-[18px] shrink-0 place-items-center rounded-full bg-accent-soft text-accent">
              <Check className="h-3 w-3" strokeWidth={3} />
            </span>
            <span>
              {i > 0 ? (
                <>
                  <b className="font-semibold text-ink">{t.slice(0, i)}</b>
                  {t.slice(i)}
                </>
              ) : (
                t
              )}
            </span>
          </li>
        );
      })}
    </ul>
  );
}
