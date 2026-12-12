"use client";

import React, { useEffect, useRef, useState } from "react";
import Link from "next/link";
import { Eye, EyeOff } from "lucide-react";
import { OPEN_REGISTER_EVENT, quickRegister, updateMyProfile } from "../services/api";
import { fetchKinds, guessInstitution, saveInstitution, type InstitutionKind } from "../services/audienceApi";
import { InstitutionPicker } from "./ForYou";
import { ACCOUNT_FEATURES, FREE_LIMIT, useFreeLeft, useWallUp, type AccountFeature } from "../services/freeViews";
import { setPersonDetails, track } from "../services/analytics";
import { Modal, ModalHeader, Notice } from "./ui";
import AuthForm from "./AuthForm";

type Field = "full_name" | "email" | "phone_number" | "company" | "designation" | "password";

const FIELDS: { key: Field; label: string; type: string; autoComplete: string; placeholder: string }[] = [
  { key: "full_name", label: "Full name", type: "text", autoComplete: "name", placeholder: "Your name" },
  { key: "email", label: "Work email", type: "email", autoComplete: "email", placeholder: "you@bank.com" },
  { key: "phone_number", label: "Phone number", type: "tel", autoComplete: "tel", placeholder: "+880 1XXX-XXXXXX" },
  { key: "company", label: "Company", type: "text", autoComplete: "organization", placeholder: "Bank or company name" },
  { key: "designation", label: "Designation", type: "text", autoComplete: "organization-title", placeholder: "e.g. Compliance Officer" },
  { key: "password", label: "Password", type: "password", autoComplete: "new-password", placeholder: "At least 8 characters" },
];

const EMPTY: Record<Field, string> = { full_name: "", email: "", phone_number: "", company: "", designation: "", password: "" };

// ------------------------------------------------------------------------------------------ 3-step sign-up
// Step 1 makes the account (email + password), so a person who stops after it still has one. Steps 2 and 3 add
// name and phone, then company and designation (owner-approved 2026-11-25).

function StepBar({ step }: { step: 1 | 2 | 3 }) {
  return (
    <div className="mb-4">
      <p className="text-[12.5px] font-semibold text-ink-3">Step {step} of 3</p>
      <div className="mt-1.5 grid grid-cols-3 gap-1.5" aria-hidden>
        {[1, 2, 3].map((n) => (
          <span key={n} className={`h-1.5 rounded-full ${n <= step ? "bg-accent" : "bg-sunken"}`} />
        ))}
      </div>
    </div>
  );
}

function TextField({
  id,
  label,
  type = "text",
  autoComplete,
  placeholder,
  value,
  onChange,
  trailing,
}: {
  id: string;
  label: string;
  type?: string;
  autoComplete: string;
  placeholder: string;
  value: string;
  onChange: (v: string) => void;
  trailing?: React.ReactNode;
}) {
  return (
    <div>
      <label htmlFor={id} className="field-label">
        {label}
      </label>
      <div className="relative">
        <input
          id={id}
          type={type}
          autoComplete={autoComplete}
          placeholder={placeholder}
          value={value}
          onChange={(e) => onChange(e.target.value)}
          className={`field ${trailing ? "pr-10" : ""}`}
          required
        />
        {trailing}
      </div>
    </div>
  );
}

