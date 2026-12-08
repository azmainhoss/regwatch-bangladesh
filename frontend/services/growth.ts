"use client";

/**
 * Feature news and team growth, all in the browser (no backend change):
 * - NEWS: the "What's new" list. Each item also says how it may appear once: a big popup, a corner card, a pointer
 *   bubble next to the button it is about, or only in the feed.
 * - What a reader has seen or closed, the circulars they opened and when their workspace was still just them, kept in
 *   localStorage. One popup per browser session; none in a reader's very first session.
 * - Their team: workspace, members, departments and assignments, loaded once per tab for the checklist and nudges.
 */
import { useSyncExternalStore } from "react";
import { track } from "./analytics";
import { fetchAssignments, type Assignment } from "./shareApi";
import { fetchDepartments, fetchMembers, fetchMyOrgs, type MemberRead, type MyOrg } from "./workspaceApi";

export const SITE_URL = "https://amarcircular.com";

export type NewsArtKind = "team" | "assign" | "email" | "ask" | "workspace" | "map";
export type NewsShow = "popup" | "corner" | "pointer" | "feed";

export interface NewsItem {
  id: string;
  date: string; // YYYY-MM-DD
  title: string;
  body: string;
  art: NewsArtKind;
  show: NewsShow;
  /** For pointers: the visible label of the button the bubble points at. */
  target?: string;
  cta?: { label: string; href?: string; action?: "invite" | "ask" };
  /** A short line above the title, e.g. "For compliance teams". */
  eyebrow?: string;
  /** Feature points shown with ticks (feed, popup). */
  bullets?: string[];
  /** Only for readers with no workspace yet, or only for readers in one. Left out: everyone. */
  audience?: "no-workspace" | "workspace";
}

const TEAM_TOOLS = [
  "Registers: every requirement becomes a task with an owner, a department and a due date",
  "My tasks: each person sees what is theirs and what is overdue",
  "Evidence and sign-off: attach the proof, your head reviews and signs it off",
  "Board report: what came this month, what is done, what is overdue, on one page",
  "Audit trail: every step recorded, ready when the inspector asks",
];

/** Newest first. Add an item here to announce something; its `show` decides how it appears the first time. */
export const NEWS: NewsItem[] = [
  {
    id: "2026-12-team-tools",
    date: "2026-12-08",
    eyebrow: "For compliance teams",
    title: "Stop tracking circulars in spreadsheets",
    body: "Give your institution one workspace where every circular turns into work your whole team can see. Free for your institution.",
    bullets: TEAM_TOOLS,
    art: "workspace",
    show: "popup",
    audience: "no-workspace",
    cta: { label: "Create your workspace", action: "invite" },
  },
  {
    id: "2026-12-team-tools-ready",
    date: "2026-12-08",
    eyebrow: "In your workspace",
    title: "Your register is ready",
    body: "Turn circulars into tasks, collect evidence and sign off, all in one place your team shares.",
    bullets: TEAM_TOOLS,
    art: "workspace",
    show: "corner",
    audience: "workspace",
    cta: { label: "Open your workspace", href: "/workspace" },
  },
  {
    id: "2026-12-invite-team",
    date: "2026-12-08",
    title: "Bring your team to Amar Circular",
    body: "Add colleagues to your institution's workspace, then send each circular to the person who owns it.",
    art: "team",
    show: "popup",
    cta: { label: "Invite colleagues", action: "invite" },
  },
  {
    id: "2026-12-assign",
    date: "2026-12-08",
    title: "Assign a circular to a colleague",
    body: "It lands on their dashboard with your note and a due date, and they get an email.",
    art: "assign",
    show: "pointer",
    target: "Assign to team",
    cta: { label: "Invite colleagues", action: "invite" },
  },
  {
    id: "2026-12-email",
    date: "2026-12-08",
    title: "Email a circular in one click",
    body: "The summary, what to do, key dates and the mind map, with the original PDF attached.",
    art: "email",
    show: "pointer",
    target: "Email",
  },
  {
    id: "2026-12-history",
    date: "2026-12-08",
    title: "See what a circular changes",
    body: "History & links shows the older circulars it amends or cancels, and the newer ones that change it.",
    art: "map",
    show: "pointer",
    target: "History & links",
  },
  {
    id: "2026-12-lists",
    date: "2026-12-08",
    title: "Keep your own lists",
    body: "Group circulars by project, audit or department. Read later keeps the ones you'll come back to.",
    art: "ask",
    show: "pointer",
    target: "Add to list",
  },
  {
    id: "2026-12-alerts",
    date: "2026-12-08",
    title: "Choose what reaches your inbox",
    body: "Instant alerts for the departments you follow, or one daily summary of everything new.",
    art: "email",
    show: "corner",
    cta: { label: "Alert settings", href: "/alerts/settings" },
  },
  {
    id: "2026-12-mind-map",
    date: "2026-12-08",
    title: "See a whole circular as a mind map",
    body: "Every requirement, date and exception on one page. Email it as a picture.",
    art: "map",
    show: "pointer",
    target: "Mind map",
  },
  {
    id: "2026-12-ask",
    date: "2026-12-08",
    title: "Ask a question across every circular",
    body: "Type a question in plain words and get the answer with the circulars it comes from.",
    art: "ask",
    show: "feed",
    cta: { label: "Ask a question", action: "ask" },
  },
];

