/**
 * Visitor access (owner, 2026-12-07). This file is the one place the rule lives.
 * - A visitor without an account can open FREE_LIMIT circulars in full (the public circular page or the reader).
 *   Opening one more shows the Register wall: it cannot be closed into reading; Sign in stays on it.
 * - These always need an account, from the first visit: Ask, the mind map, the full requirements and deadlines in
 *   the reader, the source pages and the original PDF panel, email, assign, read later and lists (ACCOUNT_FEATURES).
 * - The circular lists (/circulars, year, department and topic pages) stay open to everyone.
 * - Search engines are never gated: they get the same page a visitor gets on first load. The meter runs only in the
 *   browser, on top of the server-rendered page, and skips known crawlers (isCrawler).
 * Opened circulars are counted on this device (localStorage). The circular the dashboard opens by itself (the
 * newest one, on wide screens) is not counted.
 */
import { useEffect, useState, useSyncExternalStore } from "react";
import { getStoredUser } from "./api";

export const FREE_LIMIT = 2;
export const FREE_VIEWS_EVENT = "amarcircular-free-views";
// v3 (7 Dec 2026): the 7-day open period is gone; counts from the older rules do not carry over.
const KEY = "amarcircular_free_views_v3";

/** Features that need an account straight away, with the words the Register dialog uses for each. */
export const ACCOUNT_FEATURES = {
  ask: "ask questions about a circular",
  mind_map: "see the mind map",
  requirements: "see every requirement in full, with its deadline",
  dates: "see the key dates and deadlines",
  source_pages: "open the source pages",
  pdf: "open the original PDF here",
  email: "email a circular",
  assign: "assign a circular to your team",
  read_later: "save circulars to read later",
  lists: "make your own lists",
} as const;
export type AccountFeature = keyof typeof ACCOUNT_FEATURES;

const CRAWLER =
  /bot|crawl|spider|slurp|mediapartners|lighthouse|headlesschrome|google-inspectiontool|bingpreview|facebookexternalhit|embedly|quora link preview|whatsapp|telegram|discord|linkedin|skype|vkshare|w3c_validator|chrome-lighthouse|pagespeed/i;

/** True for search engines, link previews and page checkers: they are never metered or gated. */
export function isCrawler(): boolean {
  if (typeof navigator === "undefined") return true;
  return CRAWLER.test(navigator.userAgent || "");
}

function read(): string[] {
  try {
    const v = JSON.parse(localStorage.getItem(KEY) || "[]");
    return Array.isArray(v) ? v.filter((x) => typeof x === "string") : [];
  } catch {
    return [];
  }
}

function write(ids: string[]) {
  try {
    localStorage.setItem(KEY, JSON.stringify(ids));
  } catch {
    /* private mode: the count simply does not persist */
  }
  if (typeof window !== "undefined") window.dispatchEvent(new Event(FREE_VIEWS_EVENT));
}

export function viewedCount(): number {
  return read().length;
}

export function freeLeft(): number {
  return Math.max(0, FREE_LIMIT - read().length);
}

/** True when this circular may be shown in full to a visitor: already counted, or still within the limit. */
export function canViewFree(docId: string): boolean {
  if (isCrawler()) return true;
  const ids = read();
  return ids.includes(docId) || ids.length < FREE_LIMIT;
}

/** Counts a circular the visitor opened (no-op for one already counted, or once the limit is reached). */
export function countFreeView(docId: string): void {
  if (isCrawler()) return;
  const ids = read();
  if (ids.includes(docId) || ids.length >= FREE_LIMIT) return;
  write([...ids, docId]);
}

// ------------------------------------------------------------------------------------------------- the wall
// A page showing a circular past the limit raises the wall; the Register dialog (components/RegisterModal.tsx)
// listens and cannot be closed while it is up. Leaving the page, signing in or registering lowers it.

let wallOwners = 0;
const wallListeners = new Set<() => void>();
function emitWall() {
  wallListeners.forEach((l) => l());
}
export function wallUp(): boolean {
  return wallOwners > 0;
}
export function subscribeWall(l: () => void): () => void {
  wallListeners.add(l);
  return () => wallListeners.delete(l);
}
/** Raises the wall; call the returned function to lower it again. */
export function raiseWall(): () => void {
  wallOwners += 1;
  emitWall();
  let done = false;
  return () => {
    if (done) return;
    done = true;
    wallOwners = Math.max(0, wallOwners - 1);
    emitWall();
  };
}
export function useWallUp(): boolean {
  return useSyncExternalStore(subscribeWall, wallUp, () => false);
}

/**
 * The meter for one open circular. Counts it, and returns whether it is shown in full and how many free circulars
 * are left. While the circular is over the limit the wall is up. Signed-in readers are never metered.
 * `exempt` covers the circular the dashboard opens by itself.
 */
export function useCircularMeter(docId: string | null | undefined, signedIn: boolean, exempt = false) {
  const [state, setState] = useState<{ ok: boolean; left: number; metered: boolean }>({ ok: true, left: FREE_LIMIT, metered: false });
  useEffect(() => {
    // The saved session counts too: a page's first render does not know the reader yet.
    if (!docId || signedIn || getStoredUser() || isCrawler()) {
      setState({ ok: true, left: FREE_LIMIT, metered: false });
      return;
    }
    if (exempt) {
      setState({ ok: true, left: freeLeft(), metered: false });
      return;
    }
    const ok = canViewFree(docId);
    if (ok) countFreeView(docId);
    setState({ ok, left: freeLeft(), metered: true });
    const sync = () => setState((s) => ({ ...s, left: freeLeft() }));
    window.addEventListener(FREE_VIEWS_EVENT, sync);
    const lower = ok ? null : raiseWall();
    return () => {
      window.removeEventListener(FREE_VIEWS_EVENT, sync);
      lower?.();
    };
  }, [docId, signedIn, exempt]);
  return state;
}

/**
 * How many free circulars this visitor has left, kept live across the page (header, dialogs). null when nothing is
 * metered: signed in, a crawler, or before the browser has read the count.
 */
export function useFreeLeft(signedIn: boolean): number | null {
  const [left, setLeft] = useState<number | null>(null);
  useEffect(() => {
    if (signedIn || getStoredUser() || isCrawler()) {
      setLeft(null);
      return;
    }
    const sync = () => setLeft(freeLeft());
    sync();
    window.addEventListener(FREE_VIEWS_EVENT, sync);
    window.addEventListener("storage", sync);
    return () => {
      window.removeEventListener(FREE_VIEWS_EVENT, sync);
      window.removeEventListener("storage", sync);
    };
  }, [signedIn]);
  return left;
}
