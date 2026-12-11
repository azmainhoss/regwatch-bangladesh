"use client";

import Link from "next/link";
import { openRegister } from "@/services/api";

/** Last home page section: everything is free, so it asks for a free account (or, signed in, points to the work). */
export default function ClosingCTA({ signedIn }: { signedIn: boolean }) {
  const primary = "inline-flex items-center rounded-control bg-accent px-6 py-3.5 text-[17px] font-semibold text-accent-ink hover:opacity-90";
  const secondary = "inline-flex items-center rounded-control border border-line bg-surface px-6 py-3.5 text-[17px] font-semibold text-ink hover:border-accent";
  return (
    <section className="hx-screen hx-reveal" aria-labelledby="hx-close-h">
      <div className="mx-auto flex max-w-[860px] flex-col items-center text-center">
        <div className="hx-eyebrow">Free for everyone</div>
        <h2 id="hx-close-h" className="hx-h2 mt-3">
          {signedIn ? "You’re all set." : "Never miss a circular again."}
        </h2>
        <p className="hx-lead mt-5">
          {signedIn
            ? "Every new circular lands on your dashboard and in your 7:30 pm email. Ask a question any time and get the page it came from."
            : "Register free to read every circular in full, ask questions with page references, and get one email at 7:30 pm with what came in that day. No card, no payment."}
        </p>
        <div className="mt-9 flex flex-wrap justify-center gap-3">
          {signedIn ? (
            <>
              <Link href="/dashboard" className={primary}>Open the dashboard</Link>
              <Link href="/search" className={secondary}>Search &amp; Ask</Link>
            </>
          ) : (
            <>
              <button type="button" onClick={() => openRegister("register")} className={primary}>Register free</button>
              <Link href="/dashboard" className={secondary}>Browse the library</Link>
            </>
          )}
        </div>
        <ul className="mt-10 flex flex-wrap justify-center gap-x-7 gap-y-2 text-[15px] text-ink-2">
          <li>✓ Bangladesh Bank, BSEC and NBR</li>
          <li>✓ Checked every hour</li>
          <li>✓ Every point shows its page</li>
        </ul>
      </div>
    </section>
  );
}
