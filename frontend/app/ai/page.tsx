"use client";

import { useEffect, useRef, useState } from "react";
import Link from "next/link";
import { ArrowUp, ChevronRight, Loader2, RotateCcw, Sparkles } from "lucide-react";
import {
  AUTH_CHANGED_EVENT,
  AuthUser,
  fetchCurrentUser,
  fetchResearchMatches,
  getStoredUser,
  openRegister,
  queryResearchAssistant,
  type ResearchAnswer,
  type ResearchCitation,
} from "@/services/api";
import { Notice, hasBangla } from "@/components/ui";

/**
 * Amar Circular AI (beta), owner 17 Dec 2026: the question box that used to sit on the dashboard and Search, as its
 * own tab. Starts as a heading and one big box; after a question it reads as a conversation: the question on the
 * right, the answer with numbered sources (each opens the circular at that page), follow-up questions, and the box
 * fixed at the bottom. Every answer is a fresh question to the API (no memory between turns).
 */

interface Turn {
  id: number;
  q: string;
  answer?: ResearchAnswer;
  matches?: ResearchCitation[];
  error?: string;
}

const EXAMPLES = [
  "What is the provision rate for SMA loans?",
  "What are the rules for rescheduling a defaulted loan?",
  "How much foreign currency can a traveller carry out of Bangladesh?",
  "Which circular sets the deadline for the SBS-2 return?",
];

const openHref = (docId: string, page: number) => `/dashboard?doc=${docId}&page=${page}`;

/** Follow-ups built from the circulars the answer used (no extra model call). */
function followUps(t: Turn): string[] {
  const refs = Array.from(new Set((t.answer?.citations ?? []).map((c) => c.reference_number || "").filter(Boolean)));
  const out: string[] = [];
  if (refs[0]) {
    out.push(`What are the deadlines in ${refs[0]}?`);
    out.push(`Who must follow ${refs[0]}?`);
  }
  if (refs[1]) out.push(`How does ${refs[1]} differ from ${refs[0]}?`);
  else if (refs[0]) out.push(`What did ${refs[0]} change from the earlier rules?`);
  return out.slice(0, 3);
}

function Composer({
  value,
  onChange,
  onSend,
  busy,
  big,
  status,
}: {
  value: string;
  onChange: (v: string) => void;
  onSend: () => void;
  busy: boolean;
  big?: boolean;
  status?: React.ReactNode;
}) {
  const box = useRef<HTMLTextAreaElement>(null);
  useEffect(() => {
    if (big) box.current?.focus();
  }, [big]);
  return (
    <div className={big ? "" : "rounded-[22px] border border-line bg-sunken/70 p-1.5 shadow-panel backdrop-blur"}>
      {status && <p className="flex items-center gap-2 px-3 pb-1.5 pt-1 text-[13px] font-medium text-ink-2">{status}</p>}
      <form
        onSubmit={(e) => {
          e.preventDefault();
          onSend();
        }}
        className="relative rounded-[20px] border border-line-strong bg-surface shadow-panel transition-colors focus-within:border-accent"
      >
        <label htmlFor="ai-q" className="sr-only">
          Your question
        </label>
        <textarea
          id="ai-q"
          ref={box}
          value={value}
          rows={big ? 3 : 2}
          onChange={(e) => onChange(e.target.value)}
          onKeyDown={(e) => {
            if (e.key === "Enter" && !e.shiftKey) {
              e.preventDefault();
              onSend();
            }
          }}
          placeholder={big ? "Ask a question about any circular (e.g. What is the SMA loan provision rate?)" : "Ask anything…"}
          lang={hasBangla(value) ? "bn" : undefined}
          className={`block w-full resize-none rounded-[20px] bg-transparent px-5 pt-4 text-[16px] leading-relaxed text-ink placeholder:text-ink-3 focus:outline-none ${big ? "min-h-[132px] pb-14" : "min-h-[88px] pb-12"}`}
        />
        <button
          type="submit"
          disabled={busy || value.trim().length < 3}
          aria-label="Ask"
          className="absolute bottom-3 right-3 grid h-10 w-10 place-items-center rounded-full bg-accent text-accent-ink transition-colors hover:bg-accent-hover disabled:opacity-40"
        >
          {busy ? <Loader2 className="h-4 w-4 animate-spin" /> : <ArrowUp className="h-5 w-5" strokeWidth={2.25} />}
        </button>
      </form>
    </div>
  );
}

