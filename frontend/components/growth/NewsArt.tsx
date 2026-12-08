"use client";

import { Mail, MessageSquareText, Network, Building2, UserPlus, Users } from "lucide-react";
import type { NewsArtKind } from "@/services/growth";

const ICON = { team: Users, assign: UserPlus, email: Mail, ask: MessageSquareText, workspace: Building2, map: Network };

// Each kind gets its own glow over the same deep green, so cards are told apart at a glance.
const GLOW: Record<NewsArtKind, [string, string]> = {
  team: ["#3fbf87", "#f2b13d"],
  assign: ["#4fb6ff", "#3fbf87"],
  email: ["#ff7b6b", "#f2b13d"],
  ask: ["#a98bff", "#4fb6ff"],
  workspace: ["#d4e45a", "#3fbf87"],
  map: ["#3fbf87", "#4fb6ff"],
};

/** The picture on a "What's new" card: a soft glow on deep green with the feature's icon. No image files. */
export default function NewsArt({ kind, size = "lg", label, wide = false }: { kind: NewsArtKind; size?: "lg" | "sm"; label?: string; wide?: boolean }) {
  const Icon = ICON[kind];
  const [a, b] = GLOW[kind];
  const big = size === "lg";
  return (
    <div
      aria-hidden
      className={`relative grid place-items-center overflow-hidden ${big ? `${wide ? (kind === "workspace" ? "aspect-[16/7]" : "aspect-[16/6]") : "aspect-[16/9]"} w-full rounded-[14px]` : "h-[72px] w-[108px] shrink-0 rounded-[10px]"}`}
      style={{
        background: `radial-gradient(120% 90% at 85% 110%, ${a} 0%, transparent 55%), radial-gradient(90% 80% at 0% 120%, ${b} 0%, transparent 50%), radial-gradient(ellipse at 70% 0%, #14402f 0%, #06120d 70%)`,
      }}
    >
      <div
        className="absolute inset-0 opacity-30"
        style={{ backgroundImage: "radial-gradient(rgb(255 255 255 / .35) 1px, transparent 1.2px)", backgroundSize: big ? "18px 18px" : "12px 12px", maskImage: "linear-gradient(120deg, transparent 30%, #000 85%)", WebkitMaskImage: "linear-gradient(120deg, transparent 30%, #000 85%)" }}
      />
      {big && kind === "workspace" ? (
        <RegisterMock />
      ) : (
      <div className={`relative flex items-center ${big ? "gap-3" : ""} text-white`}>
        <span className={`grid place-items-center rounded-full border border-white/25 bg-white/10 backdrop-blur ${big ? "h-14 w-14" : "h-9 w-9"}`}>
          <Icon className={big ? "h-7 w-7" : "h-[18px] w-[18px]"} strokeWidth={1.6} />
        </span>
        {big && label && <span className="text-[22px] font-semibold tracking-[-0.01em]">{label}</span>}
      </div>
      )}
    </div>
  );
}

/** A small picture of a register: circulars turned into tasks with an owner, a due date and a status. Illustration only. */
function RegisterMock() {
  const rows: [string, string, string, string, string][] = [
    ["Loan classification rules", "Credit Risk", "RA", "15 Dec", "Signed off"],
    ["Foreign exchange reporting", "Treasury", "NK", "20 Dec", "In review"],
    ["KYC update for accounts", "AML / CFT", "SH", "31 Dec", "In progress"],
  ];
  const tone: Record<string, string> = {
    "Signed off": "bg-[#3fbf87]/25 text-[#9fe5c4]",
    "In review": "bg-[#f2b13d]/25 text-[#ffd98a]",
    "In progress": "bg-[#4fb6ff]/25 text-[#a9dcff]",
  };
  return (
    <div className="relative w-[88%] rounded-[10px] border border-white/15 bg-black/30 p-2.5 text-white shadow-2xl backdrop-blur-sm">
      <div className="mb-1.5 flex items-center justify-between px-1 text-[10.5px] font-semibold uppercase tracking-[0.08em] text-white/60">
        <span>Compliance register</span>
        <span>3 of 12 due this month</span>
      </div>
      <div className="grid gap-1">
        {rows.map(([t, d, who, due, st]) => (
          <div key={t} className="grid grid-cols-[minmax(0,1fr)_auto_auto_auto] items-center gap-2 rounded-[7px] bg-white/[0.06] px-2 py-1.5 text-[11.5px]">
            <span className="min-w-0 truncate">
              <b className="font-semibold">{t}</b>
              <span className="ml-1.5 text-white/50">{d}</span>
            </span>
            <span className="grid h-5 w-5 place-items-center rounded-full bg-white/20 text-[9px] font-bold">{who}</span>
            <span className="text-white/70 tabular-nums">{due}</span>
            <span className={`rounded-full px-1.5 py-0.5 text-[10px] font-semibold ${tone[st]}`}>{st}</span>
          </div>
        ))}
      </div>
    </div>
  );
}
