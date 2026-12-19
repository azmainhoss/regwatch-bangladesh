"use client";

import { Suspense, useEffect, useRef, useState } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import { AnimatePresence, motion } from "framer-motion";
import { FileSearch, Search, X } from "lucide-react";
import {
  AUTH_CHANGED_EVENT,
  AuthUser,
  DocumentItem,
  DocumentPage,
  Institution,
  fetchCurrentUser,
  fetchDocument,
  fetchDocumentPages,
  fetchInstitutions,
  getStoredUser,
  queryResearchAssistant,
  fetchResearchMatches,
  type ResearchCitation,
  openRegister,
  docLabel,
  rowLabel,
} from "@/services/api";
import { pageCorrected } from "@/services/claimsStore";
import AccountModal from "@/components/AccountModal";
import MyCircularUpload from "@/components/MyCircularUpload";
import CircularDetail, { QaResponse } from "@/components/CircularDetail";
import type { PageHighlight } from "@/components/PagePanel";
import StatusBadge, { InForceBadge, PrivateTag } from "@/components/StatusBadge";
import { inForceOf, seedDocuments, useRelState } from "@/services/relationshipsStore";
import { SEARCH_INPUT_ID } from "@/components/AppHeader";
import { EASE_OUT, EmptyState, Notice, SkeletonLine, titleWithoutRef } from "@/components/ui";
import FilterMenu from "@/components/FilterMenu";
import DashboardCards, { BOX_HINTS, type Box } from "@/components/DashboardCards";
import AssignedPanel from "@/components/AssignedPanel";
import { QuickSave } from "@/components/SaveButtons";
import TeamSetup from "@/components/growth/TeamSetup";
import { RegulatorOffer, RowForYou } from "@/components/ForYou";
import RegulatorTag from "@/components/RegulatorTag";
import { fetchFeed, fetchFeedCounts, fetchTopicNames, type Choice, type FeedCounts } from "@/services/libraryApi";
import { toggleKind, useLists } from "@/services/listsStore";

const PAGE_SIZE = 30;

// Full names for Bangladesh Bank departments whose database name is only the code.
const DEPT_NAMES: Record<string, string> = {
  ABD: "Accounts and Budgeting Department",
  ACD: "Agricultural Credit Department",
  BFIU: "Bangladesh Financial Intelligence Unit",
  BRD: "Bank Resolution Department",
  DFIM: "Department of Financial Institutions and Markets",
  DMD: "Debt Management Department",
  FEOD: "Foreign Exchange Operation Department",
  SMESPD: "SME and Special Programmes Department",
};

/** "Expected credit loss (ECL)" -> "Expected credit loss", for the small tags on list rows. */
function shortTopic(label: string) {
  return label.replace(/ \(.*\)$/, "");
}

function shortDate(value?: string) {
  if (!value) return "";
  const d = new Date(value);
  if (Number.isNaN(d.getTime())) return value;
  return d.toLocaleDateString("en-GB", { day: "numeric", month: "short", year: "numeric" });
}

