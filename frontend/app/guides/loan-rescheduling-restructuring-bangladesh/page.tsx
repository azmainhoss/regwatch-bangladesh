import type { Metadata } from "next";
import Link from "next/link";
import { SITE_URL } from "@/services/serverApi";
import { Breadcrumbs } from "@/components/seo/CircularHub";

/**
 * Guide 1 (11 Dec 2026). Every rule here comes from the analysed text of the circulars it links to.
 * Target search: "reschedule circular of bangladesh bank". Update the date and the 2026 section when a new circular lands.
 */

const PATH = "/guides/loan-rescheduling-restructuring-bangladesh";
const title = "Loan rescheduling and restructuring rules in Bangladesh (2026) | Amar Circular";
const description =
  "Bangladesh Bank's loan rescheduling circular explained: BRPD Circular 16/2022 terms and down payments, restructuring, the 2025-2026 policy support and special exit.";
const UPDATED = "2026-12-11";

const C = {
  brpd16_2022: "/circular/brpd/16-2022-master-circular-on-loan-rescheduling-and-restructuring",
  brpdcl9_2022: "/circular/brpd/9-2022-master-circular-on-loan-rescheduling-transfer-of-interest",
  brpd15_2024: "/circular/brpd/15-2024-master-circular-loan-classification-and-provisioning",
  brpd13_2024: "/circular/brpd/13-2024-exit-policy-for-recovery-settlement-of-loans",
  brpd7_2025: "/circular/brpd/7-2025-policy-support-for-restructuring-the-business-and-financial",
  brpdcl26_2025: "/circular/brpd/26-2025-policy-support-for-restructuring-the-business-and-financial",
  brpdcl16_2026: "/circular/brpd/16-2026-policy-support-for-restructuring-the-business-and-financial",
  brpdcl23_2026: "/circular/brpd/23-2026-special-exit-policy-for-recovery-settlement-of-loans",
  brpdcl30_2026: "/circular/brpd/30-2026-policy-support-for-restructuring-the-business-and-financial",
  brpdcl39_2026: "/circular/brpd/39-2026-special-exit-policy-for-recovery-settlement-of-loans",
};

export const metadata: Metadata = {
  title,
  description,
  alternates: { canonical: `${SITE_URL}${PATH}` },
  openGraph: { type: "article", url: `${SITE_URL}${PATH}`, title, description, siteName: "Amar Circular", modifiedTime: UPDATED },
  twitter: { card: "summary", title, description },
};

function Cite({ href, children }: { href: string; children: React.ReactNode }) {
  return (
    <Link href={href} className="font-medium text-accent underline decoration-accent/30 underline-offset-2 hover:decoration-accent">
      {children}
    </Link>
  );
}

function H2({ id, children }: { id: string; children: React.ReactNode }) {
  return (
    <h2 id={id} className="mt-10 scroll-mt-24 font-serif text-[24px] font-medium leading-snug text-ink sm:text-[28px]">
      {children}
    </h2>
  );
}

const P = ({ children }: { children: React.ReactNode }) => <p className="mt-3 text-[16px] leading-[1.7] text-ink-2">{children}</p>;

const th = "border-b border-line px-3 py-2 text-left text-[13px] font-semibold text-ink";
const td = "border-b border-line px-3 py-2 text-[14px] text-ink-2 align-top";