function Sources({ list, strong }: { list: ResearchCitation[]; strong?: boolean }) {
  return (
    <ol className="space-y-2">
      {list.map((c, i) => {
        const body = (
          <>
            <span className="flex flex-wrap items-baseline gap-x-2">
              <span className="grid h-5 min-w-[20px] place-items-center rounded bg-sunken px-1 text-[11.5px] font-semibold tabular-nums text-ink-2">{i + 1}</span>
              <span className="refno">{c.reference_number || c.document_title}</span>
              <span className="text-[12.5px] font-semibold text-ink-3">Page {c.page_number}</span>
            </span>
            <blockquote
              lang={hasBangla(c.verbatim_excerpt) ? "bn" : undefined}
              className={`mt-1 line-clamp-3 whitespace-pre-wrap break-words border-l-2 pl-3 text-[13.5px] leading-[1.6] text-ink-2 ${strong ? "border-accent/50" : "border-line"}`}
            >
              {c.verbatim_excerpt}
            </blockquote>
          </>
        );
        return (
          <li key={`${c.document_id}-${c.page_number}-${i}`}>
            {c.document_id ? (
              <Link href={openHref(c.document_id, c.page_number)} className="block rounded-panel border border-line bg-surface px-3 py-2.5 transition-colors hover:border-accent/50 hover:bg-accent-soft">
                {body}
              </Link>
            ) : (
              <div className="rounded-panel border border-line bg-surface px-3 py-2.5">{body}</div>
            )}
          </li>
        );
      })}
    </ol>
  );
}