// ---------- local state ----------

const KEY = "regwatch_growth";
const SESSION_KEY = "regwatch_growth_session";

interface Saved {
  firstSeen?: number;
  seen: Record<string, number>; // news or nudge id -> when shown as a popup, corner card or pointer and closed
  feed: Record<string, number>; // news id -> when read in the What's new feed (clears its red dot only)
  reads: string[]; // circular ids opened (last 20)
  soloSince?: number;
  hidden: Record<string, number>; // card id -> hidden until (ms)
}
interface Session {
  first?: boolean;
  popupUsed?: string;
}

function readSaved(): Saved {
  try {
    const v = JSON.parse(localStorage.getItem(KEY) || "{}");
    return { seen: {}, feed: {}, reads: [], hidden: {}, ...v };
  } catch {
    return { seen: {}, feed: {}, reads: [], hidden: {} };
  }
}
function readSession(): Session {
  try {
    return JSON.parse(sessionStorage.getItem(SESSION_KEY) || "{}");
  } catch {
    return {};
  }
}

const listeners = new Set<() => void>();
let saved: Saved = { seen: {}, feed: {}, reads: [], hidden: {} };
let session: Session = {};
let started = false;
let version = 0;

function emit() {
  version++;
  listeners.forEach((l) => l());
}
function save(next: Partial<Saved>) {
  saved = { ...saved, ...next };
  try {
    localStorage.setItem(KEY, JSON.stringify(saved));
  } catch {
    /* private mode */
  }
  emit();
}
function saveSession(next: Partial<Session>) {
  session = { ...session, ...next };
  try {
    sessionStorage.setItem(SESSION_KEY, JSON.stringify(session));
  } catch {
    /* ignore */
  }
  emit();
}

/** Called once per tab by the host. Marks a reader's very first session, so nothing pops up in it. */
export function startGrowth() {
  if (started || typeof window === "undefined") return;
  started = true;
  saved = readSaved();
  session = readSession();
  if (!saved.firstSeen) {
    saveSession({ first: true });
    save({ firstSeen: Date.now() });
  }
  window.addEventListener("storage", (e) => {
    if (e.key === KEY) {
      saved = readSaved();
      emit();
    }
  });
  emit();
}

function subscribe(l: () => void) {
  listeners.add(l);
  return () => listeners.delete(l);
}
export function useGrowth() {
  useSyncExternalStore(subscribe, () => version, () => 0);
  return { saved, session };
}

