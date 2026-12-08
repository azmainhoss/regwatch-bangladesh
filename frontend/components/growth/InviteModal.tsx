"use client";

import { useEffect, useId, useState } from "react";
import Link from "next/link";
import { Check, Copy, Loader2, Mail, MessageCircle } from "lucide-react";
import { Modal, ModalHeader, Notice } from "../ui";
import { getStoredUser } from "@/services/api";
import { track } from "@/services/analytics";
import { addMemberByEmail, createOrganization } from "@/services/workspaceApi";
import { MANAGER_ROLES, closeInvite, loadTeam, shareLink, shareText, useInviteOpen, useTeam } from "@/services/growth";

const ENTITY_TYPES: [string, string][] = [
  ["COMMERCIAL_BANK", "Commercial bank"],
  ["ISLAMIC_BANK", "Islamic bank"],
  ["NBFI", "Non-bank financial institution"],
  ["OTHER", "Other"],
];
const EMAIL_RE = /^[^\s@,;]+@[^\s@,;]+\.[^\s@,;]+$/;

function initials(name: string) {
  return name
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((w) => w[0]?.toUpperCase())
    .join("") || "?";
}

/** WhatsApp, email, LinkedIn and copy, each with its own tracked link. */
function ShareRow({ orgName, compact = false }: { orgName?: string | null; compact?: boolean }) {
  const [copied, setCopied] = useState(false);
  const go = (medium: string) => track("invite_shared", { medium });
  const btn = `grid place-items-center rounded-full border border-line bg-surface text-ink-2 transition-colors hover:border-line-strong hover:text-ink ${compact ? "h-10 w-10" : "h-12 w-12"}`;
  const copy = async () => {
    go("copy");
    try {
      await navigator.clipboard.writeText(shareLink("copy"));
      setCopied(true);
      setTimeout(() => setCopied(false), 1800);
    } catch {
      /* clipboard blocked: the link is visible to copy by hand */
    }
  };
  return (
    <div className="flex flex-wrap items-center justify-center gap-2.5">
      <a className={btn} aria-label="Share on WhatsApp" title="WhatsApp" target="_blank" rel="noopener noreferrer" onClick={() => go("whatsapp")} href={`https://wa.me/?text=${encodeURIComponent(shareText("whatsapp", orgName))}`}>
        <MessageCircle className="h-5 w-5" strokeWidth={1.75} />
      </a>
      <a className={btn} aria-label="Share by email" title="Email" onClick={() => go("email")} href={`mailto:?subject=${encodeURIComponent("Bangladesh Bank circulars, one place for our team")}&body=${encodeURIComponent(shareText("email", orgName))}`}>
        <Mail className="h-5 w-5" strokeWidth={1.75} />
      </a>
      <a className={btn} aria-label="Share on LinkedIn" title="LinkedIn" target="_blank" rel="noopener noreferrer" onClick={() => go("linkedin")} href={`https://www.linkedin.com/sharing/share-offsite/?url=${encodeURIComponent(shareLink("linkedin"))}`}>
        <span className="text-[16px] font-bold leading-none">in</span>
      </a>
      <button type="button" className={btn} aria-label="Copy link" title="Copy link" onClick={copy}>
        {copied ? <Check className="h-5 w-5 text-ok" strokeWidth={2} /> : <Copy className="h-5 w-5" strokeWidth={1.75} />}
      </button>
    </div>
  );
}

/**
 * "Invite your team": create the institution's workspace if there is none, add colleagues who already have an
 * account, and send everyone else the sign-up link by WhatsApp, email or LinkedIn. Opened from anywhere by openInvite().
 */