export default function Guide() {
  const jsonLd = {
    "@context": "https://schema.org",
    "@type": "Article",
    headline: "Loan rescheduling and restructuring rules in Bangladesh",
    description,
    dateModified: UPDATED,
    datePublished: UPDATED,
    inLanguage: "en",
    mainEntityOfPage: `${SITE_URL}${PATH}`,
    publisher: { "@type": "Organization", name: "Amar Circular", url: SITE_URL },
  };
  return (
    <article className="mx-auto max-w-[760px] py-2 sm:py-6">
      <script type="application/ld+json" dangerouslySetInnerHTML={{ __html: JSON.stringify(jsonLd) }} />
      <Breadcrumbs trail={[{ name: "Home", href: "/" }, { name: "Guides", href: "/guides" }, { name: "Loan rescheduling" }]} />
      <h1 className="font-serif text-[30px] font-medium leading-[1.15] text-ink sm:text-[40px]">
        Loan rescheduling and restructuring rules in Bangladesh
      </h1>
      <p lang="bn" className="mt-1 font-bangla text-[17px] text-ink-2">
        ঋণ পুনঃতফসিল ও পুনর্গঠন নীতিমালা
      </p>
      <p className="mt-2 text-[13px] text-ink-3">Updated 11 December 2026</p>

      <P>
        When a borrower cannot repay a bank loan on the agreed schedule, Bangladesh Bank allows the bank to change the
        schedule in two ways. Rescheduling gives a classified (defaulted) loan a new repayment schedule after the borrower
        pays a cash down payment. Restructuring gives a regular loan, one that is not yet classified, a longer term.
      </P>
      <P>
        The main rule book is <Cite href={C.brpd16_2022}>BRPD Circular No. 16/2022</Cite>, the master circular on loan
        rescheduling and restructuring, dated 18 July 2022. It replaced the older BRPD Circular No. 15 of 2012 and BRPD
        Circular No. 06 of 2013. Since 2025, Bangladesh Bank has also run a time-bound policy support scheme with longer
        terms, and a special exit for bad loans.
      </P>
      <P>
        Banks classify loans by how overdue they are. Unclassified loans are standard (STD) or special
        mention (SMA). Classified loans are sub-standard (SS), doubtful (DF) and bad/loss (B/L), the most overdue. The
        classification rules are in <Cite href={C.brpd15_2024}>BRPD Circular No. 15/2024</Cite>.
      </P>

      <H2 id="rescheduling">Rescheduling under BRPD Circular 16/2022</H2>
      <P>
        Each bank must have its own rescheduling and restructuring policy, approved by its Board. That policy can be
        stricter than the circular but never softer. Before rescheduling, the bank has to check why the loan became
        classified and whether the borrower can pay, including what the borrower owes other banks. The credit committee
        then certifies in writing why the rescheduling is justified.
      </P>
      <P>
        A classified loan can be rescheduled at most 3 times. A 4th rescheduling is allowed by special consideration to
        recover a defaulted loan. The Board or Executive Committee approves the 1st and 2nd rescheduling. The 3rd and 4th
        need the Board itself. Borrowers who diverted the loan money or who default habitually do not get rescheduling: the
        bank must take legal action instead. Loans created through fraud get none of the circular&apos;s facilities.
      </P>

      <h3 className="mt-6 text-[17px] font-semibold text-ink">Longest term allowed, grace period included (1st and 2nd rescheduling)</h3>
      <div className="mt-3 overflow-x-auto">
        <table className="w-full border-collapse">
          <thead>
            <tr>
              <th className={th}>Loan type and size</th>
              <th className={th}>Maximum term</th>
            </tr>
          </thead>
          <tbody>
            <tr><td className={td}>Term loan below Tk 100 crore</td><td className={td}>6 years</td></tr>
            <tr><td className={td}>Term loan, Tk 100 crore to below Tk 500 crore</td><td className={td}>7 years</td></tr>
            <tr><td className={td}>Term loan, Tk 500 crore and above</td><td className={td}>8 years</td></tr>
            <tr><td className={td}>Continuous or demand loan below Tk 50 crore</td><td className={td}>5 years</td></tr>
            <tr><td className={td}>Continuous or demand loan, Tk 50 crore to below Tk 300 crore</td><td className={td}>6 years</td></tr>
            <tr><td className={td}>Continuous or demand loan, Tk 300 crore and above</td><td className={td}>7 years</td></tr>
          </tbody>
        </table>
      </div>
      <P>
        At the 3rd and 4th rescheduling the maximum term drops by at least 1 year each time. A loan rescheduled for 7 years
        at the 2nd round can get at most 6 years at the 3rd and 5 years at the 4th. Agricultural and micro loans get at most
        3 years at the 1st rescheduling.
      </P>

      <h3 className="mt-6 text-[17px] font-semibold text-ink">Minimum cash down payment (1st and 2nd rescheduling)</h3>
      <div className="mt-3 overflow-x-auto">
        <table className="w-full border-collapse">
          <thead>
            <tr>
              <th className={th}>Loan type and size</th>
              <th className={th}>Share of overdue instalments</th>
              <th className={th}>Share of total outstanding</th>
            </tr>
          </thead>
          <tbody>
            <tr><td className={td}>Term loan below Tk 100 crore</td><td className={td}>7%</td><td className={td}>4.5%</td></tr>
            <tr><td className={td}>Term loan, Tk 100 crore to below Tk 500 crore</td><td className={td}>6%</td><td className={td}>3.5%</td></tr>
            <tr><td className={td}>Term loan, Tk 500 crore and above</td><td className={td}>5%</td><td className={td}>2.5%</td></tr>
            <tr><td className={td}>Continuous or demand loan below Tk 50 crore</td><td className={td}>None set</td><td className={td}>4%</td></tr>
            <tr><td className={td}>Continuous or demand loan, Tk 50 crore to below Tk 300 crore</td><td className={td}>None set</td><td className={td}>3%, at least Tk 2 crore</td></tr>
            <tr><td className={td}>Continuous or demand loan, Tk 300 crore and above</td><td className={td}>None set</td><td className={td}>2.5%, at least Tk 1 crore</td></tr>
          </tbody>
        </table>
      </div>
      <P>
        For term loans the bank works out both amounts and collects at least the lower one. Each of the 3rd and 4th
        rescheduling needs 1 percentage point more than the previous rate (for example 3.5% at the 2nd, 4.5% at the 3rd and
        5.5% at the 4th). The circular bars one flat rate for all borrowers: the rate should follow each borrower&apos;s actual
        cash flow.
      </P>
      <P>
        Instalments the borrower paid before applying do not count as down payment. A lump sum paid within 90 days after the
        borrower gives the bank advance notice of rescheduling does count. Once the cash down payment is in, the bank has 3
        months to settle the application. If the down payment comes by cheque or pay order, the process starts only after it
        is encashed.
      </P>

      <H2 id="restructuring">Restructuring a regular loan</H2>
      <P>
        A regular (STD or SMA) term loan can be restructured by stretching its remaining term by up to 50%. This is allowed
        only once in the life of the loan, needs no down payment, and must be approved by the Board or the Executive
        Committee. It does not apply to term loans created by converting a continuous or demand loan, and a loan that has
        already been rescheduled cannot be restructured.
      </P>

      <H2 id="after">After rescheduling: new loans, income and reporting</H2>
      <P>
        A rescheduled borrower can get a new loan, or a higher limit, only after paying in cash at least 3% of the
        rescheduled balance (2% for exporters). With that paid and a no-objection from the rescheduling bank, the borrower
        may also borrow from another bank.
      </P>
      <P>
        Interest charged on a rescheduled loan cannot be taken to the bank&apos;s income until it is actually recovered.{" "}
        <Cite href={C.brpdcl9_2022}>BRPD Circular Letter No. 09/2022</Cite> repeated this after Bangladesh Bank found
        banks booking unrecovered interest as income.
      </P>
      <P>
        Rescheduled loans are reported to the Credit Information Bureau (CIB) as RS-1 to RS-4 for the 1st to 4th
        rescheduling, or RSIW-1 to RSIW-4 when interest was waived. Each quarter, banks send a statement of rescheduled and
        restructured loans to the Banking Regulation and Policy Department (BRPD) by the 10th of the following month.
      </P>

      <H2 id="policy-support">Policy support for affected borrowers (2025 and 2026)</H2>
      <P>
        <Cite href={C.brpd7_2025}>BRPD Circular No. 07/2025</Cite> (16 September 2025) started a time-bound scheme for viable
        borrowers hurt by causes outside their control, supply chain shocks or exchange rate losses. Loans created through
        fraud and wilful defaulters are excluded. Bangladesh Bank has changed and extended the scheme several times since:
      </P>
      <ul className="mt-3 list-disc space-y-2 pl-6 text-[16px] leading-[1.7] text-ink-2">
        <li>
          <Cite href={C.brpdcl26_2025}>BRPD Circular Letter No. 26/2025</Cite> (24 November 2025): loans classified SS, DF or
          B/L on 30 November 2025 can get special rescheduling for up to 10 years, with up to 2 years&apos; grace. Unclassified
          term loans can get special restructuring with up to 2 years more than BRPD Circular 16/2022 allows.
        </li>
        <li>
          <Cite href={C.brpdcl16_2026}>BRPD Circular Letter No. 16/2026</Cite> (7 May 2026): new applications accepted until
          30 June 2026, and banks must settle each one within 3 months.
        </li>
        <li>
          <Cite href={C.brpdcl30_2026}>BRPD Circular Letter No. 30/2026</Cite> (31 August 2026): new applications accepted
          until 30 September 2026, including from borrowers already supported. Loan accounts of Tk 1,000 crore or more can be
          restructured for up to 15 years with up to 2 years&apos; grace. Banks must take the down payment and settle all
          applications by 31 December 2026.
        </li>
      </ul>

      <H2 id="exit">Exit: settling a bad loan and leaving the bank</H2>
      <P>
        The exit policy lets a borrower settle a classified loan with a down payment and then instalments. The standing rules are in <Cite href={C.brpd13_2024}>BRPD Circular No. 13/2024</Cite>. Under the policy
        support scheme, special exit loans are shown as Exit (SMA), at least 20% of the loan must be recovered each year, and
        the borrower gets no new loans from that bank until the loan is fully repaid.
      </P>
      <P>
        <Cite href={C.brpdcl23_2026}>BRPD Circular Letter No. 23/2026</Cite> (29 June 2026) added a one-time special exit
        for loans classified bad/loss on 30 June 2026. The borrower repays everything in one lump sum, the Board must
        approve, and banks must give priority to short-term agricultural loans and cottage, micro and small loans. It
        stays in force until 31 December 2026. <Cite href={C.brpdcl39_2026}>BRPD Circular Letter No. 39/2026</Cite> (19
        November 2026) tells banks to follow those same terms, again with Board approval.
      </P>

      <div className="mt-12 rounded-xl border border-line bg-surface p-5 sm:p-6">
        <h2 className="text-[18px] font-semibold text-ink">Keep up with new circulars</h2>
        <p className="mt-2 text-[15px] leading-relaxed text-ink-2">
          Bangladesh Bank changes these rules often. Amar Circular reads every new circular and lists what banks must do and
          by when. All rescheduling, restructuring, write-off and exit circulars are on the{" "}
          <Cite href="/circulars/topic/default-loans">default loans page</Cite>.
        </p>
        <div className="mt-4 flex flex-wrap gap-3">
          <Link href="/circulars/topic/default-loans" className="btn-primary h-10 px-4 text-[14px]">
            See all default loan circulars
          </Link>
          <Link href="/circulars/brpd" className="btn-secondary h-10 px-4 text-[14px]">
            Latest BRPD circulars
          </Link>
        </div>
      </div>
    </article>
  );
}
