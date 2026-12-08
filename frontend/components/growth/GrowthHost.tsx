"use client";

import { useEffect, useId, useRef, useState } from "react";
import { createPortal } from "react-dom";
import { usePathname } from "next/navigation";
import { X } from "lucide-react";
import { AnimatePresence, motion } from "framer-motion";
import { Modal } from "../ui";
import {
  NEWS,
  type NewsItem,
  growthEvent,
  forReader,
  isSeen,
  markSeen,
  noteRead,
  popupAllowed,
  startGrowth,
  useGrowth,
  spendPopup,
  useTeam,
} from "@/services/growth";
import InviteModal from "./InviteModal";
import NewsArt from "./NewsArt";
import NewsCta, { NewsBullets } from "./NewsCta";

const DAY = 86400000;

/** Something modal is on screen (a dialog, the register wall, the bell's panel): never stack on top of it. */
function busyScreen() {
  return !!document.querySelector('[role="dialog"], [aria-modal="true"]') || document.body.style.overflow === "hidden";
}

/** The circular open right now, if any: /dashboard?doc=<id> or /circular/<dept>/<slug>. */
function openCircular(): string | null {
  const { pathname, search } = window.location;
  if (pathname.startsWith("/circular/") && !pathname.endsWith("/links")) return pathname;
  if (pathname === "/dashboard") return new URLSearchParams(search).get("doc");
  return null;
}

const textOf = (el: Element) => (el.textContent || "").replace(/\s+/g, " ").trim();
const onScreen = (el: HTMLElement) => {
  const r = el.getBoundingClientRect();
  return r.width > 0 && r.height > 0 && r.top >= 60 && r.bottom <= window.innerHeight - 60;
};

/**
 * The visible button or link whose own text is `label` (e.g. "Assign to team"). On phones some buttons live inside
 * "More": then the "More" button next to the hidden one, with `inMore` set.
 */
function findTarget(label: string): { el: HTMLElement; inMore: boolean } | null {
  const els = Array.from(document.querySelectorAll<HTMLElement>("main button, main a")).filter((el) => !el.closest("[data-growth]") && textOf(el) === label);
  const shown = els.find(onScreen);
  if (shown) return { el: shown, inMore: false };
  for (const hidden of els) {
    for (let box = hidden.parentElement, up = 0; box && up < 4; box = box.parentElement, up++) {
      const more = Array.from(box.querySelectorAll<HTMLElement>("button")).find((b) => textOf(b) === "More" && onScreen(b));
      if (more) return { el: more, inMore: true };
    }
  }
  return null;
}

type Shown = { item: NewsItem; mode: "popup" | "corner" };

/**
 * Feature news and team nudges for a signed-in reader, mounted once in the header. At most one popup or corner card
 * per browser session (a reaction to the reader's own click is the one exception), none in their first session, none
 * while a dialog is open, and the big popup only on the dashboard. Pointer bubbles sit next to the button they are
 * about, one at a time. Also holds the invite dialog.
 */