export default function InviteModal() {
  const { open } = useInviteOpen();
  const id = useId();
  const me = typeof window !== "undefined" ? getStoredUser() : null;
  const team = useTeam(!!me && open);
  const [email, setEmail] = useState("");
  const [busy, setBusy] = useState(false);
  const [msg, setMsg] = useState<{ kind: "success" | "error" | "info"; text: string } | null>(null);
  const [notJoined, setNotJoined] = useState<string | null>(null);
  const [orgName, setOrgName] = useState("");
  const [orgType, setOrgType] = useState("COMMERCIAL_BANK");

  useEffect(() => {
    if (open) {
      setMsg(null);
      setNotJoined(null);
      void loadTeam(true);
    }
  }, [open]);

  const org = team.org;
  const canAdd = !!org && MANAGER_ROLES.includes(org.role);
  const others = team.members.filter((m) => m.user.id !== me?.id);

  const create = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!orgName.trim() || busy) return;
    setBusy(true);
    setMsg(null);
    try {
      await createOrganization(orgName.trim(), orgType);
      track("workspace_created", { from: "invite" });
      await loadTeam(true);
      setMsg({ kind: "success", text: "Workspace ready. Now add your colleagues." });
    } catch (err: any) {
      setMsg({ kind: "error", text: err?.message || "Could not create the workspace." });
    } finally {
      setBusy(false);
    }
  };

  const add = async (e: React.FormEvent) => {
    e.preventDefault();
    const addr = email.trim().toLowerCase();
    if (!org || busy) return;
    if (!EMAIL_RE.test(addr)) return setMsg({ kind: "error", text: "Type one email address, like name@yourbank.com." });
    setBusy(true);
    setMsg(null);
    setNotJoined(null);
    try {
      const m = await addMemberByEmail(org.id, { email: addr, role: "ANALYST" });
      track("invite_member_added", {});
      setEmail("");
      await loadTeam(true);
      setMsg({ kind: "success", text: `${m.user.full_name || m.user.email} is in ${org.name} now.` });
    } catch (err: any) {
      if (err?.status === 404) {
        track("invite_not_registered", {});
        setNotJoined(addr);
      } else setMsg({ kind: "error", text: err?.message || "Could not add that person." });
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal open={open} onClose={closeInvite} labelledBy={id} width="max-w-[520px]">
      <ModalHeader id={id} title="Invite your team" subtitle="Amar Circular is free. Work on circulars together, as one institution." onClose={closeInvite} />
      <div className="space-y-5 px-5 pb-6 pt-2" data-testid="invite-modal">
        <ul className="grid gap-1.5 text-[13.5px] text-ink-2">
          {["Assign a circular to the colleague who owns it, with a due date", "One workspace with your departments and roles", "Everyone sees the same register and deadlines"].map((t) => (
            <li key={t} className="flex items-start gap-2">
              <Check className="mt-0.5 h-4 w-4 shrink-0 text-accent" strokeWidth={2.25} />
              {t}
            </li>
          ))}
        </ul>

        {team.status === "loading" && !org ? (
          <div className="flex items-center gap-2 text-[13.5px] text-ink-3">
            <Loader2 className="h-4 w-4 animate-spin" /> Loading your workspace...
          </div>
        ) : !org ? (
          <form onSubmit={create} className="rounded-panel border border-line bg-sunken/50 p-4" data-testid="invite-create-org">
            <p className="text-[14.5px] font-semibold text-ink">First, create your institution&apos;s workspace</p>
            <p className="mt-0.5 text-[13px] text-ink-3">You&apos;ll be its admin. Takes a few seconds.</p>
            <div className="mt-3 grid gap-2 sm:grid-cols-[1fr_auto]">
              <input className="field h-11 sm:h-10" placeholder="Institution name, e.g. Sonali Bank PLC" value={orgName} onChange={(e) => setOrgName(e.target.value)} aria-label="Institution name" />
              <select className="field h-11 py-1 sm:h-10" value={orgType} onChange={(e) => setOrgType(e.target.value)} aria-label="Institution type">
                {ENTITY_TYPES.map(([v, l]) => (
                  <option key={v} value={v}>
                    {l}
                  </option>
                ))}
              </select>
            </div>
            <button type="submit" className="btn-primary mt-3 min-h-[44px] w-full justify-center sm:min-h-0" disabled={!orgName.trim() || busy}>
              {busy ? <Loader2 className="h-4 w-4 animate-spin" /> : null}
              Create workspace
            </button>
          </form>
        ) : (
          <div className="rounded-panel border border-line bg-sunken/50 p-4" data-testid="invite-add">
            <div className="flex items-center gap-3">
              <div className="flex -space-x-2">
                {team.members.slice(0, 5).map((m) => (
                  <span key={m.id} title={m.user.full_name} className="grid h-8 w-8 place-items-center rounded-full border-2 border-surface bg-accent-soft text-[11.5px] font-bold text-accent">
                    {initials(m.user.full_name || m.user.email)}
                  </span>
                ))}
              </div>
              <p className="min-w-0 text-[13.5px] text-ink-2">
                <b className="text-ink">{org.name}</b>: {team.members.length} {team.members.length === 1 ? "person" : "people"}
                {others.length === 0 && ", just you so far"}
              </p>
            </div>
            {canAdd ? (
              <form onSubmit={add} className="mt-3 flex gap-2">
                <input className="field h-11 min-w-0 flex-1 sm:h-10" type="email" placeholder="colleague@yourbank.com" value={email} onChange={(e) => setEmail(e.target.value)} aria-label="Colleague's email" data-testid="invite-email" />
                <button type="submit" className="btn-primary min-h-[44px] shrink-0 sm:min-h-0" disabled={!email.trim() || busy}>
                  {busy ? <Loader2 className="h-4 w-4 animate-spin" /> : null}
                  Add
                </button>
              </form>
            ) : (
              <p className="mt-3 text-[13px] text-ink-3">Your workspace admin adds colleagues. Share the link below so they can sign up first.</p>
            )}
            {canAdd && (
              <Link href={`/workspace/${org.id}/settings`} onClick={closeInvite} className="mt-2 inline-block text-[12.5px] font-semibold text-accent hover:underline">
                Roles and departments
              </Link>
            )}
          </div>
        )}

        {msg && <Notice kind={msg.kind}>{msg.text}</Notice>}
        {notJoined && (
          <div className="rounded-panel border border-warn/30 bg-warn-soft p-4" data-testid="invite-not-joined">
            <p className="text-[14px] font-semibold text-ink">{notJoined} hasn&apos;t signed up yet</p>
            <p className="mt-0.5 text-[13px] text-ink-2">Send them the link. Once they register, add them here with the same email.</p>
            <div className="mt-3 flex flex-wrap gap-2">
              <a
                className="btn-primary h-9 px-3 text-[13px]"
                href={`mailto:${encodeURIComponent(notJoined)}?subject=${encodeURIComponent("Join our team on Amar Circular")}&body=${encodeURIComponent(shareText("email", org?.name))}`}
                onClick={() => track("invite_shared", { medium: "email_direct" })}
              >
                <Mail className="h-4 w-4" /> Email them the link
              </a>
              <a className="btn-secondary h-9 px-3 text-[13px]" target="_blank" rel="noopener noreferrer" href={`https://wa.me/?text=${encodeURIComponent(shareText("whatsapp", org?.name))}`} onClick={() => track("invite_shared", { medium: "whatsapp_direct" })}>
                <MessageCircle className="h-4 w-4" /> WhatsApp
              </a>
            </div>
          </div>
        )}

        <div className="rounded-[16px] border border-line bg-sunken/40 p-4">
          <p className="mb-2 text-center text-[13px] font-semibold text-ink-2">Or share the sign-up link</p>
          <div className="mb-3 truncate rounded-control border border-line bg-surface px-3 py-2 text-center font-mono text-[13px] text-ink-2">amarcircular.com</div>
          <ShareRow orgName={org?.name} />
        </div>
      </div>
    </Modal>
  );
}
