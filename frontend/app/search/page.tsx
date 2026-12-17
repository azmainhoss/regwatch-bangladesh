"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import Link from "next/link";
import { ArrowUpRight, ChevronDown, ChevronLeft, ChevronRight, FileSearch, RotateCcw, Search, SlidersHorizontal, Sparkles, X } from "lucide-react";
import { AUTH_CHANGED_EVENT, AuthUser, SearchHit, SearchSnippet, fetchCurrentUser, getStoredUser, rowLabel, searchCirculars } from "@/services/api";
import { fetchFeed, fetchFeedCounts } from "@/services/libraryApi";
import RegulatorTag from "@/components/RegulatorTag";
import StatusBadge, { PrivateTag } from "@/components/StatusBadge";
import { isQuestion } from "@/components/DashboardAsk";
import { Notice, SkeletonLine, hasBangla, titleWithoutRef } from "@/components/ui";

/**
 * Find a circular (owner, 17 Dec 2026): filters on the left, a results table with pages on the right (phones get
 * cards). Words search titles, numbers and page text; filters alone list matches newest first; with neither, the
 * newest circulars show. Questions belong to Amar Circular AI, which the box offers when it sees one.
 */

const PAGE_SIZE = 20;
const DEBOUNCE_MS = 300;

const DOC_TYPES = [
  { value: "", label: "Any type" },
  { value: "CIRCULAR", label: "Circular" },
  { value: "CIRCULAR_LETTER", label: "Circular letter" },
  { value: "GUIDELINE", label: "Guideline" },
  { value: "NOTIFICATION", label: "Notification" },
  { value: "POLICY", label: "Policy" },
];
const STATUS_OPTIONS = [
  { value: "", label: "Any status" },
  { value: "PUBLISHED_MACHINE_VERIFIED", label: "Ready" },
];
const WHEN_OPTIONS = [
  { value: "", label: "Any time" },
  { value: "30d", label: "Last 30 days" },
  { value: "12m", label: "Last 12 months" },
  { value: "3y", label: "Last 3 years" },
  { value: "year", label: "This year" },
];

interface Filters {
  regulator: string;
  department: string;
  when: string;
  doc_type: string;
  status: string;
  /** "" = best match when words are typed (else newest); "newest" = newest first always. */
  sort: string;
}
const NO_FILTERS: Filters = { regulator: "", department: "", when: "", doc_type: "", status: "", sort: "" };

function dateFrom(when: string): string {
  const d = new Date();
  if (when === "30d") d.setDate(d.getDate() - 30);
  else if (when === "12m") d.setFullYear(d.getFullYear() - 1);
  else if (when === "3y") d.setFullYear(d.getFullYear() - 3);
  else if (when === "year") d.setMonth(0, 1);
  else return "";
  return d.toISOString().slice(0, 10);
}

function shortDate(value?: string) {
  if (!value) return "";
  const d = new Date(value);
  if (Number.isNaN(d.getTime())) return value;
  return d.toLocaleDateString("en-GB", { day: "numeric", month: "short", year: "numeric" });
}

function openHref(documentId: string, page?: number) {
  return page ? `/dashboard?doc=${documentId}&page=${page}` : `/dashboard?doc=${documentId}`;
}

/** Cuts a snippet at the match offsets and wraps each match in <mark>. */
function Highlighted({ snippet }: { snippet: SearchSnippet }) {
  const { text } = snippet;
  const ranges = [...snippet.matches]
    .map(([a, b]) => [Math.max(0, a), Math.min(text.length, b)] as [number, number])
    .filter(([a, b]) => b > a)
    .sort((x, y) => x[0] - y[0]);
  const parts: React.ReactNode[] = [];
  let at = 0;
  ranges.forEach(([a, b], i) => {
    if (b <= at) return;
    const start = Math.max(a, at);
    if (start > at) parts.push(text.slice(at, start));
    parts.push(
      <mark key={i} className="rounded-[2px] bg-[rgb(var(--highlight))] px-px text-ink">
        {text.slice(start, b)}
      </mark>
    );
    at = b;
  });
  if (at < text.length) parts.push(text.slice(at));
  return (
    <span lang={hasBangla(text) ? "bn" : undefined}>
      {snippet.starts_mid_text && "… "}
      {parts}
      {snippet.ends_mid_text && " …"}
    </span>
  );
}

