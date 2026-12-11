"use client";

import { useEffect, useRef, useState } from "react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { apiFetch } from "@/services/api";
import RegulatorTag, { regulatorName } from "@/components/RegulatorTag";
import type { ListItem } from "@/services/publicApi";
import { itemLabel, shortDate } from "@/components/home/LatestStrip";

/**
 * A slow, endless strip under the top bar: the newest circulars of Bangladesh Bank, BSEC and NBR, each with its
 * regulator's logo (owner, 11 Dec). Pointing at it or pressing it slows it down so a title can be read and
 * clicked; a click on a circular opens it. Sets --ticker-h on <html> so sticky panels sit below it.
 */

const LOGOS: Record<string, string> = { BB: "/logos/bb.png", BSEC: "/logos/bsec.png", NBR: "/logos/nbr.png" };
const PER_REGULATOR = 5;
const SECONDS_PER_ITEM = 7;
const SLOW = 0.4;

function mix(items: ListItem[]): ListItem[] {
  // Up to 5 newest per regulator, taken in turn (BB, BSEC, NBR, BB...), so the strip keeps changing logo.
  const by: Record<string, ListItem[]> = {};
  for (const i of items) {
    const r = i.regulator || "BB";
    (by[r] ||= []).length < PER_REGULATOR && by[r].push(i);
  }
  const order = ["BB", "BSEC", "NBR", ...Object.keys(by).filter((k) => !["BB", "BSEC", "NBR"].includes(k))].filter((k) => by[k]);
  const out: ListItem[] = [];
  for (let n = 0; n < PER_REGULATOR; n++) for (const k of order) if (by[k][n]) out.push(by[k][n]);
  return out;
}

function Logo({ code }: { code: string }) {
  const [broken, setBroken] = useState(false);
  const src = LOGOS[code];
  if (!src || broken) return <RegulatorTag code={code} />;
  // eslint-disable-next-line @next/next/no-img-element
  return <img src={src} alt={regulatorName(code)} title={regulatorName(code)} onError={() => setBroken(true)} className="h-[22px] w-auto max-w-[96px] shrink-0 object-contain" />;
}

export default function SourceTicker() {
  const pathname = usePathname();
  const hidden = pathname.startsWith("/admin");
  const [items, setItems] = useState<ListItem[]>([]);
  const track = useRef<HTMLDivElement>(null);
  const anim = useRef<Animation | null>(null);

  useEffect(() => {
    if (hidden) return;
    apiFetch("/public/lists/latest/all")
      .then((r) => (r.ok ? r.json() : null))
      .then((d) => d && setItems(mix(d.items || [])))
      .catch(() => undefined);
  }, [hidden]);

  const shown = !hidden && items.length > 0;
  useEffect(() => {
    document.documentElement.style.setProperty("--ticker-h", shown ? "34px" : "0px");
    return () => document.documentElement.style.setProperty("--ticker-h", "0px");
  }, [shown]);

  // Web Animations rather than a CSS keyframe, so the speed can change without the strip jumping.
  useEffect(() => {
    const el = track.current;
    if (!el || !shown || window.matchMedia("(prefers-reduced-motion: reduce)").matches) return;
    const a = el.animate([{ transform: "translateX(0)" }, { transform: "translateX(-50%)" }], {
      duration: items.length * SECONDS_PER_ITEM * 1000,
      iterations: Infinity,
    });
    anim.current = a;
    return () => a.cancel();
  }, [shown, items.length]);

  const speed = (rate: number) => {
    const a = anim.current;
    if (!a) return;
    // Eases to the new speed over a short moment.
    const from = a.playbackRate;
    const start = performance.now();
    const step = (t: number) => {
      const k = Math.min(1, (t - start) / 350);
      a.updatePlaybackRate(from + (rate - from) * k);
      if (k < 1) requestAnimationFrame(step);
    };
    requestAnimationFrame(step);
  };

  if (!shown) return null;
  const row = (copy: number) =>
    items.map((i) => (
      <Link
        key={`${copy}-${i.path}`}
        href={i.path}
        tabIndex={copy ? -1 : 0}
        aria-hidden={copy ? true : undefined}
        className="flex shrink-0 items-center gap-2.5 px-6 text-[13.5px] text-ink-2 hover:text-ink"
      >
        <Logo code={i.regulator || "BB"} />
        <span className="font-semibold text-accent">{itemLabel(i)}</span>
        <span className="max-w-[420px] truncate">{i.title}</span>
        <span className="text-ink-3">{shortDate(i.publication_date)}</span>
      </Link>
    ));

  return (
    <div
      className="hx-ticker relative h-[34px] overflow-hidden border-t border-line/70"
      aria-label="Newest circulars from Bangladesh Bank, BSEC and NBR"
      role="region"
      onPointerEnter={(e) => e.pointerType === "mouse" && speed(SLOW)}
      onPointerLeave={() => speed(1)}
      onPointerDown={() => speed(SLOW)}
      onPointerUp={(e) => e.pointerType !== "mouse" && window.setTimeout(() => speed(1), 2500)}
      onFocus={() => speed(SLOW)}
      onBlur={() => speed(1)}
    >
      <div ref={track} className="flex h-full w-max items-center motion-reduce:overflow-x-auto">
        {row(0)}
        {row(1)}
      </div>
    </div>
  );
}
