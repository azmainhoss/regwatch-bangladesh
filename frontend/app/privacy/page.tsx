import type { Metadata } from "next";
import Link from "next/link";
import { SITE_URL } from "@/services/serverApi";

// The one address for privacy and deletion requests. Change it here only.
const CONTACT = "privacy@amarcircular.com";
const UPDATED = "14 December 2026";

const title = "Privacy policy | Amar Circular";
const description =
  "What Amar Circular collects (email, phone, name, company, reading activity), why, who helps us run the service, and how to have your data deleted.";

export const metadata: Metadata = {
  title,
  description,
  alternates: { canonical: `${SITE_URL}/privacy` },
  openGraph: { type: "website", url: `${SITE_URL}/privacy`, title, description, siteName: "Amar Circular" },
};

function H2({ id, children }: { id?: string; children: React.ReactNode }) {
  return (
    <h2 id={id} className="mt-10 scroll-mt-24 text-[21px] font-semibold text-ink">
      {children}
    </h2>
  );
}

function P({ children }: { children: React.ReactNode }) {
  return <p className="mt-3 text-[16px] leading-relaxed text-ink-2">{children}</p>;
}

function UL({ children }: { children: React.ReactNode }) {
  return <ul className="mt-3 list-disc space-y-2 pl-6 text-[16px] leading-relaxed text-ink-2">{children}</ul>;
}

export default function PrivacyPage() {
  const mail = (
    <a href={`mailto:${CONTACT}`} className="font-medium text-accent underline underline-offset-2">
      {CONTACT}
    </a>
  );
  return (
    <div className="mx-auto max-w-[820px] py-2 sm:py-6">
      <h1 className="font-serif text-[30px] font-medium leading-[1.15] text-ink sm:text-[40px]">Privacy policy</h1>
      <p className="mt-2 text-[14px] text-ink-3">Last updated {UPDATED}</p>
      <P>
        Amar Circular (amarcircular.com and the Amar Circular Android app) explains circulars, directives and orders from
        Bangladesh Bank, BSEC and NBR. This page says what we collect about you, why, who helps us run the service, and
        how to have your data deleted.
      </P>

      <H2>What we collect</H2>
      <P>
        <strong className="text-ink">Your account.</strong> Your email address and a password, which we store only in
        scrambled (hashed) form and can never read. If you choose to add them: your name, phone number, company or
        institution, designation, institution type, and which regulators you follow.
      </P>
      <P>
        <strong className="text-ink">Your reading activity.</strong> Which circulars you open, save to read later, mark as
        favourite, put in lists or assign to colleagues; your alert and email settings; and how many questions you ask
        each day.
      </P>
      <P>
        <strong className="text-ink">What you send us.</strong> Questions you type into Ask, documents you upload (these
        stay private to your account), and the email addresses of colleagues you invite to your team.
      </P>
      <P>
        <strong className="text-ink">How the site is used.</strong> Pages visited, clicks, device and browser type,
        approximate location worked out from your IP address, and recordings of how pages are used, with everything you
        type hidden. When you are signed in, this is linked to your account (email, name and phone). Your browser also
        keeps a small record of how many free circulars you have read and whether you are signed in.
      </P>

      <H2>Why we use it</H2>
      <UL>
        <li>To run your account and the features you use: reading, search, Ask, lists, alerts and team assignments.</li>
        <li>To send you alerts and the daily email about new circulars. Signing up includes these emails; every email has an unsubscribe link.</li>
        <li>To tell you about new features of Amar Circular, inside the site and by email.</li>
        <li>To see which pages and features help people, fix problems and keep the service secure.</li>
      </UL>
      <P>We do not sell your data, and we do not share it with regulators, employers or advertisers.</P>

      <H2>Who helps us run the service</H2>
      <P>These companies handle some of your data for us, only to provide their part of the service:</P>
      <UL>
        <li><strong className="text-ink">Brevo</strong> sends our emails (alerts, the daily email, password resets), so it receives your email address and name.</li>
        <li><strong className="text-ink">PostHog</strong> (servers in the United States) records how the site is used, as described above.</li>
        <li><strong className="text-ink">Google (Gemini)</strong> writes the answers to questions you ask and reads the pages of documents you upload.</li>
        <li><strong className="text-ink">Cloudflare</strong> carries traffic to the site and stores our encrypted backups.</li>
        <li><strong className="text-ink">Spaceship</strong> hosts our server, in Singapore.</li>
      </UL>

      <H2>How long we keep it</H2>
      <P>
        We keep your account and activity for as long as your account exists. Backup copies of our database are kept for
        up to 14 days on our server, plus encrypted copies off-site, so deleted data can stay in a backup for a short
        time before it is replaced.
      </P>

      <H2 id="delete">Deleting your data</H2>
      <P>
        To have your account and data deleted, email {mail} from the address you signed up with, with the subject
        &quot;Delete my account&quot;. We will delete your account, profile, reading activity, saved lists and uploaded
        documents, ask PostHog to delete what it holds about you, and reply to confirm within 30 days.
      </P>
      <P>
        To stop emails only, use the unsubscribe link at the bottom of any email from us. You can also email {mail} to ask
        for a copy of the data we hold about you, or to correct it.
      </P>

      <H2>Changes</H2>
      <P>
        If we change this policy, we will update this page and the date at the top. Questions about privacy: {mail}.
      </P>
      <p className="mt-10 text-[14px] text-ink-3">
        <Link href="/" className="underline underline-offset-2">Back to Amar Circular</Link>
      </p>
    </div>
  );
}