export default function AmarCircularAI() {
  const [user, setUser] = useState<AuthUser | null>(null);
  const [turns, setTurns] = useState<Turn[]>([]);
  const [q, setQ] = useState("");
  const [busy, setBusy] = useState(false);
  const counter = useRef(0);
  const end = useRef<HTMLDivElement>(null);
  const started = useRef(false);

  useEffect(() => {
    setUser(getStoredUser());
    fetchCurrentUser()
      .then(setUser)
      .catch(() => setUser(getStoredUser()));
    const on = () => setUser(getStoredUser());
    window.addEventListener(AUTH_CHANGED_EVENT, on);
    return () => window.removeEventListener(AUTH_CHANGED_EVENT, on);
  }, []);

  const ask = async (text: string) => {
    const question = text.trim();
    if (question.length < 3 || busy) return;
    if (!getStoredUser()) return openRegister("register");
    const id = ++counter.current;
    setQ("");
    setBusy(true);
    setTurns((t) => [...t, { id, q: question }]);
    const patch = (p: Partial<Turn>) => setTurns((all) => all.map((x) => (x.id === id ? { ...x, ...p } : x)));
    // Matching lines come from a local search at once; the written answer follows.
    fetchResearchMatches(question)
      .then((m) => patch({ matches: m }))
      .catch(() => undefined);
    try {
      patch({ answer: await queryResearchAssistant(question) });
    } catch (err: any) {
      patch({ error: err?.message || "Could not answer that question." });
    } finally {
      setBusy(false);
    }
  };

  // A question handed over from elsewhere (?q=…), asked once the reader is known to be signed in.
  useEffect(() => {
    if (started.current || !user) return;
    const p = new URLSearchParams(window.location.search).get("q");
    if (p) {
      started.current = true;
      window.history.replaceState(null, "", "/ai");
      void ask(p);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [user]);

  const last = turns[turns.length - 1];
  const lastAnswer = last?.answer;
  useEffect(() => {
    end.current?.scrollIntoView({ behavior: "smooth", block: "end" });
  }, [turns.length, lastAnswer]);

  if (turns.length === 0) {
    return (
      <div className="mx-auto flex min-h-[calc(100dvh-260px)] w-full max-w-[780px] flex-col justify-center pb-16 pt-8 sm:pt-14">
        <div className="mb-5 text-center">
          <h1 className="inline-flex flex-wrap items-center justify-center gap-2 text-[28px] font-semibold tracking-[-0.02em] text-ink sm:text-[36px]">
            Amar Circular AI
            <span className="beta-pill rounded-full px-2.5 py-0.5 align-middle text-[12.5px] font-semibold tracking-normal">Beta</span>
          </h1>
          <p className="mx-auto mt-2 max-w-[560px] text-[15px] leading-relaxed text-ink-3">
            Ask about any Bangladesh Bank, BSEC or NBR circular. Every answer shows the page it comes from.
          </p>
        </div>
        <Composer value={q} onChange={setQ} onSend={() => void ask(q)} busy={busy} big />
        {!user && (
          <p className="mt-3 text-center text-[13.5px] text-ink-3">
            Asking needs a free account.{" "}
            <button type="button" onClick={() => openRegister("register")} className="font-semibold text-accent hover:underline">
              Register free
            </button>
          </p>
        )}
        <div className="mt-6 grid gap-2 sm:grid-cols-2">
          {EXAMPLES.map((e) => (
            <button
              key={e}
              type="button"
              onClick={() => void ask(e)}
              className="flex items-start gap-2 rounded-panel border border-line bg-surface px-3.5 py-3 text-left text-[14px] leading-snug text-ink-2 transition-colors hover:border-accent/50 hover:text-ink"
            >
              <ChevronRight className="mt-0.5 h-4 w-4 shrink-0 text-ink-3" aria-hidden />
              {e}
            </button>
          ))}
        </div>
      </div>
    );
  }

  return (
    <div className="mx-auto flex min-h-[calc(100dvh-220px)] w-full max-w-[860px] flex-col pt-6">
      <div className="mb-4 flex items-center justify-between gap-3">
        <p className="flex items-center gap-2 text-[15px] font-semibold text-ink">
          Amar Circular AI
          <span className="beta-pill rounded-full px-2 py-0.5 text-[11.5px] font-semibold">Beta</span>
        </p>
        <button type="button" onClick={() => setTurns([])} className="btn-ghost h-9 px-2.5 text-[13.5px]" disabled={busy}>
          <RotateCcw className="h-4 w-4" strokeWidth={1.75} />
          New chat
        </button>
      </div>

      <div className="flex-1 space-y-8 pb-6" aria-live="polite">
        {turns.map((t) => (
          <article key={t.id} className="space-y-4">
            <div className="flex justify-end">
              <div className="max-w-[85%] rounded-[16px] border border-line bg-surface px-4 py-3 shadow-sm">
                <p className="text-[12.5px] font-medium text-ink-3">You</p>
                <p lang={hasBangla(t.q) ? "bn" : undefined} className="mt-0.5 whitespace-pre-wrap text-[15px] text-ink">
                  {t.q}
                </p>
              </div>
            </div>

            {t.error && <Notice kind="error">{t.error}</Notice>}

            {!t.answer && !t.error && (
              <div className="space-y-3">
                <p className="flex items-center gap-2 text-[15px] font-medium">
                  <Sparkles className="h-4 w-4 animate-pulse text-accent" aria-hidden />
                  <span className="thinking-text">Thinking…</span>
                </p>
                {t.matches && t.matches.length > 0 && (
                  <div>
                    <p className="mb-2 text-[13px] font-semibold text-ink-2">Matching lines so far</p>
                    <Sources list={t.matches.slice(0, 4)} />
                  </div>
                )}
              </div>
            )}

            {t.answer && (
              <div className="space-y-4">
                {!t.answer.is_grounded && <Notice kind="warning">Could not confirm this from the circulars. Nothing below is backed by a source page.</Notice>}
                <p lang={hasBangla(t.answer.answer) ? "bn" : undefined} className="whitespace-pre-wrap break-words text-[15.5px] leading-[1.75] text-ink">
                  {t.answer.answer}
                </p>
                {t.answer.citations.length > 0 && (
                  <div>
                    <p className="mb-2 text-[13px] font-semibold text-ink-2">Sources</p>
                    <Sources list={t.answer.citations.slice(0, 6)} strong />
                  </div>
                )}
                {t === last && followUps(t).length > 0 && (
                  <div>
                    <p className="mb-1 text-[13px] font-semibold text-ink-3">Follow-ups</p>
                    <ul className="divide-y divide-line border-y border-line">
                      {followUps(t).map((f) => (
                        <li key={f}>
                          <button
                            type="button"
                            onClick={() => void ask(f)}
                            disabled={busy}
                            className="flex w-full items-center gap-2 py-2.5 text-left text-[14.5px] text-ink-2 transition-colors hover:text-ink disabled:opacity-50"
                          >
                            <ChevronRight className="h-4 w-4 shrink-0 text-ink-3" aria-hidden />
                            {f}
                          </button>
                        </li>
                      ))}
                    </ul>
                  </div>
                )}
              </div>
            )}
          </article>
        ))}
        <div ref={end} />
      </div>

      <div className="sticky bottom-[calc(env(safe-area-inset-bottom)+72px)] z-10 pb-3 sm:bottom-4">
        <Composer
          value={q}
          onChange={setQ}
          onSend={() => void ask(q)}
          busy={busy}
          status={
            busy ? (
              <>
                <span className="h-2 w-2 animate-pulse rounded-full bg-[rgb(var(--warn))]" /> <span className="thinking-text">Thinking…</span>
              </>
            ) : last?.error ? (
              <>
                <span className="h-2 w-2 rounded-full bg-[rgb(var(--bad))]" /> Could not answer
              </>
            ) : (
              <>
                <span className="h-2 w-2 rounded-full bg-[rgb(var(--ok))]" /> Answered
              </>
            )
          }
        />
      </div>
    </div>
  );
}
