"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { ArrowRight, Check, X } from "lucide-react";
import { getStoredUser } from "@/services/api";
import { useSessionUser } from "../workspace/Shell";
import { InstitutionPicker } from "../ForYou";
import { saveInstitution, useAudienceMe } from "@/services/audienceApi";
import { growthEvent, hideFor, isHidden, openInvite, useGrowth, useTeam } from "@/services/growth";

const CARD_ID = "invite-card";
const LIST_ID = "setup-checklist";

/** The Lovable-style "Invite your team" card: dark glow, one line, opens the invite dialog. Hides for 14 days when closed. */
export function InviteCard({ className = "" }: { className?: string }) {
  useGrowth();
  const hidden = isHidden(CARD_ID);
  useEffect(() => {
    if (!hidden) growthEvent("shown", CARD_ID, "dashboard");
  }, [hidden]);
  if (hidden) return null;
  return (
    <div className={`group relative overflow-hidden rounded-[16px] border border-white/10 text-white shadow-pop ${className}`} data-testid="invite-card"
      style={{ background: "radial-gradient(80% 120% at 100% 100%, #3fbf87 0%, transparent 55%), radial-gradient(60% 90% at 85% 0%, #f2b13d 0%, transparent 50%), radial-gradient(ellipse at 30% 0%, #14402f 0%, #06120d 75%)" }}>
      <button
        type="button"
        onClick={() => {
          growthEvent("clicked", CARD_ID, "dashboard");
          openInvite("invite-card");
        }}
        className="flex h-full w-full items-center gap-4 px-5 py-4 text-left"
      >
        <div className="min-w-0 flex-1">
          <p className="text-[16.5px] font-semibold">Invite your team</p>
          <p className="mt-0.5 text-[13.5px] text-white/75">Assign circulars and share one register. Free for everyone.</p>
          <span className="mt-2.5 inline-flex items-center gap-1 text-[13px] font-semibold text-[#9fe5c4] group-hover:underline">
            Invite colleagues <ArrowRight className="h-3.5 w-3.5" />
          </span>
        </div>
        <span aria-hidden className="grid h-14 w-14 shrink-0 place-items-center rounded-[18px] border border-white/25 bg-white/10 text-[26px] backdrop-blur">
          ✦
        </span>
      </button>
      <button
        type="button"
        aria-label="Hide for now"
        onClick={() => {
          growthEvent("closed", CARD_ID, "dashboard");
          hideFor(CARD_ID, 14);
        }}
        className="absolute right-1.5 top-1.5 grid h-8 w-8 place-items-center rounded-full text-white/60 hover:bg-white/10 hover:text-white"
      >
        <X className="h-4 w-4" />
      </button>
    </div>
  );
}

/**
 * "Set up your institution": five steps worked out from what the reader already has (workspace, departments,
 * colleagues, an assignment, a due date). Hides itself when all are done, or for 30 days when closed.
 */