/** Page numbers around the current one: 1 … 4 5 [6] 7 8 … 20. */
function pageWindow(current: number, last: number): Array<number | "…"> {
  if (last <= 7) return Array.from({ length: last }, (_, i) => i + 1);
  const out: Array<number | "…"> = [1];
  const from = Math.max(2, current - 2);
  const to = Math.min(last - 1, current + 2);
  if (from > 2) out.push("…");
  for (let i = from; i <= to; i++) out.push(i);
  if (to < last - 1) out.push("…");
  out.push(last);
  return out;
}

function Field({ label, htmlFor, hint, children }: { label: string; htmlFor: string; hint?: string; children: React.ReactNode }) {
  return (
    <div>
      <label htmlFor={htmlFor} className="mb-1.5 block text-[13.5px] font-semibold text-ink">
        {label}
      </label>
      {children}
      {hint && <p className="mt-1 text-[12.5px] text-ink-3">{hint}</p>}
    </div>
  );
}

export default function FindCircularPage() {
  const [currentUser, setCurrentUser] = useState<AuthUser | null>(null);
  const [ready, setReady] = useState(false);
  const [q, setQ] = useState("");
  const [filters, setFilters] = useState<Filters>(NO_FILTERS);
  const [page, setPage] = useState(1);
  const [showFilters, setShowFilters] = useState(false);
  const [moreFilters, setMoreFilters] = useState(false);

  const [hits, setHits] = useState<SearchHit[]>([]);
  const [total, setTotal] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const requestId = useRef(0);
  const controller = useRef<AbortController | null>(null);
  const lastQ = useRef<string | null>(null);
  const tableTop = useRef<HTMLDivElement>(null);

  const [departments, setDepartments] = useState<string[]>([]);
  const [regulators, setRegulators] = useState<Array<{ code: string; label: string }>>([]);
  useEffect(() => {
    fetchFeedCounts("BB")
      .then((c) => setDepartments(c.departments.map((d) => d.code)))
      .catch(() => {});
    fetchFeedCounts()
      .then((c) => setRegulators(c.regulators ?? []))
      .catch(() => {});
  }, []);

  useEffect(() => {
    setCurrentUser(getStoredUser());
    fetchCurrentUser()
      .then((u) => setCurrentUser(u))
      .catch(() => setCurrentUser(getStoredUser()));
    const onAuthChanged = () => setCurrentUser(getStoredUser());
    window.addEventListener(AUTH_CHANGED_EVENT, onAuthChanged);
    return () => window.removeEventListener(AUTH_CHANGED_EVENT, onAuthChanged);
  }, []);

  // Read the address bar once, so back and refresh keep the search. Old ?tab=ask links go to Amar Circular AI.
  useEffect(() => {
    const p = new URLSearchParams(window.location.search);
    if (p.get("tab") === "ask") {
      window.location.replace(`/ai${p.get("q") ? `?q=${encodeURIComponent(p.get("q") || "")}` : ""}`);
      return;
    }
    setQ(p.get("q") || "");
    setFilters({
      regulator: (p.get("regulator") || "").toUpperCase(),
      department: p.get("department") || "",
      when: p.get("when") || "",
      doc_type: p.get("doc_type") || "",
      status: p.get("status") || "",
      sort: p.get("sort") === "newest" ? "newest" : "",
    });
    setPage(Math.max(1, Number(p.get("page")) || 1));
    if (p.get("doc_type") || p.get("status") || p.get("sort")) setMoreFilters(true);
    setReady(true);
  }, []);

  useEffect(() => {
    if (!ready) return;
    const p = new URLSearchParams();
    if (q.trim()) p.set("q", q.trim());
    (Object.keys(filters) as Array<keyof Filters>).forEach((k) => filters[k] && p.set(k, filters[k]));
    if (page > 1) p.set("page", String(page));
    const qs = p.toString();
    window.history.replaceState(null, "", qs ? `/search?${qs}` : "/search");
  }, [ready, q, filters, page]);

  const words = isQuestion(q) ? "" : q.trim();
  const hasFilter = Object.entries(filters).some(([k, v]) => k !== "sort" && !!v);

  const run = useCallback(async (text: string, f: Filters, pageNo: number) => {
    const id = ++requestId.current;
    controller.current?.abort();
    const ctl = new AbortController();
    controller.current = ctl;
    setLoading(true);
    setError(null);
    const offset = (pageNo - 1) * PAGE_SIZE;
    try {
      const filtered = !!text || Object.entries(f).some(([k, v]) => k !== "sort" && !!v);
      if (filtered) {
        const res = await searchCirculars(
          {
            q: text,
            department: f.department,
            regulator: f.regulator,
            date_from: dateFrom(f.when),
            sort: f.sort === "newest" || !text ? "newest" : "relevance",
            doc_type: f.doc_type,
            status: f.status,
            limit: PAGE_SIZE,
            offset,
          },
          ctl.signal
        );
        if (id !== requestId.current) return;
        setHits(res.results);
        setTotal(res.total);
      } else {
        // Nothing asked yet: the newest circulars from every regulator.
        const res = await fetchFeed({ limit: PAGE_SIZE, offset }, ctl.signal);
        if (id !== requestId.current) return;
        setHits(
          res.items.map((d) => ({
            document_id: d.id,
            reference_number: d.reference_number,
            title: d.title,
            title_bn: d.title_bn,
            publication_date: d.publication_date,
            publication_status: d.publication_status,
            document_type: d.document_type,
            department_code: d.department_code,
            issuer_code: d.issuer_code,
            current_version_id: d.current_version_id,
            is_private: !!d.is_private,
            title_match: false,
            matching_pages: 0,
            snippets: [],
          }))
        );
        setTotal(res.total);
      }
    } catch (err: any) {
      if (err?.name === "AbortError" || id !== requestId.current) return;
      setError(err?.message || "Search failed.");
    } finally {
      if (id === requestId.current) setLoading(false);
    }
  }, []);

  // Typing waits 300 ms; filters and pages do not. A new search goes back to page 1.
  useEffect(() => {
    if (!ready) return;
    const typing = lastQ.current !== null && lastQ.current !== words;
    lastQ.current = words;
    const t = window.setTimeout(() => run(words, filters, page), typing ? DEBOUNCE_MS : 0);
    return () => window.clearTimeout(t);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [ready, words, filters, page, currentUser?.id]);
  useEffect(() => () => controller.current?.abort(), []);

  const setFilter = (key: keyof Filters, value: string) => {
    setFilters((f) => ({ ...f, [key]: value }));
    setPage(1);
  };
  const lastPage = Math.max(1, Math.ceil(total / PAGE_SIZE));
  const goPage = (n: number) => {
    setPage(Math.min(Math.max(1, n), lastPage));
    tableTop.current?.scrollIntoView({ behavior: "smooth", block: "start" });
  };
  const reset = () => {
    setQ("");
    setFilters(NO_FILTERS);
    setPage(1);
  };
  const multiReg = regulators.length > 1;
  const activeCount = Object.entries(filters).filter(([, v]) => !!v).length;
  const heading = words || hasFilter ? "Search results" : "Newest circulars";

  return (
    <div className="grid gap-8 pb-14 pt-6 lg:grid-cols-[300px_minmax(0,1fr)] lg:gap-12 lg:pt-10">
      {/* Filters */}
      <aside aria-label="Search filters" className="lg:sticky lg:top-[calc(var(--ticker-h,0px)+96px)] lg:self-start">
        <h1 className="text-[26px] font-semibold tracking-[-0.02em] text-ink">Find a circular</h1>
        <p className="mt-1 text-[14px] leading-relaxed text-ink-3">
          By number, title or any words inside it.
        </p>
        <div className="mt-7 space-y-5">
          <Field label="Words or circular number" htmlFor="find-q">
            <div className="relative">
              <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-ink-3" aria-hidden />
              <input
                id="find-q"
                value={q}
                onChange={(e) => {
                  setQ(e.target.value);
                  setPage(1);
                }}
                placeholder="e.g. BRPD 15 or remittance"
                lang={hasBangla(q) ? "bn" : undefined}
                className="field h-11 pl-9 pr-9"
                autoComplete="off"
              />
              {q && (
                <button type="button" onClick={() => setQ("")} aria-label="Clear" className="absolute right-2 top-1/2 grid h-7 w-7 -translate-y-1/2 place-items-center rounded-control text-ink-3 hover:bg-sunken">
                  <X className="h-4 w-4" />
                </button>
              )}
            </div>
          </Field>
          {isQuestion(q) && (
            <Link
              href={`/ai?q=${encodeURIComponent(q.trim())}`}
              className="flex items-start gap-2 rounded-panel border border-accent/30 bg-accent-soft px-3 py-2.5 text-[13.5px] text-ink hover:border-accent/60"
            >
              <Sparkles className="mt-0.5 h-4 w-4 shrink-0 text-accent" aria-hidden />
              <span>
                That looks like a question. <span className="font-semibold text-accent">Ask Amar Circular AI</span>
              </span>
            </Link>
          )}
          {/* Phones and tablets: the filters fold away so the results stay near the top. */}
          <button
            type="button"
            onClick={() => setShowFilters((v) => !v)}
            aria-expanded={showFilters}
            className="btn-secondary h-10 w-full justify-between lg:hidden"
          >
            <span className="flex items-center gap-2">
              <SlidersHorizontal className="h-4 w-4" strokeWidth={1.75} />
              Filters{activeCount > 0 ? ` (${activeCount})` : ""}
            </span>
            <ChevronDown className={`h-4 w-4 transition-transform ${showFilters ? "rotate-180" : ""}`} />
          </button>
          <div className={`${showFilters ? "grid" : "hidden"} grid-cols-2 gap-4 lg:grid lg:grid-cols-1 lg:gap-5`}>
            <Field label="Issued by" htmlFor="find-reg">
              <select
                id="find-reg"
                className="field h-11"
                value={filters.regulator}
                onChange={(e) => {
                  setFilters((f) => ({ ...f, regulator: e.target.value, department: e.target.value && e.target.value !== "BB" ? "" : f.department }));
                  setPage(1);
                }}
              >
                <option value="">All regulators</option>
                {(multiReg ? regulators : [{ code: "BB", label: "Bangladesh Bank" }]).map((r) => (
                  <option key={r.code} value={r.code}>
                    {r.code === "BB" ? "Bangladesh Bank" : r.label}
                  </option>
                ))}
              </select>
            </Field>
            <Field label="Department" htmlFor="find-dept">
              <select
                id="find-dept"
                className="field h-11"
                value={filters.department}
                disabled={!!filters.regulator && filters.regulator !== "BB"}
                onChange={(e) => {
                  // A Bangladesh Bank department; the API takes a department or a regulator, never both.
                  setFilters((f) => ({ ...f, department: e.target.value, regulator: e.target.value ? "" : f.regulator }));
                  setPage(1);
                }}
              >
                <option value="">All departments</option>
                {departments.map((d) => (
                  <option key={d} value={d}>
                    {d}
                  </option>
                ))}
              </select>
            </Field>
            <Field label="Published" htmlFor="find-when">
              <select id="find-when" className="field h-11" value={filters.when} onChange={(e) => setFilter("when", e.target.value)}>
                {WHEN_OPTIONS.map((o) => (
                  <option key={o.value} value={o.value}>
                    {o.label}
                  </option>
                ))}
              </select>
            </Field>
            <button
              type="button"
              onClick={() => setMoreFilters((v) => !v)}
              aria-expanded={moreFilters}
              className="col-span-2 flex items-center gap-1 text-left text-[13.5px] font-semibold text-accent hover:underline lg:col-span-1"
            >
              <ChevronDown className={`h-4 w-4 transition-transform ${moreFilters ? "rotate-180" : ""}`} />
              {moreFilters ? "Fewer filters" : "More filters"}
            </button>
            {moreFilters && (
              <>
            <Field label="Type" htmlFor="find-type">
              <select id="find-type" className="field h-11" value={filters.doc_type} onChange={(e) => setFilter("doc_type", e.target.value)}>
                {DOC_TYPES.map((o) => (
                  <option key={o.value} value={o.value}>
                    {o.label}
                  </option>
                ))}
              </select>
            </Field>
            <Field label="Status" htmlFor="find-status">
              <select id="find-status" className="field h-11" value={filters.status} onChange={(e) => setFilter("status", e.target.value)}>
                {STATUS_OPTIONS.map((o) => (
                  <option key={o.value} value={o.value}>
                    {o.label}
                  </option>
                ))}
              </select>
            </Field>
            <Field label="Sort by" htmlFor="find-sort">
              <select id="find-sort" className="field h-11" value={filters.sort} onChange={(e) => setFilter("sort", e.target.value)}>
                <option value="">Best match</option>
                <option value="newest">Newest first</option>
              </select>
            </Field>
              </>
            )}
          </div>
          <button type="button" onClick={reset} disabled={!q && !hasFilter && !filters.sort} className={`${showFilters ? "flex" : "hidden"} btn-secondary h-11 w-full justify-center lg:flex`}>
            <RotateCcw className="h-4 w-4" strokeWidth={1.75} />
            Reset search
          </button>
        </div>
      </aside>

      {/* Results */}
      <section aria-label="Results" ref={tableTop} className="min-w-0 scroll-mt-[calc(var(--ticker-h,0px)+96px)]">
        <div className="overflow-hidden rounded-panel border border-line bg-surface shadow-panel">
          <div className="flex items-center gap-2 border-b border-line px-6 py-4">
            <FileSearch className="h-4 w-4 text-ink-3" aria-hidden />
            <h2 className="text-[14.5px] font-semibold text-ink">{heading}</h2>
            <span className="rounded-full bg-sunken px-2 py-0.5 text-[12.5px] font-semibold tabular-nums text-ink-2">{loading && !hits.length ? "…" : total.toLocaleString("en")}</span>
          </div>

          {error && (
            <div className="p-4">
              <Notice kind="error">{error}</Notice>
            </div>
          )}

          {loading && hits.length === 0 ? (
            <div className="space-y-3 p-4">
              {Array.from({ length: 6 }).map((_, i) => (
                <SkeletonLine key={i} />
              ))}
            </div>
          ) : !error && hits.length === 0 ? (
            <div className="px-6 py-14 text-center">
              <p className="text-[15px] font-semibold text-ink">No circulars match</p>
              <p className="mt-1 text-[14px] text-ink-3">Try fewer words or clear a filter.</p>
            </div>
          ) : (
            <div className={loading ? "opacity-60 transition-opacity" : ""}>
              {/* Wide screens: a table */}
              <table className="hidden w-full text-left md:table">
                <thead>
                  <tr className="border-b border-line text-[12.5px] font-medium uppercase tracking-[0.04em] text-ink-3">
                    <th scope="col" className="px-6 py-3">Circular</th>
                    <th scope="col" className="w-[130px] px-4 py-3">Issued</th>
                    <th scope="col" className="w-[90px] px-6 py-3 text-right">
                      <span className="sr-only">Open</span>
                    </th>
                  </tr>
                </thead>
                <tbody>
                  {hits.map((h) => (
                    <tr key={h.document_id} className="group border-b border-line/70 last:border-b-0 hover:bg-sunken/40">
                      <td className="px-6 py-4 align-top">
                        <Link href={openHref(h.document_id, h.snippets[0]?.page_number)} className="block">
                          <span className="flex flex-wrap items-center gap-2">
                            {multiReg && <RegulatorTag code={h.issuer_code} />}
                            <span className="refno">{multiReg ? rowLabel(h) : h.reference_number || "Circular"}</span>
                            <StatusBadge status={h.publication_status} size="sm" reader />
                            {h.is_private && <PrivateTag />}
                          </span>
                          <span lang={hasBangla(h.title) ? "bn" : undefined} className="mt-1 line-clamp-2 text-[15px] font-medium leading-snug text-ink group-hover:text-accent">
                            {titleWithoutRef(h.title, h.reference_number)}
                          </span>
                          {h.snippets[0] && (
                            <span className="mt-1 line-clamp-2 text-[13px] leading-relaxed text-ink-3">
                              <span className="font-semibold text-ink-2">p. {h.snippets[0].page_number}: </span>
                              <Highlighted snippet={h.snippets[0]} />
                            </span>
                          )}
                        </Link>
                      </td>
                      <td className="whitespace-nowrap px-4 py-4 align-top text-[13.5px] tabular-nums text-ink-3">{shortDate(h.publication_date)}</td>
                      <td className="px-6 py-4 text-right align-top">
                        <Link href={openHref(h.document_id, h.snippets[0]?.page_number)} className="inline-flex items-center gap-0.5 text-[13.5px] font-semibold text-accent hover:underline">
                          View
                          <ArrowUpRight className="h-3.5 w-3.5" aria-hidden />
                        </Link>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>

              {/* Phones: cards */}
              <ul className="divide-y divide-line md:hidden">
                {hits.map((h) => (
                  <li key={h.document_id}>
                    <Link href={openHref(h.document_id, h.snippets[0]?.page_number)} className="block px-4 py-4 active:bg-sunken">
                      <span className="flex flex-wrap items-center gap-1.5">
                        {multiReg && <RegulatorTag code={h.issuer_code} />}
                        <span className="refno">{multiReg ? rowLabel(h) : h.reference_number || "Circular"}</span>
                        <StatusBadge status={h.publication_status} size="sm" reader />
                        <span className="ml-auto text-[12.5px] tabular-nums text-ink-3">{shortDate(h.publication_date)}</span>
                      </span>
                      <span lang={hasBangla(h.title) ? "bn" : undefined} className="mt-1 line-clamp-2 text-[15px] font-medium leading-snug text-ink">
                        {titleWithoutRef(h.title, h.reference_number)}
                      </span>
                      {h.snippets[0] && (
                        <span className="mt-1 line-clamp-2 text-[13px] text-ink-3">
                          <span className="font-semibold text-ink-2">p. {h.snippets[0].page_number}: </span>
                          <Highlighted snippet={h.snippets[0]} />
                        </span>
                      )}
                    </Link>
                  </li>
                ))}
              </ul>
            </div>
          )}

          {lastPage > 1 && (
            <nav aria-label="Pages" className="flex flex-wrap items-center justify-between gap-2 border-t border-line px-6 py-4">
              <button type="button" onClick={() => goPage(page - 1)} disabled={page <= 1} className="btn-secondary h-9 px-3 disabled:opacity-40">
                <ChevronLeft className="h-4 w-4" />
                Previous
              </button>
              <span className="hidden items-center gap-1 sm:flex">
                {pageWindow(page, lastPage).map((n, i) =>
                  n === "…" ? (
                    <span key={`gap-${i}`} className="px-1.5 text-ink-3">
                      …
                    </span>
                  ) : (
                    <button
                      key={n}
                      type="button"
                      onClick={() => goPage(n)}
                      aria-current={n === page ? "page" : undefined}
                      className={`h-9 min-w-[36px] rounded-control px-2 text-[13.5px] font-semibold tabular-nums ${n === page ? "bg-sunken text-ink ring-1 ring-inset ring-line-strong" : "text-ink-2 hover:bg-sunken"}`}
                    >
                      {n}
                    </button>
                  )
                )}
              </span>
              <span className="text-[13px] tabular-nums text-ink-3 sm:hidden">
                Page {page} of {lastPage}
              </span>
              <button type="button" onClick={() => goPage(page + 1)} disabled={page >= lastPage} className="btn-secondary h-9 px-3 disabled:opacity-40">
                Next
                <ChevronRight className="h-4 w-4" />
              </button>
            </nav>
          )}
        </div>
      </section>
    </div>
  );
}
