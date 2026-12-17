"use client";

import SourceTicker from "./SourceTicker";
import { useEffect, useState } from "react";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { motion } from "framer-motion";
import { Activity, Briefcase, LayoutDashboard, Search, Shield, Sparkles, UserRound } from "lucide-react";
import AccountModal from "./AccountModal";
import BellButton from "./alerts/BellButton";
import GrowthHost from "./growth/GrowthHost";
import { startAlertsSync } from "../services/alertsStore";
import { AUTH_CHANGED_EVENT, AuthUser, fetchCurrentUser, getStoredUser, openRegister } from "../services/api";
import { useFreeLeft } from "../services/freeViews";
import { FreeChip } from "./FreeMeter";

export const SEARCH_INPUT_ID = "circular-search";

/** The full logo (icon + "Amar Circular"), light and dark versions. */
function Lockup() {
  return (
    <>
      {/* eslint-disable-next-line @next/next/no-img-element */}
      <img src="/brand/lockup.svg" alt="" width={126} height={42} className="h-[42px] w-auto sm:h-[48px] dark:hidden" />
      {/* eslint-disable-next-line @next/next/no-img-element */}
      <img src="/brand/lockup-dark.svg" alt="" width={126} height={42} className="hidden h-[42px] w-auto sm:h-[48px] dark:block" />
    </>
  );
}

