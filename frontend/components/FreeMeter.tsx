"use client";

import { openRegister } from "@/services/api";
import { FREE_LIMIT } from "@/services/freeViews";

/**
 * The visitor's free-circular countdown, shown on top of an open circular (reader and public page). It is meant to be
 * seen: a big number, one dot per free circular, and amber once this is the last one. Rule: services/freeViews.ts.
 */
export function FreeMeter({ left, className = "" }: { left: number; className?: string }) {
  const used = FREE_LIMIT - left;
  const last = left === 0;
  const tone = last ? "border-warn bg-warn-soft" : "border-accent bg-accent-soft";
  const numTone = last ? "text-warn" : "text-accent";
  return (
    <div
      data-free-click
      data-testid="free-bar"
      role="status"
      className={`flex flex-wrap items-center gap-x-4 gap-y-3 rounded-panel border-2 px-4 py-3 ${tone} ${className}`}
    >
      <div className={`text-[34px] font-bold leading-none tabular-nums ${numTone}`} aria-hidden>
        {left}
      </div>
      <div className="min-w-0 flex-1">
        <p className="text-[16px] font-semibold text-ink">
          {last
            ? "This is your last free circular"
            : `${left} free circular${left === 1 ? "" : "s"} left`}
        </p>
        <p className="mt-0.5 text-[14px] text-ink-2">
          {last
            ? "The next circular you open needs a free account."
            : `You have read ${used} of ${FREE_LIMIT}. Register free to read every circular.`}
        </p>
        <div className="mt-2 flex gap-1.5" aria-label={`${used} of ${FREE_LIMIT} free circulars used`}>
          {Array.from({ length: FREE_LIMIT }, (_, i) => (
            <span
              key={i}
              className={`h-2 w-8 rounded-full ${i < used ? (last ? "bg-warn" : "bg-accent") : "bg-surface ring-1 ring-inset ring-line-strong"}`}
            />
          ))}
        </div>
      </div>
      <button type="button" onClick={() => openRegister("register")} className="btn-primary h-10 w-full shrink-0 px-4 text-[15px] sm:w-auto">
        Register free
      </button>
    </div>
  );
}

/** The header's short count for visitors: "2 free left", amber "Last free" and "Free limit reached". */
export function FreeChip({ left }: { left: number }) {
  const text = left > 1 ? `${left} free circulars left` : left === 1 ? "1 free circular left" : "Free limit reached";
  const short = left > 0 ? `${left} free left` : "Limit reached";
  const tone = left > 1 ? "bg-accent-soft text-accent" : "bg-warn-soft text-warn";
  return (
    <button
      type="button"
      data-free-click
      data-testid="free-chip"
      onClick={() => openRegister("register")}
      title={`Without an account you can read ${FREE_LIMIT} circulars in full.`}
      className={`flex h-8 shrink-0 items-center gap-1.5 whitespace-nowrap rounded-full px-2.5 text-[12.5px] font-semibold tabular-nums sm:h-9 sm:px-3 sm:text-[13px] ${tone}`}
    >
      {/* The long words only on wide screens, so the tabs (with "Amar Circular AI") fit on tablets. */}
      <span className="hidden xl:inline">{text}</span>
      <span className="xl:hidden">{short}</span>
    </button>
  );
}