export default function GrowthHost() {
  const { saved } = useGrowth();
  const team = useTeam(true);
  const pathname = usePathname();
  const [shown, setShown] = useState<Shown | null>(null);
  const [assignEmpty, setAssignEmpty] = useState(false);
  const landed = useRef(Date.now());
  const touched = useRef(false);

  const [mounted, setMounted] = useState(false);
  useEffect(() => {
    startGrowth();
    setMounted(true);
  }, []);

  // Count circulars opened (the "after 3 reads" nudge). The dashboard changes ?doc= without a navigation event.
  useEffect(() => {
    const t = window.setInterval(() => {
      const id = openCircular();
      if (id) noteRead(id);
    }, 1500);
    return () => window.clearInterval(t);
  }, []);

  useEffect(() => {
    landed.current = Date.now();
    touched.current = false;
    // Only the reader's own input counts: a browser restoring the scroll position on reload is not "busy".
    const on = () => (touched.current = true);
    const kinds = ["pointerdown", "keydown", "wheel", "touchmove"] as const;
    kinds.forEach((k) => window.addEventListener(k, on, { once: true, passive: true }));
    return () => kinds.forEach((k) => window.removeEventListener(k, on));
  }, [pathname]);

  // "Assign to team" with nobody to assign to: answer with an invite once that dialog is closed.
  const teamSize = team.members.length;
  const teamReady = team.status === "ok";
  useEffect(() => {
    const onClick = (e: MouseEvent) => {
      const el = (e.target as HTMLElement | null)?.closest("button");
      if (!el || !teamReady || teamSize > 1 || isSeen("nudge-assign-empty")) return;
      if ((el.textContent || "").trim() === "Assign to team") setAssignEmpty(true);
    };
    document.addEventListener("click", onClick, true);
    return () => document.removeEventListener("click", onClick, true);
  }, [teamReady, teamSize]);

  // Pick what to show. Checked every 2 s, so it waits for dialogs to close and for the team to load.
  useEffect(() => {
    if (shown) return;
    const t = window.setInterval(() => {
      if (busyScreen()) return;
      const nudges = buildNudges();
      if (assignEmpty) {
        const n = nudges.find((x) => x.id === "nudge-assign-empty");
        if (n) return show({ item: n, mode: "corner" }, true);
      }
      if (!popupAllowed()) return;
      const since = Date.now() - landed.current;
      const firstNudge = nudges.find((n) => n.id !== "nudge-assign-empty" && !isSeen(n.id));
      if (firstNudge && since > 6000) return show({ item: firstNudge, mode: "corner" });
      const popup = NEWS.find((n) => n.show === "popup" && forReader(n, team) && !isSeen(n.id));
      // The big one only on the dashboard, shortly after arriving and before the reader is busy with something.
      if (popup && pathname === "/dashboard" && since > 2500 && since < 20000 && !touched.current) return show({ item: popup, mode: "popup" });
      const corner = NEWS.find((n) => (n.show === "corner" || n.show === "popup") && forReader(n, team) && !isSeen(n.id));
      if (corner && since > 8000) return show({ item: corner, mode: "corner" });
    }, 2000);
    return () => window.clearInterval(t);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [shown, assignEmpty, pathname, team, saved]);

  function show(s: Shown, reactive = false) {
    if (!reactive) spendPopup(s.item.id);
    if (s.item.id === "nudge-assign-empty") setAssignEmpty(false);
    setShown(s);
    growthEvent("shown", s.item.id, s.mode);
  }
  function close(how: "closed" | "done") {
    if (!shown) return;
    if (how === "closed") growthEvent("closed", shown.item.id, shown.mode);
    markSeen(shown.item.id);
    setShown(null);
  }

  function buildNudges(): NewsItem[] {
    if (team.status !== "ok") return [];
    const out: NewsItem[] = [];
    const solo = team.members.length <= 1;
    const invite = { label: "Invite colleagues", action: "invite" as const };
    if (solo)
      out.push({
        id: "nudge-assign-empty",
        date: "",
        art: "assign",
        show: "corner",
        title: "Nobody to assign to yet",
        body: team.org ? `Add colleagues to ${team.org.name}, then send each circular to the person who owns it.` : "Create your institution's workspace and add colleagues, then send each circular to the person who owns it.",
        cta: invite,
      });
    const soon = team.assignments.find((a) => {
      if (a.status !== "OPEN" || !a.due_date) return false;
      const d = (new Date(`${a.due_date}T23:59:59`).getTime() - Date.now()) / DAY;
      return d >= 0 && d <= 3;
    });
    if (soon) {
      const days = Math.floor((new Date(`${soon.due_date}T23:59:59`).getTime() - Date.now()) / DAY);
      out.push({
        id: `nudge-deadline-${soon.id}`,
        date: "",
        art: "assign",
        show: "corner",
        title: `Due ${days <= 0 ? "today" : days === 1 ? "tomorrow" : `in ${days} days`}: ${soon.reference_number || soon.title}`,
        body: "Bring in the colleague who owns this. Assign it to them, or invite them if they're not here yet.",
        cta: { label: "Open circular", href: `/dashboard?doc=${soon.document_id}` },
      });
    }
    if (solo && saved.reads.length >= 3)
      out.push({
        id: "nudge-reads",
        date: "",
        art: "team",
        show: "corner",
        title: "Who else at your institution tracks these?",
        body: "Invite them, so you can assign circulars to each other and work from one register.",
        cta: invite,
      });
    if (team.org && solo && saved.soloSince && Date.now() - saved.soloSince > 7 * DAY)
      out.push({
        id: "nudge-solo",
        date: "",
        art: "workspace",
        show: "corner",
        title: `${team.org.name} is just you so far`,
        body: "Add your colleagues so assignments and deadlines reach the right people.",
        cta: invite,
      });
    return out;
  }

  // Placed on the page itself: the header's blur would otherwise trap these fixed layers inside it.
  if (!mounted) return null;
  return createPortal(
    <div data-growth>
      <InviteModal />
      <BigPopup shown={shown?.mode === "popup" ? shown.item : null} onClose={close} />
      <CornerCard shown={shown?.mode === "corner" ? shown.item : null} onClose={close} />
      <Pointer blocked={!!shown} />
    </div>,
    document.body,
  );
}

function BigPopup({ shown, onClose }: { shown: NewsItem | null; onClose: (how: "closed" | "done") => void }) {
  const id = useId();
  return (
    <Modal open={!!shown} onClose={() => onClose("closed")} labelledBy={id} width="max-w-[460px]">
      {shown && (
        <div className="relative max-h-[92dvh] overflow-y-auto overscroll-contain p-5 pb-6 sm:p-6" data-testid="news-popup" data-growth>
          <button type="button" aria-label="Close" onClick={() => onClose("closed")} className="absolute right-3 top-3 z-10 grid h-10 w-10 place-items-center rounded-full bg-black/30 text-white hover:bg-black/50">
            <X className="h-4 w-4" />
          </button>
          <NewsArt kind={shown.art} label="Amar Circular" wide={!!shown.bullets} />
          <p className="mt-4 text-[12px] font-bold uppercase tracking-[0.08em] text-accent">{shown.eyebrow || "New"}</p>
          <h2 id={id} className="mt-1 text-[22px] font-semibold leading-tight tracking-[-0.01em] text-ink">
            {shown.title}
          </h2>
          <p className="mt-2 text-[14.5px] leading-relaxed text-ink-2">{shown.body}</p>
          <NewsBullets items={shown.bullets} className="mt-4" />
          <div className="mt-5 flex flex-wrap items-center gap-2">
            <NewsCta item={shown} surface="popup" onDone={() => onClose("done")} className="btn-primary min-h-[44px] px-4 sm:min-h-0" />
            <button type="button" onClick={() => onClose("closed")} className="btn-ghost min-h-[44px] px-3 sm:min-h-0">
              Later
            </button>
          </div>
        </div>
      )}
    </Modal>
  );
}

function CornerCard({ shown, onClose }: { shown: NewsItem | null; onClose: (how: "closed" | "done") => void }) {
  if (typeof document === "undefined") return null;
  return createPortal(
    <AnimatePresence>
      {shown && (
        <motion.div
          key={shown.id}
          initial={{ opacity: 0, y: 16 }}
          animate={{ opacity: 1, y: 0 }}
          exit={{ opacity: 0, y: 16 }}
          transition={{ duration: 0.25 }}
          role="status"
          data-growth
          data-testid="news-corner"
          className="no-print fixed inset-x-3 bottom-[84px] z-[60] sm:inset-x-auto sm:bottom-5 sm:left-5 sm:w-[380px]"
        >
          <div className="relative flex gap-3 rounded-[16px] border border-line bg-surface p-3.5 pr-10 shadow-pop">
            <NewsArt kind={shown.art} size="sm" />
            <div className="min-w-0 flex-1">
              <p className="text-[14.5px] font-semibold leading-snug text-ink">{shown.title}</p>
              <p className="mt-0.5 text-[13px] leading-snug text-ink-2">{shown.body}</p>
              <div className="mt-2">
                <NewsCta item={shown} surface="corner" onDone={() => onClose("done")} className="btn-primary h-8 px-3 text-[13px]" />
              </div>
            </div>
            <button type="button" aria-label="Close" onClick={() => onClose("closed")} className="absolute right-1.5 top-1.5 grid h-9 w-9 place-items-center rounded-full text-ink-3 hover:bg-sunken hover:text-ink">
              <X className="h-4 w-4" />
            </button>
          </div>
        </motion.div>
      )}
    </AnimatePresence>,
    document.body,
  );
}

/** A small "New" bubble under (or over) the button a news item is about. Tapping the button or "Got it" ends it. */
function Pointer({ blocked }: { blocked: boolean }) {
  useGrowth();
  const [cur, setCur] = useState<{ item: NewsItem; el: HTMLElement; inMore: boolean } | null>(null);
  const [pos, setPos] = useState<{ left: number; top: number; above: boolean; arrow: number } | null>(null);
  const lastClosed = useRef(0);

  useEffect(() => {
    if (cur || blocked) return;
    const t = window.setInterval(() => {
      if (busyScreen() || Date.now() - lastClosed.current < 30000) return;
      for (const item of NEWS) {
        if (item.show !== "pointer" || !item.target || isSeen(item.id)) continue;
        const found = findTarget(item.target);
        if (found) {
          setCur({ item, ...found });
          growthEvent("shown", item.id, "pointer");
          return;
        }
      }
    }, 1500);
    return () => window.clearInterval(t);
  }, [cur, blocked]);

  useEffect(() => {
    if (!cur) return;
    const W = 280;
    const place = () => {
      if (!cur.el.isConnected) return end(false);
      const r = cur.el.getBoundingClientRect();
      const left = Math.min(Math.max(8, r.left + r.width / 2 - W / 2), window.innerWidth - W - 8);
      const above = r.bottom + 170 > window.innerHeight;
      setPos({ left, top: above ? r.top - 10 : r.bottom + 10, above, arrow: Math.min(Math.max(16, r.left + r.width / 2 - left), W - 16) });
    };
    place();
    const onTarget = () => end(true);
    cur.el.addEventListener("click", onTarget);
    window.addEventListener("scroll", place, true);
    window.addEventListener("resize", place);
    return () => {
      cur.el.removeEventListener("click", onTarget);
      window.removeEventListener("scroll", place, true);
      window.removeEventListener("resize", place);
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [cur]);

  function end(used: boolean) {
    if (!cur) return;
    growthEvent(used ? "clicked" : "closed", cur.item.id, "pointer");
    markSeen(cur.item.id);
    lastClosed.current = Date.now();
    setCur(null);
    setPos(null);
  }

  if (!cur || !pos || typeof document === "undefined") return null;
  return createPortal(
    <div
      data-growth
      data-testid="news-pointer"
      role="status"
      className="no-print fixed z-[70] w-[280px]"
      style={{ left: pos.left, top: pos.top, transform: pos.above ? "translateY(-100%)" : undefined }}
    >
      <span
        aria-hidden
        className="absolute h-3 w-3 rotate-45 bg-[#0e694d]"
        style={{ left: pos.arrow - 6, ...(pos.above ? { bottom: -5 } : { top: -5 }) }}
      />
      <div className="relative rounded-[12px] bg-[#0e694d] px-3.5 py-3 text-white shadow-pop">
        <p className="text-[11px] font-bold uppercase tracking-[0.08em] text-[#9fe5c4]">New</p>
        <p className="mt-0.5 text-[14px] font-semibold leading-snug">{cur.item.title}</p>
        <p className="mt-1 text-[12.5px] leading-snug text-white/80">{cur.item.body}</p>
        {cur.inMore && <p className="mt-1.5 text-[12.5px] font-semibold text-[#9fe5c4]">Tap More, then {cur.item.target}.</p>}
        <div className="mt-2 flex justify-end">
          <button type="button" onClick={() => end(false)} className="rounded-full bg-white/15 px-3 py-1 text-[12.5px] font-semibold hover:bg-white/25">
            Got it
          </button>
        </div>
      </div>
    </div>,
    document.body,
  );
}