function CircularsPageInner() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const docParam = searchParams.get("doc");
  const boxParam = searchParams.get("box");
  const pageParam = searchParams.get("page");
  const versionParam = searchParams.get("version");
  const rel = useRelState();
  const [currentUser, setCurrentUser] = useState<AuthUser | null>(null);
  const [accountOpen, setAccountOpen] = useState(false);

  const [documents, setDocuments] = useState<DocumentItem[]>([]);
  const [institutions, setInstitutions] = useState<Institution[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);
  // Filters live in the address too (?dept=BRPD&topic=ECL&q=...), so a view can be shared and Back restores it.
  const [search, setSearch] = useState(() => searchParams.get("q") || "");
  const [dept, setDept] = useState(() => (searchParams.get("dept") || "ALL").toUpperCase());
  const [reg, setReg] = useState(() => (searchParams.get("reg") || "ALL").toUpperCase());
  const [topic, setTopic] = useState(() => (searchParams.get("topic") || "ALL").toUpperCase());
  const [box, setBox] = useState<Box | null>(() => (["today", "week", "month", "later"].includes(boxParam || "") ? (boxParam as Box) : null));
  const [total, setTotal] = useState(0);
  const [loadingMore, setLoadingMore] = useState(false);
  const [counts, setCounts] = useState<FeedCounts | null>(null);
  const [topicNames, setTopicNames] = useState<Record<string, string>>({});
  const feedRequest = useRef(0);
  const lists = useLists();

  const [selectedDoc, setSelectedDoc] = useState<DocumentItem | null>(null);
  const [docPages, setDocPages] = useState<DocumentPage[]>([]);
  const selectedDocIdRef = useRef<string | null>(null);
  const [pageNumber, setPageNumber] = useState(1);
  const [pagePanelOpen, setPagePanelOpen] = useState(false);
  const [highlight, setHighlight] = useState<PageHighlight | null>(null);
  const [detailError, setDetailError] = useState<string | null>(null);
  // Set when a register item opened an older version of the circular: its pages are shown instead of the current ones.
  const [viewVersion, setViewVersion] = useState<string | null>(null);
  const viewVersionRef = useRef<string | null>(null);
  viewVersionRef.current = viewVersion;


  const [qaQuery, setQaQuery] = useState("");
  const [qaLoading, setQaLoading] = useState(false);
  const [qaResponse, setQaResponse] = useState<QaResponse | null>(null);
  const [qaMatches, setQaMatches] = useState<ResearchCitation[] | null>(null);
  const qaAskId = useRef(0);
  const [qaError, setQaError] = useState<string | null>(null);

  // Ignores answers for a circular the user has already moved away from.
  const selectionToken = useRef(0);
  // True when the page was opened by a "?doc=<id>&page=<n>" link, so the first-circular default never overrides it.
  const deepLinkRequested = useRef(false);
  // Latest values for effects that must not re-run when they change.
  const selectedRef = useRef<DocumentItem | null>(null);
  const pageNumberRef = useRef(1);
  const panelOpenRef = useRef(false);
  // Set when a circular was just opened at phone width, so its detail is scrolled into view.
  const wantScroll = useRef(false);
  const openedByLink = useRef(false);
  selectedRef.current = selectedDoc;
  const userRef = useRef<AuthUser | null>(null);
  const autoPickRef = useRef<string | null>(null);
  userRef.current = currentUser;
  pageNumberRef.current = pageNumber;
  panelOpenRef.current = pagePanelOpen;

  useEffect(() => {
    // Show the cached user immediately, then confirm the role with GET /auth/me.
    setCurrentUser(getStoredUser());
    fetchCurrentUser()
      .then((u) => setCurrentUser(u))
      .catch(() => setCurrentUser(getStoredUser()));
    const onAuthChanged = () => setCurrentUser(getStoredUser());
    window.addEventListener(AUTH_CHANGED_EVENT, onAuthChanged);
    return () => window.removeEventListener(AUTH_CHANGED_EVENT, onAuthChanged);
  }, []);

  const handleSelectDoc = async (doc: DocumentItem, version?: string | null, auto = false) => {
    const token = ++selectionToken.current;
    // The newest circular opened by itself on wide screens is not counted against a visitor's free circulars.
    if (auto) autoPickRef.current = doc.id;
    else if (autoPickRef.current !== doc.id) autoPickRef.current = null;
    if (typeof window !== "undefined" && window.innerWidth < 1024) wantScroll.current = true;
    setSelectedDoc(doc);
    selectedDocIdRef.current = doc.id;
    setPageNumber(1);
    setHighlight(null);
    setQaResponse(null);
    setQaMatches(null);
    setQaError(null);
    setDetailError(null);
    const older = version && version !== doc.current_version_id ? version : null;
    setViewVersion(older);

    if (older || (doc.versions && doc.versions.length > 0)) {
      // The current version is the one the analysis and its quotes point at, unless a link asked for an older one.
      fetchDocumentPages(doc.id, older || doc.current_version_id || doc.versions[0].id)
        .then((pages) => token === selectionToken.current && setDocPages(pages))
        .catch(() => token === selectionToken.current && setDocPages([]));
    } else {
      setDocPages([]);
    }

    // The checked points are read and kept fresh by the circular page itself (services/claimsStore.ts).
  };

  const feedQuery = (offset: number) => ({
    period: box && box !== "later" ? box : null,
    saved: box === "later" ? ("READ_LATER" as const) : null,
    department: dept !== "ALL" ? dept : null,
    regulator: reg !== "ALL" ? reg : null,
    topic: topic !== "ALL" && topic !== "FOR_YOU" ? topic : null,
    for_you: topic === "FOR_YOU" ? true : null,
    q: search.trim(),
    limit: PAGE_SIZE,
    offset,
  });

  const loadCounts = () => {
    fetchFeedCounts(reg)
      .then(setCounts)
      .catch(() => undefined);
  };

  const loadMore = async () => {
    const id = feedRequest.current;
    setLoadingMore(true);
    try {
      const page = await fetchFeed(feedQuery(documents.length));
      if (id !== feedRequest.current) return;
      seedDocuments(page.items);
      setDocuments((prev) => [...prev, ...page.items.filter((d) => !prev.some((p) => p.id === d.id))]);
      setTotal(page.total);
    } catch (err: any) {
      if (id === feedRequest.current) setLoadError(err.message || "Could not load more circulars.");
    } finally {
      if (id === feedRequest.current) setLoadingMore(false);
    }
  };

  const loadData = async () => {
    const id = ++feedRequest.current;
    try {
      setLoading(true);
      setLoadError(null);
      const [page, insts] = await Promise.all([fetchFeed(feedQuery(0)), institutions.length ? Promise.resolve(institutions) : fetchInstitutions()]);
      if (id !== feedRequest.current) return;
      const docs = page.items;
      setDocuments(docs);
      setTotal(page.total);
      seedDocuments(docs);
      setInstitutions(insts);
      // After switching regulator, an open document from another regulator gives way to the first of the new list.
      const wrongRegulator = !!selectedDoc && reg !== "ALL" && (selectedDoc.issuer_code || "BB") !== reg;
      const wide = typeof window !== "undefined" && window.innerWidth >= 1024;
      if (wrongRegulator && !wide) setSelectedDoc(null);
      // A filter or search that leaves the open circular out of the list opens the first match instead (owner, 19 Dec).
      const filterOn = !!(box || search || dept !== "ALL" || topic !== "ALL");
      const outOfList = filterOn && !!selectedDoc && !docs.some((d) => d.id === selectedDoc.id);
      if ((wrongRegulator || outOfList || (!selectedDoc && !deepLinkRequested.current)) && docs.length > 0 && wide) {
        handleSelectDoc(docs[0], null, true);
      }
    } catch (err: any) {
      if (id === feedRequest.current) setLoadError(err.message || "Failed to load circulars from the backend.");
    } finally {
      if (id === feedRequest.current) setLoading(false);
    }
  };

  // Pages waiting to be read from the page image fill in by themselves: while any page waits,
  // the page list is re-read every few seconds and the new text shows the moment it is stored.
  const waitingPages = docPages.some((p) => p.quality_status === "PENDING_VISION");
  useEffect(() => {
    if (!selectedDoc || !waitingPages) return;
    const versionId = viewVersion || selectedDoc.current_version_id || selectedDoc.versions?.[0]?.id;
    if (!versionId) return;
    const docId = selectedDoc.id;
    const timer = window.setInterval(() => {
      fetchDocumentPages(docId, versionId)
        .then((pages) => {
          if (selectedDocIdRef.current === docId) setDocPages(pages);
        })
        .catch(() => undefined);
    }, 4000);
    return () => window.clearInterval(timer);
  }, [selectedDoc, viewVersion, waitingPages]);

  // Re-reads one document after an admin action so its status badge is current.
  const refreshDocument = async (doc: DocumentItem) => {
    try {
      const fresh = await fetchDocument(doc.id);
      seedDocuments([fresh]);
      setDocuments((prev) => prev.map((d) => (d.id === fresh.id ? fresh : d)));
      await handleSelectDoc(fresh);
    } catch (err: any) {
      setLoadError(err.message || "Failed to refresh the document.");
    }
  };

  // Reload when a filter, the search or the signed-in user changes, so private circulars appear or disappear.
  useEffect(() => {
    const t = window.setTimeout(loadData, search ? 250 : 0);
    return () => window.clearTimeout(t);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [search, box, dept, topic, reg, currentUser?.id]);

  // The numbers on the boxes: on load, when the person changes, and whenever a saved list changes
  // (a bookmark tapped anywhere updates the Read later box at once). The Read later list itself is
  // re-read too while it is the one showing.
  useEffect(() => {
    loadCounts();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [currentUser?.id, lists.version, reg]);
  // The numbers stay live: re-read every 5 minutes while the page is open and visible.
  useEffect(() => {
    const t = window.setInterval(() => {
      if (document.visibilityState === "visible") loadCounts();
    }, 5 * 60 * 1000);
    return () => window.clearInterval(t);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);
  useEffect(() => {
    if (box === "later" && lists.version > 0) loadData();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [lists.version]);
  useEffect(() => {
    fetchTopicNames()
      .then((t) => setTopicNames(Object.fromEntries(t.map((c) => [c.code, c.label]))))
      .catch(() => undefined);
  }, []);

  // Opens "/dashboard?doc=<id>&page=<n>" (search results, links from other screens, a refresh): the circular, with its
  // source page showing. The same address then stays in the bar while the circular is open.
  useEffect(() => {
    if (!docParam) return;
    const wanted = parseInt(pageParam || "", 10);
    const hasPage = Number.isFinite(wanted) && wanted > 0;
    deepLinkRequested.current = true;
    if (selectedRef.current?.id === docParam) {
      const wantVersion = versionParam && versionParam !== selectedRef.current.current_version_id ? versionParam : null;
      if (wantVersion !== viewVersionRef.current) {
        handleSelectDoc(selectedRef.current, wantVersion);
        if (hasPage) {
          setPageNumber(wanted);
          setPagePanelOpen(true);
        }
        return;
      }
      if (hasPage && (pageNumberRef.current !== wanted || !panelOpenRef.current)) {
        setPageNumber(wanted);
        setPagePanelOpen(true);
      }
      return;
    }
    let alive = true;
    fetchDocument(docParam)
      .then((doc) => {
        if (!alive) return;
        seedDocuments([doc]);
        openedByLink.current = true;
        handleSelectDoc(doc, versionParam);
        if (hasPage) {
          setPageNumber(wanted);
          setPagePanelOpen(true);
        }
      })
      .catch((err: any) => alive && setLoadError(err.message || "Could not open that circular."));
    return () => {
      alive = false;
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [docParam, pageParam, versionParam]);

  // Keeps the address in step with what is open, without adding history entries (the back button still leaves the page).
  useEffect(() => {
    const p = new URLSearchParams();
    if (box) p.set("box", box);
    if (reg !== "ALL") p.set("reg", reg);
    if (dept !== "ALL") p.set("dept", dept);
    if (topic !== "ALL") p.set("topic", topic);
    if (search.trim()) p.set("q", search.trim());
    if (selectedDoc) {
      p.set("doc", selectedDoc.id);
      if (pagePanelOpen) p.set("page", String(pageNumber));
      if (viewVersion) p.set("version", viewVersion);
    } else if (docParam) {
      // A ?doc= link is still loading: keep it in the address until the circular is open.
      p.set("doc", docParam);
      if (pageParam) p.set("page", pageParam);
      if (versionParam) p.set("version", versionParam);
    }
    const qs = p.toString();
    if (window.location.search !== (qs ? `?${qs}` : "")) router.replace(qs ? `/dashboard?${qs}` : "/dashboard", { scroll: false });
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [selectedDoc?.id, pagePanelOpen, pageNumber, viewVersion, box, dept, topic, reg, search]);

  // Coming back to the dashboard (Back from History & links, a circular page, search): return to where the
  // reader was, once the list has loaded. Saved when leaving; used once.
  const restored = useRef(false);
  useEffect(() => {
    const save = () => {
      try {
        sessionStorage.setItem("dash-scroll", JSON.stringify({ y: window.scrollY, q: window.location.search }));
      } catch {
        /* private window */
      }
    };
    window.addEventListener("pagehide", save);
    return () => {
      save();
      window.removeEventListener("pagehide", save);
    };
  }, []);
  useEffect(() => {
    if (loading || restored.current) return;
    restored.current = true;
    try {
      const saved = JSON.parse(sessionStorage.getItem("dash-scroll") || "null");
      sessionStorage.removeItem("dash-scroll");
      if (saved && saved.y > 0 && saved.q === window.location.search) requestAnimationFrame(() => window.scrollTo(0, saved.y));
    } catch {
      /* ignore */
    }
  }, [loading]);

  // While the filtered list loads the page is briefly short and the browser pulls the view back up; once the results
  // are in, put the filter box back under the header (owner, 19 Dec).
  const filterScroll = useRef(false);
  useEffect(() => {
    if (loading || !filterScroll.current) return;
    filterScroll.current = false;
    const box = document.getElementById("filter-box");
    if (box && box.getBoundingClientRect().top > 150) box.scrollIntoView({ behavior: "smooth", block: "start" });
  }, [loading]);

  // Phone width: after a circular opens (from a list tap or a link), bring its detail into view.
  useEffect(() => {
    if (!selectedDoc || !wantScroll.current) return;
    const id = selectedDoc.id;
    const go = () => {
      const el = document.getElementById(`circular-${id}`) ?? document.getElementById("circular-standalone");
      // A link opened while the page is still loading jumps straight there: a smooth scroll is cut short then.
      if (el && window.innerWidth < 1024) el.scrollIntoView({ behavior: openedByLink.current ? "auto" : "smooth", block: "start" });
    };
    const t1 = window.setTimeout(go, 90);
    // Again once the row above has finished collapsing.
    const t2 = window.setTimeout(() => {
      go();
      // A link opened before the list arrived: keep the wish until the list (which sits above it) and the row exist.
      if (!loading && (document.getElementById(`circular-${id}`) || document.getElementById("circular-standalone"))) {
        wantScroll.current = false;
        openedByLink.current = false;
      }
    }, 420);
    return () => {
      window.clearTimeout(t1);
      window.clearTimeout(t2);
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [selectedDoc?.id, loading]);

  const handleAsk = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!qaQuery.trim() || !selectedDoc) return;
    const id = ++qaAskId.current;
    setQaLoading(true);
    setQaError(null);
    setQaResponse(null);
    setQaMatches(null);
    // Matching lines come from a local search and show at once; the written answer fills in after.
    fetchResearchMatches(qaQuery, selectedDoc.id)
      .then((m) => {
        if (id === qaAskId.current) setQaMatches(m);
      })
      .catch(() => undefined);
    try {
      const res = await queryResearchAssistant(qaQuery, selectedDoc.id);
      if (id === qaAskId.current) setQaResponse(res);
    } catch (err: any) {
      if (id === qaAskId.current) setQaError(err.message || "Failed to process question.");
    } finally {
      if (id === qaAskId.current) setQaLoading(false);
    }
  };

  // The server does the filtering; while a bookmark is being taken off, the row leaves the Read later list at once.
  const laterList = lists.lists.find((l) => l.kind === "READ_LATER");
  const filtered = box === "later" && laterList ? documents.filter((d) => laterList.document_ids.includes(d.id)) : documents;
  const boxCount = (b: Box) => (counts ? (b === "later" ? (laterList ? laterList.document_ids.length : counts.read_later) : counts[b]) : null);
  // Departments: all in one searchable list, each with its full name where known.
  const allDepts: Choice[] = counts?.departments ?? [];
  const regulators: Choice[] = counts?.regulators ?? [];
  const deptName = (code: string) => {
    const fromDb = institutions.flatMap((i) => i.departments).find((d) => d.code === code)?.name;
    return fromDb && fromDb !== code ? fromDb : DEPT_NAMES[code];
  };
  const topicOptions = (counts?.topics ?? []).slice().sort((a, b) => b.count - a.count);
  // With every regulator in view, the menus are grouped: Bangladesh Bank's departments and banking categories
  // first, then BSEC's, so the smaller regulator's are not lost at the bottom of one long list.
  const grouped = reg === "ALL" && (counts?.regulators?.length ?? 0) > 1;
  const deptRegulator = (code: string) => {
    const owner = institutions.find((i) => i.departments.some((d) => d.code === code))?.code;
    return owner === "BSEC" || owner === "NBR" ? owner : "Bangladesh Bank";
  };
  const byGroup = <T extends { group?: string }>(list: T[], first: string) =>
    grouped ? [...list.filter((o) => o.group === first), ...list.filter((o) => o.group !== first)] : list.map((o) => ({ ...o, group: undefined }));
  // The three largest categories as pills (plus the selected one if it is not among them); the rest under "More".
  const topTopics = topicOptions.slice(0, 3);
  const topicPills = topic !== "ALL" && !topTopics.some((t) => t.code === topic) ? [...topTopics, ...topicOptions.filter((t) => t.code === topic)] : topTopics;
  const anyFilter = !!(box || search || dept !== "ALL" || topic !== "ALL");

  // The circulars before and after the open one in the list, for the arrows and the J / K keys.
  const openIdx = selectedDoc ? filtered.findIndex((d) => d.id === selectedDoc.id) : -1;
  const stepTo = (d: DocumentItem | undefined) =>
    d ? { label: d.reference_number || titleWithoutRef(d.title, d.reference_number), open: () => handleSelectDoc(d) } : null;
  const prevDoc = openIdx > 0 ? stepTo(filtered[openIdx - 1]) : null;
  const nextDoc = openIdx >= 0 && openIdx < filtered.length - 1 ? stepTo(filtered[openIdx + 1]) : null;
  const stepRef = useRef<{ prev: typeof prevDoc; next: typeof nextDoc }>({ prev: null, next: null });
  stepRef.current = { prev: prevDoc, next: nextDoc };
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.altKey || e.ctrlKey || e.metaKey) return;
      const t = e.target as HTMLElement | null;
      if (t && (t.isContentEditable || ["INPUT", "TEXTAREA", "SELECT"].includes(t.tagName))) return;
      if (document.querySelector('[role="dialog"]')) return;
      if (e.key === "j") stepRef.current.next?.open();
      else if (e.key === "k") stepRef.current.prev?.open();
      else if (e.key === "p" && selectedRef.current) {
        // P: the source pages of the open circular.
        setPagePanelOpen((o) => !o);
      } else if (e.key === "s" && selectedRef.current) {
        // S: save the open circular to Read later (registration needed, as for the bookmark button).
        if (!userRef.current) openRegister("register");
        else void toggleKind("READ_LATER", selectedRef.current.id);
      }
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, []);

  // Phones: the source page opens as a sheet over the page, so the page behind it must not scroll.
  useEffect(() => {
    if (!pagePanelOpen || window.innerWidth >= 1280) return;
    const prev = document.body.style.overflow;
    document.body.style.overflow = "hidden";
    return () => {
      document.body.style.overflow = prev;
    };
  }, [pagePanelOpen]);

  // Wide screens: while the source page is open the list steps aside, so the page has room to be read.
  const [wide, setWide] = useState(false);
  useEffect(() => {
    const mq = window.matchMedia("(min-width: 1280px)");
    const on = () => setWide(mq.matches);
    on();
    mq.addEventListener("change", on);
    return () => mq.removeEventListener("change", on);
  }, []);
  const focusReading = wide && pagePanelOpen && !!selectedDoc;

  const renderDetail = (doc: DocumentItem, inRow = false) => (
    <>
      {detailError && (
        <Notice kind="error" className="mb-3">
          {detailError}
        </Notice>
      )}
      <CircularDetail
        doc={doc}
        viewingVersionId={viewVersion}
        pages={docPages}
        pageNumber={pageNumber}
        setPageNumber={setPageNumber}
        pagePanelOpen={pagePanelOpen}
        setPagePanelOpen={setPagePanelOpen}
        highlight={highlight}
        setHighlight={setHighlight}
        qaQuery={qaQuery}
        setQaQuery={setQaQuery}
        qaLoading={qaLoading}
        qaResponse={qaResponse}
        qaMatches={qaMatches}
        qaError={qaError}
        onAsk={handleAsk}
        currentUser={currentUser}
        onSignIn={() => setAccountOpen(true)}
        autoPicked={autoPickRef.current === doc.id}
        onRefresh={() => refreshDocument(doc)}
        inRow={inRow}
        prevDoc={prevDoc}
        nextDoc={nextDoc}
        onPageSaved={(saved) => {
          setDocPages((prev) => prev.map((p) => (p.id === saved.id ? { ...p, ...saved } : p)));
          pageCorrected(doc.id, undefined, saved);
        }}
      />
    </>
  );

  // What to call the documents in view: Bangladesh Bank issues circulars, BSEC directives and orders.
  const mixed = reg === "ALL" && regulators.length > 1;
  const noun = (n: number) =>
    reg === "BSEC" || reg === "NBR" ? (n === 1 ? `${reg} document` : `${reg} documents`) : mixed ? (n === 1 ? "document" : "documents") : n === 1 ? "circular" : "circulars";
  const askPlaceholder =
    reg === "BSEC"
      ? "Filter BSEC directives by number or words"
      : reg === "NBR"
        ? "Filter NBR SROs and orders by number or words"
        : mixed
        ? "Filter circulars by number or words"
        : "Filter Bangladesh Bank circulars by number or words";

  return (
    <div className="space-y-5">
      <AccountModal
        isOpen={accountOpen}
        onClose={() => setAccountOpen(false)}
        currentUser={currentUser}
        onUserChange={(u) => {
          setCurrentUser(u);
          if (selectedDoc) handleSelectDoc(selectedDoc);
        }}
      />

      {/* Page heading */}
      <div>
        <h1 className="text-[26px] font-semibold tracking-[-0.015em] text-ink">Dashboard</h1>
        <p className="mt-0.5 text-[14.5px] text-ink-3">
          {regulators.length > 1
            ? `Circulars, orders and directives from ${regulators.length < 2 ? regulators.map((r) => r.label).join("") : `${regulators.slice(0, -1).map((r) => r.label).join(", ")} and ${regulators[regulators.length - 1].label}`}, newest first. Tap a box to see only those.`
            : "Bangladesh Bank circulars, newest first. Tap a box to see only those."}
        </p>
      </div>

      {/* Regulator switch: "All" is the default; picking one changes the boxes, categories and department menu. */}
      {regulators.length > 1 && (
        <div role="group" aria-label="Regulator" className="-mb-1 flex gap-1.5 overflow-x-auto pb-1 [scrollbar-width:none] [&::-webkit-scrollbar]:hidden">
          {[{ code: "ALL", label: "All regulators", count: regulators.reduce((n, r) => n + r.count, 0) }, ...regulators].map((r) => {
            const active = reg === r.code;
            return (
              <button
                key={`reg-${r.code}`}
                type="button"
                aria-pressed={active}
                onClick={() => {
                  setReg(r.code);
                  setDept("ALL");
                  setTopic("ALL");
                }}
                className={`flex shrink-0 items-baseline gap-1.5 whitespace-nowrap rounded-full border px-3.5 py-1.5 text-[13.5px] font-semibold transition-colors ${
                  active ? "border-accent bg-accent text-accent-ink" : "border-line bg-surface text-ink-2 hover:bg-sunken hover:text-ink"
                }`}
              >
                {r.code === "ALL" ? (
                  <>
                    <span className="sm:hidden">All</span>
                    <span className="hidden sm:inline">All regulators</span>
                  </>
                ) : (
                  r.label
                )}
                <span className={`text-[12px] tabular-nums ${active ? "opacity-80" : "text-ink-3"}`}>{r.count.toLocaleString("en-US")}</span>
              </button>
            );
          })}
        </div>
      )}

      {/* Today / This week / This month / Read later */}
      <DashboardCards
        total={counts ? counts.library ?? null : null}
        allLabel={reg === "BSEC" || reg === "NBR" ? `All ${reg}` : mixed ? "All documents" : "All circulars"}
        allActive={!box && !search && dept === "ALL" && topic === "ALL"}
        onAll={() => {
          setBox(null);
          setReg("ALL");
          setDept("ALL");
          setTopic("ALL");
        }}
        count={boxCount}
        active={box}
        signedIn={!!currentUser}
        onPick={(id) => {
          if (id === "later" && !currentUser) return setAccountOpen(true);
          const on = box === id;
          setBox(on ? null : id);
          // Show the result: the list starts below the question box and the filters.
          if (!on) {
            requestAnimationFrame(() =>
              document.getElementById("circular-list-heading")?.scrollIntoView({ behavior: "smooth", block: "start" }),
            );
          }
        }}
      />

      {currentUser && <AssignedPanel userId={currentUser.id} />}

      {/* Set up your institution (its first step is the institution type, which was a card of its own here) + Invite your
          team (components/growth). */}
      {currentUser && <TeamSetup />}

      {/* A slim box that filters this list, with the filters centred under it. Questions moved to the Amar Circular AI
          tab and the full search to Find a circular (owner, 17 Dec 2026). */}
      <section
        id="filter-box"
        className="pt-5 sm:pt-7"
        style={{ scrollMarginTop: "calc(78px + var(--ticker-h, 0px) + 8px)" }}
        aria-label="Filter the list"
      >
        <div className="mx-auto flex max-w-[760px] items-center gap-2">
          <div className="relative flex-1">
            <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-ink-3" aria-hidden />
            <label htmlFor={SEARCH_INPUT_ID} className="sr-only">
              Filter the circulars
            </label>
            <input
              id={SEARCH_INPUT_ID}
              value={search}
              onChange={(e) => {
                const next = e.target.value;
                // Typing filters the list below: bring the box up under the header so the results show (owner, 19 Dec).
                const box = document.getElementById("filter-box");
                if (next && box && box.getBoundingClientRect().top > 150) {
                  box.scrollIntoView({ behavior: "smooth", block: "start" });
                  filterScroll.current = true;
                }
                setSearch(next);
              }}
              onKeyDown={(e) => {
                if (e.key === "Enter") {
                  e.preventDefault();
                  document.getElementById("circular-list-heading")?.scrollIntoView({ behavior: "smooth", block: "start" });
                }
              }}
              enterKeyHint="search"
              placeholder={askPlaceholder}
              lang={/[\u0980-\u09FF]/.test(search) ? "bn" : undefined}
              className="field h-11 rounded-full pl-10 pr-10"
              autoComplete="off"
            />
            {search && (
              <button type="button" onClick={() => setSearch("")} aria-label="Clear" className="absolute right-2 top-1/2 grid h-8 w-8 -translate-y-1/2 place-items-center rounded-full text-ink-3 hover:bg-sunken">
                <X className="h-4 w-4" />
              </button>
            )}
          </div>
        </div>
        <RegulatorOffer signedIn={!!currentUser} />
        <div aria-label="Filter by category and department" className="mx-auto mt-4 flex max-w-[760px] flex-wrap items-center justify-center gap-1.5">
          {[...(currentUser ? [{ code: "FOR_YOU", label: "For you", count: -1 }] : []), { code: "ALL", label: "All", count: -1 }, ...topicPills].map((t) => {
            const active = topic === t.code;
            return (
              <button
                key={`topic-${t.code}`}
                type="button"
                aria-pressed={active}
                onClick={() => setTopic(t.code)}
                className={`relative shrink-0 whitespace-nowrap rounded-full px-3.5 py-1.5 text-[13.5px] font-semibold transition-colors ${
                  active ? "text-accent-ink" : "text-ink-2 hover:bg-sunken hover:text-ink"
                }`}
              >
                {active && (
                  <motion.span layoutId="topic-pill" className="absolute inset-0 rounded-full bg-accent" transition={{ type: "spring", stiffness: 500, damping: 40 }} />
                )}
                <span className="relative">
                  {t.code === "ALL" ? "All" : t.code === "FOR_YOU" ? "For you" : shortTopic(topicNames[t.code] || t.label)}
                  {t.count > 0 && <span className={`ml-1.5 text-[12px] tabular-nums ${active ? "opacity-80" : "text-ink-3"}`}>{t.count}</span>}
                </span>
              </button>
            );
          })}
          {topicOptions.length > 3 && (
            <FilterMenu
              label="More categories"
              title="Categories"
              placeholder="Search categories"
              value={topic}
              onChange={setTopic}
              options={[{ code: "ALL", label: "All categories" }, ...byGroup(topicOptions.map((t) => ({ code: t.code, label: topicNames[t.code] || t.label, count: t.count, group: t.code.startsWith("CM_") ? "Capital market (BSEC)" : t.code.startsWith("TX_") ? "Tax (NBR)" : "Banking" })), "Banking")]}
            />
          )}
          {allDepts.length > 0 && <FilterMenu
            label={dept === "ALL" ? "Department" : dept}
            title="Departments"
            placeholder="Search departments"
            value={dept}
            active={dept !== "ALL"}
            onChange={setDept}
            options={[{ code: "ALL", label: "All departments" }, ...byGroup(allDepts.map((d) => ({ code: d.code, label: d.code, sub: deptName(d.code), count: d.count, group: deptRegulator(d.code) })), "Bangladesh Bank")]}
          />}
        </div>
      </section>

      <div id="circular-list-heading" className="-mt-2 flex scroll-mt-20 flex-wrap items-center gap-2 text-[13px] text-ink-3" aria-live="polite">
        {box && (
          <span className="inline-flex items-center gap-1.5 rounded-full bg-accent-soft py-1 pl-3 pr-1 text-[13.5px] font-semibold text-accent">
            {BOX_HINTS[box]}
            <button
              type="button"
              onClick={() => setBox(null)}
              aria-label="Show all circulars"
              className="grid h-5 w-5 place-items-center rounded-full hover:bg-accent/15"
            >
              <X className="h-3.5 w-3.5" strokeWidth={2.25} />
            </button>
          </span>
        )}
        <span>
          {loading
            ? "Loading..."
            : `Showing ${filtered.length.toLocaleString("en-US")} of ${total.toLocaleString("en-US")} ${noun(total)}${anyFilter ? "" : " in the library"}`}
        </span>
      </div>

      <div className={`grid grid-cols-1 gap-6 ${focusReading ? "" : "lg:grid-cols-[minmax(300px,360px)_minmax(0,1fr)]"}`}>
        {/* List */}
        <div className={`space-y-3 lg:sticky lg:top-[calc(94px+var(--ticker-h,0px))] lg:max-h-[calc(100dvh-110px-var(--ticker-h,0px))] lg:self-start lg:overflow-y-auto lg:pr-1 ${focusReading ? "lg:hidden" : ""}`}>
          {currentUser && !currentUser.is_superuser && <MyCircularUpload institutions={institutions} onUploaded={loadData} />}

          {/* Phone and tablet: a circular opened by a link that is not in the list below still shows here. */}
          {selectedDoc && !filtered.some((d) => d.id === selectedDoc.id) && (
            <div id="circular-standalone" className="scroll-mt-[72px] lg:hidden">
              {renderDetail(selectedDoc)}
            </div>
          )}

          {loading && documents.length === 0 ? (
            <div className="rounded-panel border border-line bg-surface" aria-busy="true" aria-label="Loading circulars">
              {Array.from({ length: 6 }).map((_, i) => (
                <div key={i} className="space-y-2 border-b border-line px-4 py-3.5 last:border-0">
                  <SkeletonLine className="h-3 w-40" />
                  <SkeletonLine className="h-3.5 w-full" />
                  <SkeletonLine className="h-3.5 w-3/4" />
                </div>
              ))}
            </div>
          ) : loadError ? (
            <Notice kind="error">
              <p className="font-semibold">Could not load circulars</p>
              <p className="mt-0.5 text-ink-2">{loadError}</p>
              <button type="button" onClick={loadData} className="btn-secondary mt-2 py-1">
                Try again
              </button>
            </Notice>
          ) : documents.length === 0 && !anyFilter ? (
            <EmptyState title="No circulars yet" icon={<FileSearch className="h-6 w-6" strokeWidth={1.5} />}>
              Circulars appear here once an administrator approves them from the review queue or uploads a PDF.
            </EmptyState>
          ) : filtered.length === 0 ? (
            <EmptyState title="Nothing matches" icon={<Search className="h-6 w-6" strokeWidth={1.5} />}>
              {box === "later" ? "Tap the bookmark on any circular to keep it here for later." : <>Try a circular number such as &ldquo;BRPD 12&rdquo;, a different word, or the All filter.</>}
            </EmptyState>
          ) : (
            <ul className="overflow-hidden rounded-panel border border-line bg-surface">
              {filtered.map((doc, i) => {
                const isSelected = selectedDoc?.id === doc.id;
                const pageCount = doc.versions?.[0]?.page_count ?? 0;
                return (
                  <motion.li
                    key={doc.id}
                    id={`circular-${doc.id}`}
                    initial={{ opacity: 0, y: 4 }}
                    animate={{ opacity: 1, y: 0 }}
                    transition={{ duration: 0.22, delay: Math.min(i, 10) * 0.025, ease: EASE_OUT }}
                    className="relative scroll-mt-[72px] border-b border-line last:border-0"
                  >
                    {/* Star and bookmark sit beside the row button (a button cannot hold other buttons). */}
                    <span className="absolute right-2.5 top-2 z-10">
                      <QuickSave documentId={doc.id} size="sm" onNeedSignIn={() => setAccountOpen(true)} />
                    </span>
                    <button
                      type="button"
                      onClick={() => {
                        if (isSelected && typeof window !== "undefined" && window.innerWidth < 1024) {
                          setSelectedDoc(null);
                          router.replace("/", { scroll: false });
                          return;
                        }
                        handleSelectDoc(doc);
                      }}
                      aria-current={isSelected ? "true" : undefined}
                      className="group relative block w-full px-4 py-3.5 text-left"
                    >
                      {isSelected && (
                        <motion.span
                          layoutId="selected-row"
                          className="absolute inset-0 bg-accent-soft"
                          transition={{ type: "spring", stiffness: 500, damping: 42 }}
                        />
                      )}
                      <span className="absolute inset-0 bg-sunken opacity-0 transition-opacity group-hover:opacity-60" aria-hidden />
                      <span className="relative block">
                        <span className="flex items-center justify-between gap-2">
                          <span className="flex min-w-0 items-center gap-2">
                            {regulators.length > 1 && <RegulatorTag code={doc.issuer_code} />}
                            <span className="refno truncate">{regulators.length > 1 ? rowLabel(doc) : docLabel(doc)}</span>
                            {doc.is_private && <PrivateTag />}
                          </span>
                          <span className="shrink-0 pr-[60px] text-[12.5px] text-ink-3 tabular-nums">{shortDate(doc.publication_date)}</span>
                        </span>
                        <span className="mt-1.5 line-clamp-3 block text-[14.5px] font-medium leading-snug text-ink">{titleWithoutRef(doc.title, doc.reference_number)}</span>
                        {doc.topics && doc.topics.length > 0 && (
                          <span className="mt-1.5 flex flex-wrap gap-1">
                            {doc.topics.filter((t) => t !== "OTHER").slice(0, 3).map((t) => (
                              <span key={t} className="rounded-full bg-sunken px-2 py-0.5 text-[11.5px] font-medium text-ink-2">
                                {shortTopic(topicNames[t] || t)}
                              </span>
                            ))}
                          </span>
                        )}
                        <span className="mt-2.5 flex items-center justify-between gap-2">
                          <span className="shrink-0 whitespace-nowrap text-[12.5px] text-ink-3 tabular-nums">{pageCount > 0 ? `${pageCount} ${pageCount === 1 ? "page" : "pages"}` : "No pages yet"}</span>
                          <span className="flex min-w-0 flex-wrap items-center justify-end gap-1">
                            {currentUser && <RowForYou documentId={doc.id} />}
                            <InForceBadge info={inForceOf(rel, doc)} size="sm" plain blip />
                            <StatusBadge status={doc.publication_status} size="sm" reader />
                          </span>
                        </span>
                      </span>
                    </button>

                    {/* Phone and tablet: the circular opens right under its row. */}
                    <AnimatePresence initial={false}>
                      {isSelected && (
                        <motion.div
                          initial={{ height: 0, opacity: 0 }}
                          animate={{ height: "auto", opacity: 1 }}
                          exit={{ height: 0, opacity: 0 }}
                          transition={{ duration: 0.28, ease: EASE_OUT }}
                          className="overflow-hidden bg-sunken/60 lg:hidden"
                        >
                          <div className="p-2 sm:p-3">{renderDetail(doc, true)}</div>
                        </motion.div>
                      )}
                    </AnimatePresence>
                  </motion.li>
                );
              })}
            </ul>
          )}
          {!loading && documents.length > 0 && documents.length < total && (
            <button type="button" onClick={loadMore} disabled={loadingMore} className="btn-secondary w-full">
              {loadingMore ? "Loading..." : `Load 30 more (${(total - documents.length).toLocaleString("en-US")} left)`}
            </button>
          )}
        </div>

        {/* Desktop reading pane */}
        <div className="hidden min-w-0 lg:block">
          <AnimatePresence mode="wait">
            {selectedDoc ? (
              <motion.div
                key={selectedDoc.id}
                initial={{ opacity: 0, y: 6 }}
                animate={{ opacity: 1, y: 0 }}
                exit={{ opacity: 0 }}
                transition={{ duration: 0.2, ease: EASE_OUT }}
              >
                {renderDetail(selectedDoc)}
              </motion.div>
            ) : (
              !loading &&
              !loadError &&
              documents.length > 0 && (
                <EmptyState title="Pick a circular" icon={<FileSearch className="h-6 w-6" strokeWidth={1.5} />}>
                  Choose one from the list to read its summary, requirements and source pages.
                </EmptyState>
              )
            )}
          </AnimatePresence>
        </div>
      </div>
    </div>
  );
}

export default function CircularsPage() {
  return (
    <Suspense fallback={null}>
      <CircularsPageInner />
    </Suspense>
  );
}