export const isSeen = (id: string) => !!saved.seen[id];
/** Whether an item is meant for this reader. Team-only items wait until the team has loaded. */
export function forReader(n: NewsItem, team: { status: string; org: unknown }) {
  if (!n.audience) return true;
  if (team.status !== "ok") return false;
  return n.audience === "workspace" ? !!team.org : !team.org;
}
/** Red dot in the feed and on the bell: not read there, and not already shown to the reader some other way. */
export const isNewInFeed = (id: string) => !saved.feed[id] && !saved.seen[id];
export const unseenNews = () => NEWS.filter((n) => forReader(n, team) && isNewInFeed(n.id));
export function markSeen(id: string) {
  if (!saved.seen[id]) save({ seen: { ...saved.seen, [id]: Date.now() } });
}
/** Reading the feed clears its dots, but a pointer can still show once next to its button. */
export function markAllNewsSeen() {
  const feed = { ...saved.feed };
  NEWS.forEach((n) => (feed[n.id] = feed[n.id] || Date.now()));
  save({ feed });
}
export const isHidden = (id: string) => (saved.hidden[id] || 0) > Date.now();
export function hideFor(id: string, days: number) {
  save({ hidden: { ...saved.hidden, [id]: Date.now() + days * 86400000 } });
}
export const popupAllowed = () => !session.first && !session.popupUsed;
export function spendPopup(id: string) {
  saveSession({ popupUsed: id });
}
export function noteRead(docId: string) {
  if (!docId || saved.reads.includes(docId)) return;
  save({ reads: [...saved.reads, docId].slice(-20) });
}

export function growthEvent(what: "shown" | "clicked" | "closed", id: string, surface: string) {
  track(`growth_${what}`, { id, surface });
}

// ---------- team status ----------

export interface Team {
  status: "idle" | "loading" | "ok" | "error";
  org: MyOrg | null;
  orgs: MyOrg[];
  members: MemberRead[];
  departments: number;
  assignments: Assignment[];
}
const EMPTY: Team = { status: "idle", org: null, orgs: [], members: [], departments: 0, assignments: [] };
let team: Team = EMPTY;
let teamLoad: Promise<void> | null = null;

export const MANAGER_ROLES = ["ORG_ADMIN", "COMPLIANCE_HEAD"];

export function loadTeam(force = false): Promise<void> {
  if (teamLoad && !force) return teamLoad;
  if (team.status === "idle") {
    team = { ...team, status: "loading" };
    emit();
  }
  teamLoad = (async () => {
    try {
      const [orgs, assignments] = await Promise.all([fetchMyOrgs(), fetchAssignments("all").catch(() => [] as Assignment[])]);
      const org = orgs[0] ?? null;
      let members: MemberRead[] = [];
      let departments = 0;
      if (org) {
        const [m, d] = await Promise.all([fetchMembers(org.id).catch(() => []), fetchDepartments(org.id).catch(() => [])]);
        members = m.filter((x) => x.status !== "DISABLED" && x.status !== "REMOVED");
        departments = d.length;
      }
      team = { status: "ok", org, orgs, members, departments, assignments };
      // Remember when a workspace was first seen with only its creator, for the "still just you" nudge.
      if (org && members.length <= 1 && !saved.soloSince) save({ soloSince: Date.now() });
      else if (members.length > 1 && saved.soloSince) save({ soloSince: undefined });
    } catch {
      team = { ...team, status: "error" };
      teamLoad = null;
    }
    emit();
  })();
  return teamLoad;
}
export function resetTeam() {
  team = EMPTY;
  teamLoad = null;
  emit();
}
export function useTeam(signedIn: boolean): Team {
  useSyncExternalStore(subscribe, () => version, () => 0);
  if (signedIn && typeof window !== "undefined" && team.status === "idle") void loadTeam();
  return team;
}

// ---------- invite modal (opened from anywhere) ----------

let inviteOpen = false;
let inviteFrom = "";
export function openInvite(from: string) {
  inviteOpen = true;
  inviteFrom = from;
  track("invite_opened", { from });
  emit();
}
export function closeInvite() {
  inviteOpen = false;
  emit();
}
export function useInviteOpen() {
  useSyncExternalStore(subscribe, () => version, () => 0);
  return { open: inviteOpen, from: inviteFrom };
}

// ---------- sharing ----------

export function shareLink(medium: string) {
  return `${SITE_URL}/?utm_source=invite&utm_medium=${medium}`;
}
export function shareText(medium: string, orgName?: string | null) {
  const team = orgName ? ` Join ${orgName} there so we can share circulars and work as one team.` : "";
  return `I track Bangladesh Bank circulars on Amar Circular: a short summary of each one, what we must do and by when.${team} It's free: ${shareLink(medium)}`;
}
