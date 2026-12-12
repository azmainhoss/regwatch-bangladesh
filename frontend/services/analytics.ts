"use client";

import posthog from "posthog-js";
import type { AuthUser } from "./api";

/**
 * Visitor analytics (PostHog): page views, time on page, clicks, session replays, and who the signed-in reader is.
 * Runs only on the live site, so local testing never adds fake visits. Set NEXT_PUBLIC_POSTHOG_KEY to override the key.
 * Traffic goes through /ingest on our own domain (next.config.js) so ad blockers do not drop it.
 */
const KEY = process.env.NEXT_PUBLIC_POSTHOG_KEY || "phc_sP95nqxmXLz5pS5QxaXcVxm856LEzHQS87MUj43gMZfg";
const LIVE_HOSTS = ["amarcircular.com", "www.amarcircular.com"];

let started = false;

/**
 * Dead clicks that are not bugs, so they are not sent (checked against PostHog data, 12 Dec 2026):
 * - form fields: a native dropdown opens outside the page, and focusing a text box changes nothing PostHog can see;
 * - blank page space (body, main), and plain text or padding inside a dialog;
 * - anything marked data-no-deadclick.
 * Only the clicked element itself is checked, so a dead button or link (or the dialog backdrop) is still reported.
 */
const FIELD_TAGS = new Set(["input", "select", "option", "textarea", "label"]);
const BLANK_TAGS = new Set(["html", "body", "main"]);
const TEXT_TAGS = new Set(["p", "h1", "h2", "h3", "span", "div"]);

type El = { tag_name?: string; [k: string]: unknown };

function clickedChain(props: Record<string, any>): El[] {
  if (Array.isArray(props.$elements)) return props.$elements as El[];
  const chain = typeof props.$elements_chain === "string" ? props.$elements_chain : "";
  // "tag.class:attr__x=..;parent..": the tag name comes before the first "." or ":".
  return chain ? chain.split(";").map((part: string) => ({ tag_name: part.split(/[.:]/)[0], raw: part })) : [];
}

export function isFalseDeadClick(props: Record<string, any> | undefined): boolean {
  if (!props) return false;
  const chain = clickedChain(props);
  const tag = String(chain[0]?.tag_name || "").toLowerCase();
  if (!tag) return false;
  if (FIELD_TAGS.has(tag) || BLANK_TAGS.has(tag)) return true;
  if (JSON.stringify(chain[0]).includes("data-no-deadclick")) return true;
  const inControl = chain.some((el) => ["a", "button"].includes(String(el.tag_name || "").toLowerCase()));
  const inDialog = chain.some((el) => JSON.stringify(el).includes("aria-modal"));
  return inDialog && !inControl && TEXT_TAGS.has(tag);
}

function enabled(): boolean {
  if (typeof window === "undefined" || !KEY.startsWith("phc_")) return false;
  return LIVE_HOSTS.includes(window.location.hostname) || process.env.NEXT_PUBLIC_POSTHOG_ANY_HOST === "1";
}

export function startAnalytics() {
  if (started || !enabled()) return;
  started = true;
  posthog.init(KEY, {
    api_host: "/ingest",
    ui_host: "https://us.posthog.com",
    defaults: "2025-11-30", // page views on every in-app navigation, page-leave with time on page
    person_profiles: "always", // a profile for every visitor, signed in or not
    capture_pageleave: true,
    autocapture: true,
    enable_heatmaps: true,
    capture_dead_clicks: true,
    session_recording: {
      maskAllInputs: true, // typed text (passwords, emails) never leaves the browser
    },
    before_send: (event) => {
      if (event && event.event === "$dead_click" && isFalseDeadClick(event.properties)) return null;
      if (event && (event.event === "$pageview" || event.event === "$pageleave")) {
        event.properties = { ...event.properties, page_title: document.title };
      }
      return event;
    },
  });
}

/** Ties the visitor's past and future visits to their account. */
export function identifyUser(user: AuthUser | null) {
  if (!started) return;
  if (!user) {
    // Signed out: start a fresh anonymous visitor, but only if this browser was tied to someone.
    if (posthog.get_property("$user_state") === "identified") posthog.reset();
    return;
  }
  posthog.identify(user.id, {
    email: user.email,
    name: user.full_name,
    phone: user.phone_number || undefined,
    is_admin: user.is_superuser,
  });
}

/** Company, designation and the like, as the reader enters them. */
export function setPersonDetails(details: Record<string, string | undefined>) {
  if (!started) return;
  const clean = Object.fromEntries(Object.entries(details).filter(([, v]) => v && v.trim()));
  if (Object.keys(clean).length) posthog.setPersonProperties(clean);
}

/** A named action worth counting on its own (asked a question, downloaded a PDF, ...). */
export function track(event: string, properties?: Record<string, unknown>) {
  if (!started) return;
  posthog.capture(event, properties);
}