export default function AppHeader() {
  const pathname = usePathname();
  const router = useRouter();
  // The server cannot see the saved session, so the first render has no user on both sides (reading it during render made
  // React throw away the server HTML on every signed-in page load). `ready` turns true once the saved user is read; until
  // then the account corner stays empty, so a signed-in reader never sees "Sign in" flash.
  const [currentUser, setCurrentUser] = useState<AuthUser | null>(null);
  const [ready, setReady] = useState(false);
  const [accountOpen, setAccountOpen] = useState(false);

  useEffect(() => {
    // Show the cached session at once, then confirm it with the backend (GET /auth/me).
    setCurrentUser(getStoredUser());
    setReady(true);
    fetchCurrentUser()
      .then((u) => setCurrentUser(u))
      .catch(() => setCurrentUser(getStoredUser()));
    const onAuthChanged = () => setCurrentUser(getStoredUser());
    window.addEventListener(AUTH_CHANGED_EVENT, onAuthChanged);
    return () => window.removeEventListener(AUTH_CHANGED_EVENT, onAuthChanged);
  }, []);

  // Alerts: poll while someone is signed in, and load the first page and the settings in the background.
  const signedInId = currentUser?.id ?? null;
  useEffect(() => {
    if (!signedInId) return;
    return startAlertsSync();
  }, [signedInId]);

  const focusSearch = () => {
    const input = document.getElementById(SEARCH_INPUT_ID) as HTMLInputElement | null;
    if (pathname === "/dashboard" && input) {
      input.focus();
      input.scrollIntoView({ behavior: "smooth", block: "center" });
    } else {
      router.push("/dashboard");
    }
  };

  const nav = [
    // Tabs (owner, 17 Dec 2026): Dashboard, Find a circular, Amar Circular AI (beta). Phones use the short names.
    { href: "/dashboard", label: "Dashboard", short: "Dashboard", Icon: LayoutDashboard, show: true },
    { href: "/search", label: "Find a circular", short: "Find", Icon: Search, show: true },
    { href: "/ai", label: "Amar Circular AI", short: "AI", Icon: Sparkles, show: true, beta: true },
    { href: "/workspace", label: "Workspace", short: "Workspace", Icon: Briefcase, show: !!currentUser },
    { href: "/admin", label: "Admin", short: "Admin", Icon: Shield, show: !!currentUser?.is_superuser },
    { href: "/summary", label: "Status", short: "Status", Icon: Activity, show: !!currentUser?.is_superuser },
  ].filter((n) => n.show);

  // A reader who skipped the name step is shown by the start of their email.
  const freeLeftNow = useFreeLeft(!!currentUser);
  const shownName = currentUser ? currentUser.full_name?.trim() || currentUser.email.split("@")[0] : "";
  const initials = shownName
    .split(/\s+/)
    .filter(Boolean)
    .map((p) => p[0])
    .slice(0, 2)
    .join("")
    .toUpperCase();

  return (
    <>
      <header className="hx-glass sticky top-0 z-40 border-b backdrop-blur-md">
        {/* Phones: the full logo centred on its own row, then search and account on the row below. */}
        <div className="mx-auto flex max-w-[1480px] flex-wrap items-center gap-x-2 gap-y-1.5 px-4 pb-2 pt-1.5 relative sm:h-[78px] sm:flex-nowrap sm:gap-8 sm:px-6 sm:py-0 lg:px-8">
          <Link href="/" className="flex min-h-[44px] w-full shrink-0 items-center justify-center sm:w-auto sm:justify-start" aria-label="Amar Circular home">
            <Lockup />
          </Link>

          <nav className="hidden min-w-0 items-center gap-1 text-[16px] font-semibold sm:flex lg:pointer-events-none lg:absolute lg:inset-0 lg:justify-center lg:gap-4 [&>*]:lg:pointer-events-auto" aria-label="Main">
            {nav.map((item) => {
              const active = pathname.startsWith(item.href) || (item.href === "/dashboard" && pathname.startsWith("/circular"));
              return (
                <Link
                  key={item.href}
                  href={item.href}
                  aria-current={active ? "page" : undefined}
                  className={`relative flex min-h-[44px] items-center rounded-control px-2 transition-colors sm:min-h-0 sm:px-2.5 sm:py-1.5 ${active ? "text-ink" : "text-ink-3 hover:text-ink"}`}
                >
                  <span className="whitespace-nowrap xl:hidden">{item.short}</span>
                  <span className="hidden whitespace-nowrap xl:inline">{item.label}</span>
                  {item.beta && (
                    <span className="ml-1.5 hidden rounded-full bg-accent-soft px-1.5 py-px text-[11px] font-semibold text-accent xl:inline">Beta</span>
                  )}
                  {active && (
                    <motion.span
                      layoutId="nav-underline"
                      className="absolute inset-x-2 bottom-0 h-[2px] rounded-full bg-accent sm:inset-x-2.5 sm:-bottom-[22px]"
                      transition={{ type: "spring", stiffness: 500, damping: 40 }}
                    />
                  )}
                </Link>
              );
            })}
          </nav>

          {/* Phones: the free space in the bar is a search field that opens the Search screen. Signed-out
              visitors also have the free-reads pill, Sign in and Register on this row, which squeezed the field
              to "S…" (16 Dec 2026), so for them it is a search button instead. */}
          {pathname !== "/search" && ready && !currentUser && (
            <Link
              href="/search"
              aria-label="Search circulars"
              className="grid h-10 w-10 shrink-0 place-items-center rounded-control border border-line bg-surface text-ink-3 sm:hidden"
            >
              <Search className="h-[18px] w-[18px]" strokeWidth={1.75} />
            </Link>
          )}
          {pathname !== "/search" && !(ready && !currentUser) && (
            <Link
              href="/search"
              className="flex h-10 min-w-0 flex-1 items-center gap-2 rounded-control border border-line bg-surface px-3 text-[14px] text-ink-3 sm:hidden"
            >
              <Search className="h-4 w-4 shrink-0" strokeWidth={1.75} />
              <span className="truncate">Search circulars</span>
            </Link>
          )}

          <div className="ml-auto flex shrink-0 items-center gap-2">

            {currentUser && <BellButton />}
            {currentUser && !currentUser.is_superuser && <GrowthHost key={currentUser.id} />}

            {!ready ? (
              <span aria-hidden className="block h-11 w-11 sm:h-10 sm:w-[120px]" />
            ) : currentUser ? (
              <button
                type="button"
                onClick={() => setAccountOpen(true)}
                className="flex h-11 shrink-0 items-center gap-2 whitespace-nowrap rounded-control border border-line px-1.5 sm:h-10 text-[15px] font-semibold text-ink-2 transition-colors hover:border-line-strong hover:bg-sunken hover:text-ink sm:pr-3"
                title={`Signed in as ${currentUser.email}`}
              >
                <span className="grid h-6 w-6 place-items-center rounded-full bg-accent-soft text-2xs font-bold text-accent">
                  {initials || "U"}
                </span>
                <span className="hidden max-w-[160px] truncate sm:inline">{shownName}</span>
              </button>
            ) : (
              <>
                {freeLeftNow !== null && <FreeChip left={freeLeftNow} />}
                <button
                  type="button"
                  data-free-click
                  onClick={() => openRegister("signin")}
                  className="flex h-11 shrink-0 items-center gap-1.5 whitespace-nowrap rounded-control px-2.5 text-[15px] font-semibold text-ink-2 transition-colors hover:bg-sunken hover:text-ink sm:h-10"
                >
                  <UserRound className="hidden h-4 w-4 sm:block" strokeWidth={1.75} />
                  Sign in
                </button>
                <button
                  type="button"
                  data-free-click
                  onClick={() => openRegister("register")}
                  className="btn-primary h-11 shrink-0 whitespace-nowrap px-4 text-[15px] sm:h-10"
                >
                  Register
                </button>
              </>
            )}

          </div>
        </div>
        <SourceTicker />
      </header>

      {/* Phones: the main sections as a bar at the bottom, in thumb reach. */}
      <nav
        aria-label="Main"
        className="hx-glass hx-glass-bottom fixed inset-x-0 bottom-0 z-40 border-t pb-[max(6px,env(safe-area-inset-bottom))] backdrop-blur-md sm:hidden"
      >
        <div className="flex items-stretch justify-around">
          {nav.map(({ href, short, Icon }) => {
            const active = pathname.startsWith(href) || (href === "/dashboard" && pathname.startsWith("/circular"));
            return (
              <Link
                key={href}
                href={href}
                aria-current={active ? "page" : undefined}
                className={`flex min-h-[72px] flex-1 flex-col items-center justify-center gap-1 py-2.5 text-[12.5px] font-semibold transition-colors ${
                  active ? "text-accent" : "text-ink-3 active:text-ink"
                }`}
              >
                <Icon className="h-6 w-6" strokeWidth={active ? 2.2 : 1.75} aria-hidden />
                {short}
              </Link>
            );
          })}
        </div>
      </nav>

      <AccountModal
        isOpen={accountOpen}
        onClose={() => setAccountOpen(false)}
        currentUser={currentUser}
        onUserChange={setCurrentUser}
      />
    </>
  );
}