export function RegisterSteps({
  onDone,
  onSignIn,
  onStarted,
  onTyping,
  onCreated,
  startAt = 1,
}: {
  onDone: () => void;
  onSignIn: () => void;
  /** Called just before the account is made (step 1), so the dialog stays open for steps 2 and 3. */
  onStarted: () => void;
  /** Called once, when the person first types in step 1. */
  onTyping?: () => void;
  /** Called once the account exists. */
  onCreated?: () => void;
  /** 2 when a signed-in reader comes back to finish the details they skipped. */
  startAt?: 1 | 2;
}) {
  const [step, setStep] = useState<1 | 2 | 3>(startAt);
  const typed = useRef(false);
  const [v, setV] = useState({ email: "", password: "", full_name: "", phone_number: "", company: "", designation: "" });
  const [showPw, setShowPw] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const set = (k: keyof typeof v) => (val: string) => {
    if (!typed.current && (k === "email" || k === "password")) {
      typed.current = true;
      onTyping?.();
    }
    setV((s) => ({ ...s, [k]: val }));
  };
  // Step 3: asked only when the company name is not one we recognise (owner, 2026-11-28).
  const [kinds, setKinds] = useState<InstitutionKind[] | null>(null);
  const [kind, setKind] = useState<string | null>(null);
  const [hasAd, setHasAd] = useState<boolean | null>(null);
  const [listed, setListed] = useState<boolean | null>(null);

  const run = async (fn: () => Promise<void>) => {
    setError(null);
    setLoading(true);
    try {
      await fn();
    } catch (err: any) {
      const msg: string = err?.message || "";
      setError(/valid email/i.test(msg) ? "That email address does not look right." : msg || "Something went wrong. Please try again.");
    } finally {
      setLoading(false);
    }
  };

  const submit = (e: React.FormEvent) => {
    e.preventDefault();
    if (step === 1) {
      const email = v.email.trim();
      if (!email) return setError("Please enter your work email.");
      if (v.password.length < 8) return setError("Your password needs at least 8 characters.");
      return run(async () => {
        onStarted();
        await quickRegister({ email, password: v.password });
        onCreated?.();
        setStep(2);
      });
    }
    if (step === 2) {
      const name = v.full_name.trim();
      if (!name) return setError("Please enter your full name.");
      if (v.phone_number.replace(/\D/g, "").length < 6) return setError("Please enter a valid phone number.");
      return run(async () => {
        await updateMyProfile({ full_name: name, phone_number: v.phone_number.trim() });
        setStep(3);
      });
    }
    const company = v.company.trim();
    const designation = v.designation.trim();
    if (!company) return setError("Please enter your company.");
    if (!designation) return setError("Please enter your designation.");
    if (kinds && !kind) return setError("Please choose your institution type.");
    return run(async () => {
      if (!kinds) {
        const guess = await guessInstitution(company).catch(() => ({ institution_type: null, has_ad: null }));
        if (!guess.institution_type) {
          // Not recognised: show the institution type question before finishing.
          await updateMyProfile({ company, designation });
          setKinds(await fetchKinds());
          return;
        }
      }
      await updateMyProfile({ company, designation });
      if (kind) await saveInstitution(kind, hasAd, listed);
      setPersonDetails({ company, designation });
      track("signup_details_completed", { company, designation, institution_type: kind || "recognised" });
      onDone();
    });
  };

  return (
    <form onSubmit={submit} className="space-y-3" noValidate>
      <StepBar step={step} />
      {error && <Notice kind="error">{error}</Notice>}
      {step === 1 && (
        <>
          <TextField id="rs-email" label="Work email" type="email" autoComplete="email" placeholder="you@bank.com" value={v.email} onChange={set("email")} />
          <TextField
            id="rs-password"
            label="Password"
            type={showPw ? "text" : "password"}
            autoComplete="new-password"
            placeholder="At least 8 characters"
            value={v.password}
            onChange={set("password")}
            trailing={
              <button
                type="button"
                onClick={() => setShowPw((x) => !x)}
                aria-label={showPw ? "Hide password" : "Show password"}
                className="absolute right-2 top-1/2 grid h-7 w-7 -translate-y-1/2 place-items-center text-ink-3 hover:text-ink"
              >
                {showPw ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
              </button>
            }
          />
        </>
      )}
      {step === 2 && (
        <>
          <TextField id="rs-name" label="Full name" autoComplete="name" placeholder="Your name" value={v.full_name} onChange={set("full_name")} />
          <TextField id="rs-phone" label="Phone number" type="tel" autoComplete="tel" placeholder="+880 1XXX-XXXXXX" value={v.phone_number} onChange={set("phone_number")} />
        </>
      )}
      {step === 3 && (
        <>
          <TextField id="rs-company" label="Company" autoComplete="organization" placeholder="Bank or company name" value={v.company} onChange={set("company")} />
          <TextField
            id="rs-designation"
            label="Designation"
            autoComplete="organization-title"
            placeholder="e.g. Compliance Officer"
            value={v.designation}
            onChange={set("designation")}
          />
          {kinds && (
            <InstitutionPicker kinds={kinds} kind={kind} hasAd={hasAd} onChange={(k, a) => (setKind(k), setHasAd(a))} listed={listed} onListed={setListed} />
          )}
        </>
      )}
      <button type="submit" disabled={loading} className="btn-primary w-full justify-center">
        {loading ? "Saving..." : step === 1 ? "Create free account" : step === 2 ? "Continue" : "Finish"}
      </button>
      {step > 1 && (
        <button
          type="button"
          onClick={() => {
            track("signup_details_skipped", { step });
            onDone();
          }}
          className="w-full text-center text-[13.5px] font-semibold text-ink-3 hover:text-ink"
        >
          Skip for now
        </button>
      )}
      {step === 1 && (
        <p className="text-center text-[13.5px] text-ink-3">
          Already registered?{" "}
          <button type="button" onClick={onSignIn} className="font-semibold text-accent hover:underline">
            Sign in
          </button>
        </p>
      )}
    </form>
  );
}

type View = "register" | "signin" | "details";
type Source = "wall" | "feature" | "header";

/**
 * The one Register / Sign in dialog. It opens three ways:
 * - the wall: a visitor opens one circular more than FREE_LIMIT allows (services/freeViews.ts). It cannot be closed
 *   into reading; Sign in and the circular list stay reachable.
 * - a feature that needs an account (openRegister("register", feature)).
 * - the header buttons, and "Finish your details" in the account dialog (openRegister("details")).
 * Signing in or making the account (step 1) unlocks the page behind at once; steps 2 and 3 can be skipped.
 */
export default function RegisterGate({ signedIn }: { signedIn: boolean }) {
  const [open, setOpen] = useState(false);
  const [view, setView] = useState<View>("register");
  const [reason, setReason] = useState<AccountFeature | null>(null);
  const [source, setSource] = useState<Source>("header");
  const [inSteps, setInSteps] = useState(false);
  const wallUp = useWallUp();
  const wall = wallUp && !signedIn;
  const freeLeftNow = useFreeLeft(signedIn);
  const sourceRef = useRef<Source>("header");
  sourceRef.current = source;

  useEffect(() => {
    const show = (e: Event) => {
      const d = (e as CustomEvent).detail;
      const v: View = (typeof d === "string" ? d : d?.view) || "register";
      const r = typeof d === "object" && d?.reason && d.reason in ACCOUNT_FEATURES ? (d.reason as AccountFeature) : null;
      setView(v);
      setReason(r);
      setSource(r ? "feature" : "header");
      if (r) track("gate_shown", { gate: "feature", feature: r, path: window.location.pathname });
      setOpen(true);
    };
    window.addEventListener(OPEN_REGISTER_EVENT, show);
    return () => window.removeEventListener(OPEN_REGISTER_EVENT, show);
  }, []);

  useEffect(() => {
    if (!wall) return;
    setView((v) => (v === "signin" ? v : "register"));
    setReason(null);
    setSource("wall");
    setOpen(true);
    track("gate_shown", { gate: "wall", path: window.location.pathname });
  }, [wall]);

  useEffect(() => {
    // Signed in (or the account was just made): the page unlocks at once. Mid sign-up the dialog stays for steps 2 and 3.
    if (signedIn && !inSteps && view !== "details") setOpen(false);
  }, [signedIn, inSteps, view]);

  const done = () => {
    setInSteps(false);
    setOpen(false);
  };
  const close = wall ? undefined : () => setOpen(false);
  // Mid sign-up the account exists, so X and the backdrop both finish (skip the details); on the wall neither closes.
  const dismiss = inSteps ? done : close;
  const fromGate = source !== "header";
  const props = { source, ...(reason ? { feature: reason } : {}) };

  const ready = inSteps && signedIn;
  // Visitors see where they stand on the free circulars: a loud banner once the limit is reached, a quiet line before.
  const limitReached = !signedIn && !inSteps && (wall || freeLeftNow === 0);
  const freeStatus =
    view === "details" || inSteps || signedIn || freeLeftNow === null ? null : limitReached ? (
      <div role="alert" data-testid="limit-banner" className="mb-4 rounded-panel border-2 border-warn bg-warn-soft px-4 py-3">
        <p className="text-[16px] font-bold text-warn">Free limit reached</p>
        <p className="mt-0.5 text-[14px] leading-relaxed text-ink">
          You have read {FREE_LIMIT} of {FREE_LIMIT} free circulars on this device. Register free to keep reading every
          circular. No card, no payment.
        </p>
        <div className="mt-2 flex gap-1.5" aria-hidden>
          {Array.from({ length: FREE_LIMIT }, (_, i) => (
            <span key={i} className="h-2 w-8 rounded-full bg-warn" />
          ))}
        </div>
      </div>
    ) : (
      <p data-testid="free-left-line" className="mb-4 rounded-panel bg-accent-soft px-3 py-2 text-[14px] text-ink-2">
        Without an account you have <span className="font-semibold text-accent">{freeLeftNow} of {FREE_LIMIT}</span> free
        circulars left.
      </p>
    );
  const title = view === "details" ? "Finish your details" : ready ? "Your account is ready" : wall ? "Register free to keep reading" : "Register free";
  const subtitle =
    view === "details"
      ? "Your name, phone and company. It takes 20 seconds."
      : ready
        ? "The page behind is open now. Add a few details, or skip for now."
        : wall
        ? "One step: your email and a password. It takes 20 seconds."
        : reason
          ? `Register free to ${ACCOUNT_FEATURES[reason]}. It takes 20 seconds.`
          : "Every Bangladesh Bank circular, with summaries, search and alerts. It takes 20 seconds.";

  return (
    <Modal open={open || wall} onClose={dismiss ?? (() => undefined)} locked={!dismiss} labelledBy="register-title" width="max-w-md">
      {view === "signin" ? (
        <>
          <ModalHeader id="register-title" title="Sign in" subtitle="Use the email and password you registered with." onClose={close} />
          <div className="px-5 py-5">
            {limitReached && freeStatus}
            <AuthForm
              mode="signin"
              onModeChange={() => setView("register")}
              onDone={() => {
                if (fromGate) track("gate_signin_completed", props);
                done();
              }}
            />
          </div>
        </>
      ) : (
        <>
          <ModalHeader id="register-title" title={title} subtitle={subtitle} onClose={dismiss} />
          <div className="px-5 py-5">
            {freeStatus}
            <RegisterSteps
              key={view}
              startAt={view === "details" ? 2 : 1}
              onDone={done}
              onSignIn={() => setView("signin")}
              onStarted={() => setInSteps(true)}
              onTyping={() => track(fromGate ? "gate_signup_started" : "signup_started", props)}
              onCreated={() => {
                track("signed_up", props);
                if (fromGate) track("gate_signup_completed", props);
              }}
            />
            {wall && (
              <p className="mt-4 border-t border-line pt-3 text-center text-[13px] text-ink-3">
                Not now?{" "}
                <Link href="/circulars" onClick={() => setOpen(false)} className="font-semibold text-accent hover:underline">
                  Browse the circular list
                </Link>
              </p>
            )}
          </div>
        </>
      )}
    </Modal>
  );
}