export function SetupChecklist({ className = "" }: { className?: string }) {
  useGrowth();
  const me = getStoredUser();
  const team = useTeam(!!me);
  const hidden = isHidden(LIST_ID);
  const [all, setAll] = useState(false);
  // Institution type: the first step (it was a separate card above this one).
  const [audience, setAudience] = useAudienceMe(!!me);
  const [picking, setPicking] = useState(false);
  const [kind, setKind] = useState<string | null>(null);
  const [hasAd, setHasAd] = useState<boolean | null>(null);
  const [listed, setListed] = useState<boolean | null>(null);
  const [saving, setSaving] = useState(false);
  const saveKind = async () => {
    if (!kind) return;
    setSaving(true);
    try {
      setAudience(await saveInstitution(kind, hasAd, listed));
      setPicking(false);
      growthEvent("clicked", `${LIST_ID}:type-saved`, "dashboard");
    } finally {
      setSaving(false);
    }
  };
  const org = team.org;
  const mine = team.assignments.filter((a) => a.assigned_by_user_id === me?.id);
  const steps = [
    { id: "type", label: "Tell us your institution type", done: !!audience?.institution_type, go: () => setPicking(true), cta: "Choose", hint: "We'll flag the circulars that apply to you." },
    { id: "org", label: "Create your institution's workspace", done: !!org, go: () => openInvite("checklist"), cta: "Create" },
    { id: "dept", label: "Add your departments", done: team.departments > 0, href: org ? `/workspace/${org.id}/settings` : undefined, go: () => openInvite("checklist"), cta: "Add" },
    { id: "people", label: "Add 2 colleagues", done: team.members.length >= 3, go: () => openInvite("checklist"), cta: "Invite", note: org ? `${Math.max(0, team.members.length - 1)} of 2` : undefined },
    { id: "assign", label: "Assign your first circular", done: mine.length > 0, hint: "Open any circular and tap Assign to team." },
    { id: "due", label: "Give an assignment a due date", done: mine.some((a) => !!a.due_date), hint: "Pick a date when you assign a circular." },
  ];
  const done = steps.filter((s) => s.done).length;
  const show = !!me && !me.is_superuser && team.status === "ok" && !!audience && !hidden && done < steps.length;
  useEffect(() => {
    if (show) growthEvent("shown", LIST_ID, "dashboard");
  }, [show]);
  if (!show) return null;
  const next = steps.find((s) => !s.done);
  return (
    <section className={`rounded-[16px] border border-line bg-surface p-4 sm:p-5 ${className}`} aria-labelledby="setup-h" data-testid="setup-checklist">
      <div className="flex items-start justify-between gap-3">
        <div>
          <h2 id="setup-h" className="text-[16px] font-semibold text-ink">Set up your institution</h2>
          <p className="text-[13px] text-ink-3">{done} of {steps.length} done. Your team works best from one workspace.</p>
        </div>
        <button
          type="button"
          aria-label="Hide checklist"
          onClick={() => {
            growthEvent("closed", LIST_ID, "dashboard");
            hideFor(LIST_ID, 30);
          }}
          className="grid h-9 w-9 shrink-0 place-items-center rounded-control text-ink-3 hover:bg-sunken hover:text-ink"
        >
          <X className="h-4 w-4" />
        </button>
      </div>
      <div className="mt-3 h-1.5 overflow-hidden rounded-full bg-sunken" aria-hidden>
        <div className="h-full rounded-full bg-accent transition-all" style={{ width: `${(done / steps.length) * 100}%` }} />
      </div>
      <ol className="mt-3 grid gap-1">
        {steps.filter((s) => all || s === next).map((s) => {
          const isNext = s === next;
          return (
            <li key={s.id} className={`flex min-h-[44px] items-center gap-3 rounded-[10px] px-2 ${isNext ? "bg-accent-soft/60" : ""}`}>
              <span className={`grid h-6 w-6 shrink-0 place-items-center rounded-full border ${s.done ? "border-accent bg-accent text-white" : "border-line-strong text-transparent"}`}>
                <Check className="h-3.5 w-3.5" strokeWidth={3} />
              </span>
              <div className="min-w-0 flex-1">
                <p className={`text-[14px] ${s.done ? "text-ink-3 line-through" : "font-medium text-ink"}`}>
                  {s.label}
                  {!s.done && s.note && <span className="ml-1.5 text-[12.5px] font-normal text-ink-3">({s.note})</span>}
                </p>
                {isNext && s.hint && <p className="text-[12.5px] text-ink-3">{s.hint}</p>}
              </div>
              {!s.done && isNext && !(s.id === "type" && picking) && (s.href || s.go) && (s.href && org ? (
                <Link href={s.href} className="btn-primary h-8 shrink-0 px-3 text-[13px]" onClick={() => growthEvent("clicked", `${LIST_ID}:${s.id}`, "dashboard")}>
                  {s.cta}
                </Link>
              ) : s.go ? (
                <button type="button" className="btn-primary h-8 shrink-0 px-3 text-[13px]" onClick={() => (growthEvent("clicked", `${LIST_ID}:${s.id}`, "dashboard"), s.go!())}>
                  {s.cta}
                </button>
              ) : null)}
            </li>
          );
        })}
      </ol>
      {picking && next?.id === "type" && audience && (
        <div className="mt-2 rounded-[10px] border border-line bg-sunken/40 p-3" data-testid="setup-type-picker">
          <InstitutionPicker kinds={audience.kinds} kind={kind} hasAd={hasAd} onChange={(k, a) => (setKind(k), setHasAd(a))} listed={listed} onListed={setListed} />
          <div className="mt-3 flex gap-2">
            <button type="button" disabled={!kind || saving} onClick={saveKind} className="btn-primary h-9 px-4 text-[13px]">
              {saving ? "Saving..." : "Save"}
            </button>
            <button type="button" onClick={() => setPicking(false)} className="btn-ghost h-9 px-3 text-[13px]">
              Cancel
            </button>
          </div>
        </div>
      )}
      <button type="button" onClick={() => setAll((a) => !a)} className="mt-1 px-2 text-[12.5px] font-semibold text-accent hover:underline" aria-expanded={all}>
        {all ? "Show only the next step" : `See all ${steps.length} steps`}
      </button>
    </section>
  );
}

/** Dashboard row: the checklist and the invite card side by side on wide screens, stacked on phones. */
export default function TeamSetup() {
  const { user: me, ready } = useSessionUser();
  if (!ready || !me || me.is_superuser) return null;
  return (
    <div className="grid items-start gap-4 lg:grid-cols-[minmax(0,1fr)_340px]">
      <SetupChecklist />
      <InviteCard />
    </div>
  );
}
