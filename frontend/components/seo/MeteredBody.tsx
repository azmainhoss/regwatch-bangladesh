"use client";

import { useEffect, useState } from "react";
import { Lock } from "lucide-react";
import { AUTH_CHANGED_EVENT, getStoredUser, openRegister } from "@/services/api";
import { FREE_LIMIT, useCircularMeter } from "@/services/freeViews";

/**
 * The body of a public circular page. The server renders it in full for everyone, search engines included. In the
 * browser the visitor meter (services/freeViews.ts) runs on top: past the free circulars the body folds away under
 * the Register wall, and it opens again the moment the visitor signs in or registers.
 */
export default function MeteredBody({ docId, children }: { docId: string; children: React.ReactNode }) {
  const [signedIn, setSignedIn] = useState(false);
  useEffect(() => {
    const sync = () => setSignedIn(!!getStoredUser());
    sync();
    window.addEventListener(AUTH_CHANGED_EVENT, sync);
    window.addEventListener("storage", sync);
    return () => {
      window.removeEventListener(AUTH_CHANGED_EVENT, sync);
      window.removeEventListener("storage", sync);
    };
  }, []);
  const meter = useCircularMeter(docId, signedIn);
  const locked = !signedIn && !meter.ok;

  return (
    <>
      {meter.metered && meter.ok && (
        <div data-testid="free-bar" className="mt-6 flex flex-wrap items-center justify-between gap-3 rounded-panel bg-accent-soft px-4 py-2.5">
          <p className="text-[14px] text-ink-2">
            {meter.left > 0 ? `You can read ${meter.left} more circular${meter.left === 1 ? "" : "s"} free.` : "This was your last free circular."}{" "}
            Register free to read every circular.
          </p>
          <button type="button" onClick={() => openRegister("register")} className="btn-primary h-8 px-3 text-[13px]">
            Register
          </button>
        </div>
      )}
      <div className="metered-body relative">
        <div
          aria-hidden={locked || undefined}
          style={
            locked
              ? {
                  maxHeight: 220,
                  overflow: "hidden",
                  WebkitMaskImage: "linear-gradient(to bottom, black 30%, transparent)",
                  maskImage: "linear-gradient(to bottom, black 30%, transparent)",
                  pointerEvents: "none",
                }
              : undefined
          }
        >
          {children}
        </div>
        {locked && (
          <div className="mt-4 flex items-start gap-3 rounded-panel border border-line bg-surface px-4 py-4" data-testid="locked-body">
            <Lock className="mt-0.5 h-4 w-4 shrink-0 text-ink-3" strokeWidth={1.75} />
            <div>
              <p className="text-[15px] font-semibold text-ink">You have read your {FREE_LIMIT} free circulars</p>
              <p className="mt-1 max-w-prose text-[14px] text-ink-2">Register free to keep reading. It takes 20 seconds.</p>
              <button type="button" onClick={() => openRegister("register")} className="btn-primary mt-3">
                Register free
              </button>
            </div>
          </div>
        )}
      </div>
    </>
  );
}
