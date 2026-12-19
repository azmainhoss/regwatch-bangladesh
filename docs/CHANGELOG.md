# Amar Circular: what changed

A plain record of the changes, newest first, so anyone can see what the app went through and why. Technical detail
is in the commits (`git log`) and the linked documents.

---




## 19 December 2026: Android 1.2.2 answers Google Play's government-information rejection

- Google Play rejected the app under its Misleading Claims policy: "Broken or Inaccessible Source Link". Apps that
  show government information must name an official source a reviewer can open, and must say plainly they are not
  government apps.
- Cause: the listing named the sources only as bare domains, at the end. Also, bb.org.bd shows an image check
  (captcha) to browsers it does not know, including from abroad, so a reviewer sees a check page instead of the
  circulars. sec.gov.bd and nbr.gov.bd open normally from abroad (tested from the Singapore server).
- The store description now opens with the disclaimer and the three official source pages
  (`android/play-store/listing.md`).
- New in the app:
  - An "About and sources" screen (Profile).
  - A source card on every circular: the regulator, "Official source", "Original PDF" (Amar Circular's exact copy,
    which opens anywhere) and "Independent app, not a government app".
  - The disclaimer on the first-run screen, which now names all three regulators.
- The note for Google's reviewer, explaining the Bangladesh Bank image check, is in
  `android/play-store/review-note.md`. Upload `android/dist/AmarCircular-1.2.2.aab`.

## 19 December 2026: Dashboard filter shows its results

- Typing in the Dashboard's filter box filtered the list, but the box sits under the five tiles, so the results started
  below the screen and nothing seemed to happen. Now the first letter brings the box up under the header with the
  results right below it (again once the results load, since the list is briefly short while loading), and Enter goes
  to the list.
- When a filter or search leaves the open circular out of the list, the panel on the right opens the first match
  instead of keeping the old one.

## 18 December 2026: NBR Income Tax Return Audit Guideline 2026 analysed

- NBR's "আয়কর রিটার্ন অডিট নির্দেশিকা, ২০২৬" (17 Dec, 18 pages) is analysed and shows Ready: 107 duties for tax
  officials (selecting returns, running the audit, testing company accounts, settling cases), all 119 points passed.
- The page-image reading had cut pages 4 and 5 short (items 5(ঝ)–(ঢ) and sections 6.1–6.3 were missing), put the
  wrong year on the cover, and left typos and stray letters from other scripts on pages 2, 3, 7, 9, 12 and 14. Pages
  1, 3, 4, 5 and 12 now use the PDF's own text layer (with the split Bangla vowel signs joined), and the typos on the
  other pages were fixed against it. Old texts are kept in /tmp/p145-before.json, p12-before.json, p3-before.json and
  typos-before.json on the server.

## 17 December 2026: Amar Circular sent to Google Play review

- The Android app (1.2.1, version code 5) is on Google Play as a **closed test**, sent for Google's review on 17 Dec.
  Package `com.amarcircular.app`, developer account "Splendid Chartered Advisory", available in Bangladesh only,
  testers from the existing 16-person email list, feedback to privacy@amarcircular.com.
- Store listing, images, category (Business), content rating (Everyone), privacy policy, Data safety, Target audience
  (18 and over) and a reviewer account for Google were all filled in.
- Play signs the app with its own key ("Releases are signed by Google Play"), not the key used for the GitHub APK. Someone
  who installed the GitHub APK has to uninstall it before installing from Play.
- Next: once Google approves, at least 12 testers stay opted in for 14 days, then apply for production access.

## 17 December 2026: Android 1.2.1, the star is for Favourites only

- The phone app used a star for "For you" (circulars that apply to your institution type), while starring a circular
  means adding it to Favourites. "For you" now has its own blue person-with-a-tick icon (Home tile, list rows, and
  the "Only what applies to me" alert setting), and the star means only Favourites.
- A star button beside the bookmark at the top of each circular adds it to Favourites or takes it out (as on the
  website, owner 17 Dec).
- Google Play images redone: each screen sits in a phone frame on a dark green and yellow gradient, and the feature
  graphic uses the same gradient. The first Play upload is 1.2.1 (`android/dist/AmarCircular-1.2.1.aab`).

## 17 December 2026: Android app 1.2.0 has the website's features

The phone app ([GitHub release android-v1.2.0](https://github.com/azmainhoss/regwatch-bangladesh/releases/tag/android-v1.2.0))
now matches the website. Each feature was checked on a Samsung phone over USB, except the inside of a team workspace
(the test account has none yet) and actually sending an email or an assignment (the panels were checked, nothing
was sent).

- **Bangladesh Bank, BSEC and NBR side by side:** a regulator row on Home, and a regulator tag on every BSEC and NBR document, in the website's colours.
- **Search filters:** regulator or Bangladesh Bank department, date, type, status and sort order.
- **Email, Assign to team, Add to list and Add to register** in each circular's ⋮ menu, with your own lists and the Assigned list in the Lists tab.
- **Compare** two circulars word by word.
- **History & links:** what a circular amends or repeals, what changed or cited it, and the yearly series.
- **Newer / Older** buttons to step through the list a circular was opened from.
- **Team workspace:** registers, duties, tasks, evidence upload, sign-off, report, audit log and team.
- **Alerts inbox** behind the bell, and **Email settings**: daily summary, regulators followed, departments and keywords.
- **What's new**, **Invite colleagues** and **Guides** (loan rescheduling).
- **Amar Circular AI (Beta)**, as the tab is now called. It shows the matching page lines at once while the answer is being written.

Bugs found while testing on the phone:
- A crash when switching to one of your own lists.
- The institution name was squeezed out of the Home header pill (it now reads, for example, "Bank · 18 due").
- The Bangladesh Bank department filter showed NBR and BSEC codes.
- Email settings showed junk department codes such as "CANCELLATION OF BFIU".

Google Play: a signed App Bundle and the whole store listing are ready in `android/play-store/` (texts, icon, feature
graphic, six screenshots, Data safety and content rating answers). What is left is what needs the owner's Google
account and the $25 developer fee; `android/play-store/README.md` lists the clicks.

## 17 December 2026 (evening): AI tab name, Beta contrast, moving Ask circular glow

- The AI tab is called **Amar Circular AI** at every width, with its Beta tag (phones: on the icon in the bottom
  bar). Tablets had shown "AI" / "Ask AI". To make room there, the free-reads pill says "1 free left" and Sign in is
  its icon below laptop width.
- **Beta** text is dark blue #1E40AF on #DBEAFE (contrast 7.1:1; was about 3.6:1).
- **Ask circular**'s mint and lavender glow drifts slowly across the bar (7 s each way); it holds still for readers
  who ask for reduced motion.

## 17 December 2026 (later): design pass on the new tabs and buttons

Owner's review, approved from a preview before deploy:
- **Find a circular** is calmer: words, issued by, department and published show; type, status and sort sit under
  "More filters"; the table is Circular and Issued (the Department column repeated the circular number; Ready sits
  beside the number), with more space.
- **Regulator tags:** BB #9ED9DB (a lighter shade of the owner's #43ADB1, which no text read well on), NBR #DCD6F7,
  BSEC #BCE784, each with dark text of its own hue. NBR no longer looks like the amber "Replaced by" badge.
- **Beta** is a blue pill. **"Thinking…"** shimmers while Amar Circular AI or Ask circular writes an answer.
- **Ask circular** is a dark, glassy teal-black bar with a mint glow and a touch of lavender (`.btn-ask`), so it
  never reads as the green Register button. On phones it runs full width, with History & links / Assign to team and
  Source pages / Original as two even pairs under it. The ↗ to the original has a tooltip naming the site.
- **Phones:** the top bar is the logo with the account buttons in one row (the search icon went; Find and Ask AI are
  in the bottom bar, now Dashboard · Find · Ask AI). The dashboard keeps only its list filter box (the Ask AI button
  beside it went).
- Footer and home page links say Find a circular and Amar Circular AI instead of Search & Ask; a short chat no
  longer lets the footer ride up under it.

## 17 December 2026: new tabs (Find a circular, Amar Circular AI), circular page buttons, new fonts

Owner's requests, on desktop and phone:
- **Circular page buttons:** Ask circular, History & links and Assign to team on the left; Source pages and an ↗ icon
  that opens the original circular on the regulator's website on the right. Favourite, Read later, Add to list and
  Email are icons beside the title. The More button is gone; Compare and Add to register show in the row only when
  they apply. The large mind map opens from "Open large" on the mind map section (the Mind map button went).
- **Ask this circular** no longer sits at the bottom of the analysis; it opens under the buttons from Ask circular.
- **Amar Circular AI (beta)** is a tab (`/ai`): a heading and one big box to start, with example questions; after a
  question it reads as a conversation (question on the right, the answer, numbered sources that open the circular at
  that page, follow-up questions built from the circulars it cited, and the box fixed at the bottom with Answered /
  Writing the answer). Old `/search?tab=ask` links go there.
- **Find a circular** replaces Search (`/search`): filters on the left (words or number, issued by, department,
  published, type, status, sort, Reset search; folded behind "Filters" on phones and tablets), a results table on the
  right (Circular, Issued, Department, Status, View) with page numbers; phones get cards. With no words and no filters
  it lists the newest circulars. The server's search now lists matches for filters alone, newest first, without
  snippets (`documents/search.py`, test in `test_search_and_ask.py`).
- **Dashboard:** the big "Amar Circular Intelligence" box went; a slim box filters the list, beside an "Ask AI" link.
- **Tabs:** Dashboard · Find a circular · Amar Circular AI (Beta); phones and tablets show Dashboard · Find · AI.
- **Fonts:** Inter for text and headings (the serif headline face went), Hind Siliguri for Bangla, Geist Mono for codes
  (the `geist` package, as Next 14's Google font list has no Geist Mono).

## 16 December 2026: phone header, dashboard tag and list wording

- **Phone header:** signed-out visitors had the search field, the free-reads pill, Sign in and Register on one
  row, so the field shrank to "S…". For them it is now a search button (magnifier), and Sign in drops its small
  person icon on phones. Signed-in readers keep the full "Search circulars" field (`components/AppHeader.tsx`).
- **Dashboard:** the "✓ Selected" tag ran off the right edge of a half-width card on phones and pushed "All
  documents" onto two lines. Phones now show the tick alone ("Selected" stays for screen readers)
  (`components/DashboardCards.tsx`).
- **Wording:** "Bangladesh Bank and BSEC and NBR" now reads "Bangladesh Bank, BSEC and NBR" on the dashboard and
  /circulars, the /circulars intro names the three regulators the same way and says every new circular (not only
  Bangladesh Bank's) appears within the hour, and its Bangla line names NBR too.

## 16 December 2026: points stuck in "checking" released; NBR Customs Order No. 59/2026 analysed

- Six circulars had points stuck in "checking", hidden from readers for up to a month: FEPD-1 Circular No. 44,
  SDAD Circular Letter No. 26, DMD Circular Letter No. 13, BRPD-1 Circular Letter No. 41 (all 1 Dec), SDAD Circular
  Letter No. 18/2026 and STD Circular No. 02/2026. Their pages' second readings were already done (or no longer
  needed, after the pages were read again from the PDF text layer), but the job re-checks points only right after
  it reads a page itself, so these were never looked at again. Each run of the second-reading job now first
  re-checks points still waiting on a page that has nothing left to read (`claims/reading_jobs.py`
  `reroute_finished_waits`; test in `test_quote_reading.py`).
- NBR Customs Order No. 59/2026 (1 Dec, listed 6 Dec) analysed and loaded by hand: it cancels NBR Orders No. 51,
  54 and 58 of 2026, which had withdrawn bond facility for 10-30 count cotton yarn (HS 5205-5207) and required
  import against a bank guarantee. No duties of its own; three "cancels" links.

## 15 December 2026: IBRPD circulars no longer filed as BRPD; three new circulars analysed

- The live checker read "IBRPD" in Bangladesh Bank's listing as "BRPD" (the code list had no IBRPD and matched
  "BRPD" inside "IBRPD"). IBRPD Circular No. 02 (15 Dec) and IBRPD Circular Letter No. 02 (2 Dec) showed as BRPD
  circulars under /circular/brpd/. The parser now knows IBRPD and matches whole codes only
  (`sources/connector/bangladesh_bank.py` `BB_DEPARTMENTS`); tests in `test_automatic_collection.py`.
- The two circulars were corrected on the server (reference number and department), and the checker's five IBRPD
  records with them. Their old /circular/brpd/... addresses send readers to the new /circular/ibrpd/... pages
  (`library/public.py` `MOVED_PATHS`, checked before the number match so an old address never lands on a real BRPD
  circular with the same number).
- Analysed and loaded by hand (analysis runs are manual): IBRPD Circular No. 02 (uniform Shariah-compliant personal
  guarantee form; the attached blank form is not counted as duties), FEPD-2 Circular Letter No. 05 (goods and service
  payments kept apart, 9 duties) and FEPD-2 Circular No. 14 (centralized processing centres, guidelines enclosed and
  part of the circular, 48 duties). All claims matched the page text.

## 14 December 2026: SFD Circular Letter No. 03 is No. 02 reissued

- Bangladesh Bank put up SFD Circular Letter No. 03 (dated 13 Dec) on 14 Dec. Its text is word for word the same as
  SFD Circular Letter No. 02 (13 Dec); only the number at the top differs. Bangladesh Bank gives no reason, and the
  No. 02 PDF is still on bb.org.bd.
- So the library does not show two rules for one letter, a hand-added, confirmed link now says No. 03 replaces No. 02
  (`detection_method` MANUAL_ENTRY, empty quote because the letter itself says nothing about it). No. 02 shows
  "Replaced by SFD Circular Letter No. 03"; the feed and History & links agree.
- Analysing a circular again used to delete every link that starts from it, which would have removed this one.
  It now keeps hand-added (MANUAL_ENTRY) links (`analysis/service.py` `_replace_analysis_results`, test in
  `test_analysis_upload.py`).
- No. 03 had no summary. It got No. 02's approved answer (`manual-analysis-v1`), loaded through the same checks as
  an upload: all 37 sentence IDs line up (only the signature scribble reads differently), 44/44 claims matched No. 03's
  own text, and the hand-added link stayed in place.

## 14 December 2026: privacy policy page

- New public page `/privacy` (`frontend/app/privacy/page.tsx`), linked from the footer and in the sitemap. It says
  what the site collects (account details, reading activity, Ask questions, uploads, PostHog usage data linked to
  signed-in accounts), why, who processes it (Brevo, PostHog in the US, Google Gemini, Cloudflare, Spaceship), how
  long backups keep it (14 days on the server plus encrypted off-site copies), and how to have data deleted: email
  privacy@amarcircular.com with "Delete my account"; confirmation within 30 days. Deletion is by hand (there is no
  self-serve delete). Owner reviewed the text before it went live.
- Needed by Meta to switch the "Amar Circular" Facebook app to Live (privacy policy and data deletion URLs), so Page
  posts made through the Graph API are visible to the public.

## 14 December 2026: NBR's whole archive backfilled, like BSEC's

- Until now NBR documents dated before 1 Dec 2025 were never read in, so the library had only 149 NBR documents
  (all imported on 10 Dec) while Bangladesh Bank goes back to 2000 and BSEC is walking back to 2008. The owner asked
  for NBR to work the same way: old SROs are searched by number, and most SROs amend older ones, so History & links
  needs them.
- `NBR_OLDEST_DATE` is now 2000-01-01 (was 2025-12-01) and the daily walk reads up to 100 pages a list (was 25;
  NBR's customs SRO list alone has over 760 rows). Nothing else changed: the daily check finds the older rows, and
  each hourly check downloads a few waiting ones, newest first, through NBR's own one-request-at-a-time gate. About
  2,000 documents, so expect a few weeks.
- Old NBR documents are not announced: alerts and the daily email already skip other regulators' documents issued
  more than 7 days before they arrive. They come in with the machine's first reading only (Analysing), like the
  BSEC backlog, until Phase 1 analysis is run on them.

## 11 December 2026: home page review and a source ticker in the top bar

- **Newest circulars on the home page.** A section under the hero lists the 8 newest from Bangladesh Bank, BSEC and
  NBR, each linking to its page, with a Ready badge when analysed. It is read on the server
  (`/public/lists/latest/all`), so search engines see the links; `app/page.tsx` is now a server component around
  `components/home/HomeClient.tsx`.
- **No more "Today 0".** On a day with nothing new, the Today card shows "Latest", the newest circular's date and
  who issued it, and opens that circular.
- **A real ending.** After the feature sections comes a "Free for everyone" close: Register free (or, signed in, the
  dashboard and Search & Ask). The footer's Plans link went: plans are gone and it only led back to the home page.
- **Copy for all three regulators.** "What banks must do" is now "What you must do"; How it works says Bangladesh
  Bank, BSEC and NBR are checked every hour; the hero shows the three regulators as equal links with their counts.
- **Source ticker (owner, 11 Dec).** A slow strip under the top bar on every page except admin: the 5 newest of
  each regulator, taken in turn, each with its logo (`public/logos/bb.png`, `bsec.png`, `nbr.png`, the NBR one cut to
  its seal). Pointing at it or pressing it slows it to 40% so a title can be read; a click opens that circular. It
  sets `--ticker-h` (34px) on the page, and the sticky panels on the dashboard, compare and circular pages sit below
  it. With reduced motion turned on, it does not move.

## 11 December 2026: two NBR income-tax instructions of 10 December analysed

- Both showed "Analysing" only because Phase 1 (the first reading) is still done by hand; nothing was broken.
- 3f79339b (No. 284, 10 Dec 2026): government cash subsidy or incentive received through the taxpayer's business is
  business income; otherwise income from other sources (Income Tax Act 2023 s.66(b), s.342). 7 points.
- 5a4a5f42 (No. 186): no withholding tax when export-oriented industries pay laboratories in DTAA countries for
  sample testing and certification. 6 points. Our text layer read the date as 10 December 2023 / 1430, but the second
  reading shows 10 December 2026 / 1433, so the listed date is right. The exemption point was dropped (the check
  needs an exception word in the quote; the same fact is in the key change).
- After the second reading, points citing the letterhead (reference number read three ways) and the "laboratories"
  lines were unclear; they now cite clean lines and the reference numbers are left blank. Both Ready, all points pass.

## 11 December 2026: second reading unstuck (crop-miss bug, Flash-Lite fallback, waiting log)

- Bug: when a line's crop held other lines (CROP_MISS) the job reads the whole page instead; if that page call was
  cut short (busy, out of quota) no later run took the check again. 46 checks on 14 pages had waited since
  24 November, and because the job takes the newest pages first they held the head of the queue, so most runs did
  nothing and logged nothing. `check_page` now picks such misses up (3366234). After the deploy the stuck count fell
  to 17 within two runs and 54 sentences were checked.
- The second reading's first call uses gemini-3.5-flash; when that model is out of today's free quota or stays busy,
  the same call now goes once to `QUOTE_FALLBACK_MODEL` (gemini-3.5-flash-lite), and the reading records which model
  answered. A waiting job (quota, busy, no key) logs "Second reading waiting: ..." at most every 30 minutes
  (`QUOTE_WAIT_LOG_SECONDS`) (c34d0e4).
- Gemini was not out of quota: a test request to both models answered 200 on 10 Dec evening. Page images got many
  503 (busy) replies from Google that evening.
- STD Circular No. 04: the address line's crop missed, so its 18 points were hidden; the points no longer cite that
  line (no institution type named except Islamic banks and OBUs) and all 35 pass; Ready. The PDF letterhead says
  10 December 2023 / 25 Agrahayan 1430, but the file name (dec102026sd04) and "January 2027" (confirmed by the
  second reading) show it is the 2026 circular with an old template.

## 10 December 2026: NBR instructions and clarifications from the Latest Updates feed

- NBR posted an income tax instruction on cash subsidies and incentives (section 66(b), 10 Dec 2026) and was not
  picked up: NBR puts instructions, clarifications and circulars only in its "Latest Updates" feed, never in the SRO
  or General Order lists the checker read. The checker now reads that feed too: the newest rows on the home page at
  every check, the whole feed (about 10 MB, one page) at the daily check.
- The feed mixes everything NBR uploads (transfers, leave, tenders, meetings). Only rows that are a rule kind
  (instruction, guideline, clarification, circular, advance ruling, deadline extension) about income tax, VAT or
  customs, and not about staff or office matters, are read in (`is_tax_rule`). Types: INSTRUCTION, CLARIFICATION,
  CIRCULAR, GUIDELINE, ADVANCE_RULING, NOTICE; the department comes from the subject. Same oldest date (1 Dec 2025).
- NBR writes some Bangla letters (য়) as one character and some as two; subjects and keywords are compared after
  Unicode normalisation, which is why the first try missed this very instruction.

## 10 December 2026: NBR Customs SROs and General Orders added

- The NBR checker read only the income tax and VAT lists, so Customs SROs and General Orders (newest: a Customs
  General Order of 6 Dec 2026) never appeared. `NBR_LISTS` now defaults to income-tax,vat,customs; the same
  oldest date (1 Dec 2025) applies, so only customs documents from then on are imported. As for every other
  regulator, only documents issued in the last 7 days send a new-circular alert.

## 10 December 2026: STD Circular No. 04 analysed

- New Bangladesh Bank master circular (Statistics Department, 10 December 2026) for all scheduled banks on the SBS-1,
  SBS-2, SBS-3 and other money and banking returns under the Sixth Edition of the SBS guidelines: SBS-1, treasury
  bills and bonds and NFCD interest returns monthly by the 10th; SBS-2/SBS-3 quarterly within 11 working days;
  rate-of-interest returns within 7 and sub-branch data within 5 working days; KYC and eKYC to carry the SBS-2/SBS-3
  fields, with all old accounts updated within 6 months; applies from the January 2027 data. 18 duties.
- First upload held 4 points: a summary date ("January 2027" read as 20 January 2027 by the date check), an
  upload duty typed as reporting, and the link to Statistics Department Circular 06/2014 named in English (now in
  Bangla, as printed). Reworded or dropped; none held.
- The page letterhead reads "১০ ডিসেম্বর ২০২৩"; the date used is Bangladesh Bank's listing date, 10 December 2026.

## 10 December 2026: server disk filled up with database safety copies

- The server disk reached 100% (24 GB): 16 full database copies of about 780 MB each in `data/`, made before
  uploads, re-checks, requeues and deploys. A copy failed part-way; nothing else was changed and the live
  database passed `pragma quick_check`. The broken copy and the 6 copies from 6-8 December were deleted (owner
  approved), leaving 5.0 GB free. Keep at most the latest one or two `regwatch.before-*.db` copies and delete
  older ones once a change is checked; nightly off-server backups go to R2.
- A second misread-scan check in `extraction/quality.py` (1a75b58) was withdrawn (8d56af1): `page_router.
  looks_like_scrambled_text` (cdf1f5e) already covers it. The live server keeps it until the next deploy.

## 10 December 2026: the 6 unreadable NBR documents read from their images and analysed

- The 6 NBR documents left out earlier (SRO-141, VAT general orders 11 and 12/Mushak/2026, income tax orders 02 and
  03/2026, special order 1/2026) were not an old Bangla font: they are scans with a built-in OCR layer that turned
  the Bangla into English letters ("roHqlE-fr <l.(Etrfft ..."), and the damaged-text test passed them as text.
  Their 17 text-layer pages were set back to PENDING_VISION (copy saved first: regwatch.before-nbr-requeue-20261210.db)
  and the page-image job read them all cleanly within minutes.
- All 6 then analysed the Phase 1 way: eVAT online returns mandatory for banks, insurers, mobile banking and eight
  manufacturing sectors; online income tax returns for individuals with five exempt groups; the section 272
  penalty rules; "specified persons" for deduction at source; the sea-going vessels VAT exemption extended to
  30 June 2028; cigarette price tiers and stamp rules from 16 September 2026. 7 points held at first (numbers
  written as words, links to SROs not in the library) were reworded or dropped; none held.
- Same problem elsewhere: a word-shape scan of every text-layer page finds about 120 more pages of this English-
  letter garbage in about 55 Bangladesh Bank documents, 13 of them already analysed. Not fixed yet: a simple
  word-shape threshold also catches English rating tables and annexes, so the detector needs a second signal
  before it goes into `extraction/quality.py`.
- Detector added (`page_router.looks_like_scrambled_text`, reason `scrambled_text_layer`): a page is scrambled when
  under 5% of its words are common English words and it has odd symbols among the letters ({ < $ € and the like,
  1% or more) or many vowel-less words (20% or more). Name lists and XML samples in annexes have no odd symbols and
  are left alone. New imports send such pages to page-image reading. On the live library it flags 151 pages in 58
  documents (13 analysed).
- Older pages sent back (10 Dec): `requeue_pages.py --scrambled` finds them. 103 pages in 38 unanalysed documents,
  then 17 pages in the 13 analysed ones (only 4 points cited those pages, each saying the page was unreadable), all
  re-read from page images: 120 of 120 now SUCCESS_VISION. Database copies before:
  `regwatch.before-requeue-20261210-0800.db` and `regwatch.before-requeue-analysed-20261210.db`.
- The 13 analysed documents were analysed again by hand (Phase 1) on the new text: the "unreadable" points are gone
  and the enclosed government memos are summarised (Hajj IBAN rules and cost limits, Eid salary orders, holiday
  notices, raw jute export rules and fee, primary dealer appointments). The second reading hides some points where it
  disagrees with page 1, and links to ministry memos stay hidden (the memo number is not matched in Bangla quotes).

## 10 December 2026: 14 older BSEC documents analysed (2025 backfill)

- The BSEC source brought in older 2025 documents today. 14 short ones were analysed by hand (Phase 1) and loaded
  through the upload checks: withdrawal of two enquiry orders, repeal of the CCA interest directive, the Shari'ah
  Advisory Council orders (repeal, cancelled and new nomination committee, new council), two 5-year prohibitory
  orders on former issue-manager CEOs, female independent director deadline moved to 31 December 2025, the CCA
  interest rule change (25% to the IPF half-yearly, report within 10 days), cash dividend in a separate account,
  conditions on extended negative-equity provisioning, the BO account fee (Tk. 150) and the investment-education
  rules change.
- First uploads held 15 points; all were reworded or dropped and re-uploaded with none held. Points show once the
  second reading of their scanned pages reaches them (the queue was about 4,800 checks behind at the time).
- Gaps found: "abstain from appointing" is not a prohibition word, so the two prohibitory orders carry the ban in
  their summary, not as requirements. Links to rule books outside the library (Depository Regulations 2003,
  Investment Education Rules 2016) were left out.
- Not done yet: the three long BSEC rule books (Margin Rules 2025, 20 pages; Mutual Fund Rules 2025, 84 pages;
  Public Offer of Equity Securities Rules, 84 pages).

## 10 December 2026: 34 NBR documents analysed

- 34 of the 40 imported NBR documents (income tax and VAT SROs and General Orders, June 2026 budget set plus
  February LP gas notices) were analysed the Phase 1 way and loaded through the server's checks. Each passed the
  local wording checks first; the server's second reading then hid 19 points on 5 scanned documents where the page
  could not be read clearly, which is the check working as intended.
- 6 documents were not analysed because their text did not come through: SRO-141 (letterhead only), income tax
  order 02/2026, special order 1/2026 and order 03/2026 (section 272) are in an old Bangla font that reads as
  garbage, and VAT orders 11 and 12/Mushak/2026 the same. The import's damaged-text test missed these; they need
  their pages read again before they can be summarised.

## 10 December 2026: BSEC directive on Investors' Protection Fund claims analysed

- New BSEC directive (CMRRCD, 10 December 2026, immediate effect) to Dhaka Stock Exchange and the trustee board of
  its Investors' Protection Fund: affected investors of the four defaulted TREC holders who received less than
  Tk. 500,000 under directive BSEC/SMMID/TREC-Meeting/2022/673 may claim the balance up to Tk. 500,000; those paid
  Tk. 500,000 or more get nothing further; unpaid amounts stay valid claims. 3 duties (Dhaka Stock Exchange as the
  actor), all 14 points passed the checks including the second reading, shows as Ready.

## 10 December 2026: NBR (income tax and VAT) as the third regulator

- New checker `sources/connector/nbr.py` reads NBR's SRO and General Order lists on nbr.gov.bd (40 rows a page,
  number, date, description, PDF), one request at a time through its own gate (`NBR_REQUEST_INTERVAL_SECONDS`).
  `NBR_LISTS` = income-tax,vat (customs can be added later); rows dated before `NBR_OLDEST_DATE` (2025-12-01)
  are never read in. Setup: `backend/scripts/nbr_source.py add | dry-run | import | on | off`.
- Departments are the tax: TAX (Income Tax), VAT, CUSTOMS. Types SRO and GENERAL_ORDER. Addresses
  `/circular/nbr/...`. Summaries use NBR rules (SROs, Acts and sections, exact rates and dates).
- Six tax categories (TX_SOURCE, TX_VAT_SOURCE, TX_RATES, TX_RETURNS, TX_RULES, TX_TRADE), grouped "Tax (NBR)"
  in the dashboard menu. Tax or VAT deducted at source shows "For you" to every reader whose institution type
  is set (everyone deducts it on payments they make).
- Readers: NBR is in "Which regulators do you follow?"; on by default for auditors and importer / exporter
  companies; the dashboard offers it once to others (after the BSEC offer). Daily email subject names every
  regulator in it ("4 new documents today: 1 Bangladesh Bank, 1 BSEC, 2 NBR").
- Home page, titles and footer now name Bangladesh Bank, BSEC and NBR. The /circulars/bsec and /circulars/nbr pages
  no longer call their documents "circular letters of Bangladesh Bank".
- Live: 40 NBR documents since 1 Dec 2025 imported (TAX 6, VAT 34); hourly check switched on.

## 9 December 2026: capital-market institution types; choose the regulators you follow

- Institution type picker is grouped (Banks, Finance companies, Capital market NEW, Other) with four new types:
  merchant bank, stock broker / dealer, asset manager, other listed company (`audience/kinds.py`). Banks, NBFIs
  and capital-market firms can tick "listed on DSE / CSE", which adds BSEC's rules for listed companies to their
  "For you" list. Saved in the reader's profile settings (no table change).
- Regulators you follow: Alerts settings has "Which regulators do you follow?" (Bangladesh Bank, BSEC). Until a
  reader chooses: Bangladesh Bank for everyone; BSEC too for capital-market types, listed institutions and
  auditors. Bank readers see a one-time dashboard card offering BSEC (Follow BSEC / No thanks).
- Alerts and the daily email now carry BSEC for its followers (`ALERTS_QUIET_INSTITUTIONS` is empty by default;
  each new-document alert names its regulator and only followers get it). Older BSEC documents (issued more
  than a week ago, e.g. a year imported by hand) never alert. When BSEC is in a day's email the subject reads
  "3 new documents today: 1 Bangladesh Bank, 2 BSEC"; a Bangladesh-Bank-only email is unchanged.

## 9 December 2026: home page names both regulators; grouped menus

- Home page, site title and footer no longer say "Bangladesh Bank circulars" only: "Bangladesh Bank and BSEC
  circulars, summarised" (owner).
- Dashboard with All regulators: the Department and More categories menus are grouped (Bangladesh Bank / BSEC,
  Banking / Capital market), so BSEC's departments and categories are not lost at the bottom of one long list.

## 9 December 2026: BSEC display fixes (design review against the regulators mockup)

- Dashboard: switching regulator now replaces an open document from the other regulator with the first of the new
  list. Wording follows the switch ("Showing 30 of 32 BSEC documents", "All BSEC", "All documents"; the question box
  example changes for BSEC). On phones the switch says "All" and its scroll bar is hidden, so the row fits.
- BSEC departments: page 1's letterhead names the department, so `institutions/bsec_departments.py` files each BSEC
  document under it (CMRRCD, Intermediaries, Surveillance, Corporate Governance, Corporate Finance, Mutual Funds,
  Financial Literacy) after every check. The Department menu shows for BSEC (small departments too when one
  regulator is picked). BSEC addresses stay `/circular/bsec/...` whatever the department.
- Capital-market categories (`taxonomy.py`, `CM_*`: listing, disclosure, dividends, trading, brokers and merchant
  banks, margin, mutual funds, bonds, investors). BSEC documents are sorted against these plus the shared ones
  (governance, AML, ICT, green, financial statements, Islamic); Bangladesh Bank circulars never get them.
- Labels: unnumbered BSEC rows read "Directive · Surveillance" on the dashboard, search and /circulars (which also
  showed no label before). Long BSEC file numbers in "Cites" shorten to "BSEC Directive, 19 May 2026".
- Search: "Best match" is the default once words are typed (Newest first is still in the menu); documents filed
  under a category a word names come right after title matches. "margin" matches as a whole word, so it no longer
  finds "marginalised". The search tab title no longer says Bangladesh Bank only; the count says documents when
  more than one regulator is in view.

## 9 December 2026: analysis rules for BSEC documents

- The analysis rules named Bangladesh Bank as the issuer of every document. `prompts.user_prompt_template_for(code)`
  now gives BSEC documents rules that name the Commission, "report to the BSEC or a stock exchange", and BSEC
  citations; the pipeline picks it from the document's institution. Bangladesh Bank's rules are unchanged.
- New institution kinds for capital-market duties (who must act, applies to): listed companies, stock exchanges,
  stock brokers and dealers, merchant banks, asset managers and mutual funds, depository participants
  (`claims/wording.py` ENTITIES, labels in `audience/kinds.py` and `frontend/services/claimWords.ts`).
- The 32 BSEC 2026 documents were analysed by hand in a coding session (the Phase 1 manual way) and loaded through
  the upload endpoint's normal checks.

## 9 December 2026: BSEC across the site (regulator switch, tags, cards)

- Built from the regulators mockup (BSEC parts; NBR later). Dashboard: a regulator switch above the boxes
  (All regulators / Bangladesh Bank / BSEC with counts); picking one changes the boxes, categories and the
  Department menu (hidden for BSEC, which has no departments). Subtitle names every regulator. Each card has a
  regulator tag (BB, BSEC), and unnumbered BSEC documents show their type ("Directive").
- Search: the Department menu is grouped by regulator ("All Bangladesh Bank", its departments, "All BSEC");
  each hit has a regulator tag. API: `regulator` on `/feed`, `/feed/counts` (which also lists `regulators`) and
  `/documents/search`; search hits carry `issuer_code`.
- Public /circulars: title and text cover both regulators, one card per regulator (BSEC links to /circulars/bsec,
  Bangladesh Bank to its departments), and a regulator tag on each row of the mixed newest list. Public lists
  carry `regulator`; hubs list `regulators`.
- Home page: under the boxes, "Also: N BSEC directives and orders" links to /circulars/bsec.

## 9 December 2026: BSEC documents name BSEC on the signed-in circular page

- The signed-in circular panel said "Bangladesh Bank" and "Circular" for BSEC documents. The document API now
  sends the issuer (`issuer_code`, `issuer_name`); the panel, mind map and dashboard cards show "BSEC Directive"
  and "Bangladesh Securities and Exchange Commission" for them. Bangladesh Bank circulars are unchanged.

## 9 December 2026: mind map titles in view, Dashboard opens at the top

- Mind map: a branch title sat at the middle of its points, so on a long branch (many requirements) it was off screen
  until the reader scrolled halfway down. A branch taller than about 260 px now has its title beside its first point;
  short branches stay centred.
- Going from the home page to Dashboard on a computer opened at the footer and then scrolled up. The home page's
  section snapping (the footer is a snap point) was still on for a moment as the dashboard arrived, so the browser
  snapped to the footer. It is now switched off in the same step the page changes.

## 9 December 2026: a restart no longer delays the Bangladesh Bank check

- The server checks bb.org.bd every hour, and the schedule started over at each restart, so every deploy pushed the
  next check a full hour later. Three deploys on 9 Dec left a two-hour gap (closed with a check by hand; nothing was
  missed). Now, when the backend starts inside the monitoring hours and the last check is older than one interval,
  it checks one minute after starting, then carries on with the normal schedule. Not outside the hours, and not
  while the source is backing off after failed checks (`workers/scheduler.py`, `catch_up_due`).

## 9 December 2026: BSEC documents for 2026 in the library, without alerts

- BSEC's 2026 directives, orders and notifications are imported into the library, so they show on the site. The
  scheduled BSEC checks stay off; `backend/scripts/bsec_source.py import-year [YEAR]` imports one year by hand.
- BSEC documents never send a "new circular" alert and never go in the daily email: alert and email wording still say
  Bangladesh Bank. The rule is the setting `ALERTS_QUIET_INSTITUTIONS` (default "BSEC"), applied where the alert is
  made (so the import, the analysis upload and the catch-up sweep all respect it) and in the daily email's list.
- BSEC documents have no number on BSEC's list, so their address and label come from the regulator's code:
  `/circular/bsec/2026-eligibility-criteria-...` and "BSEC", not "BB" (`library/public.py`). Bangladesh Bank
  addresses do not change. Their "Source pages" link goes to sec.gov.bd.

## 9 December 2026: BSEC checker built, switched off

- A second checker reads the Bangladesh Securities and Exchange Commission's "Act, Rules and Regulations" page
  (sec.gov.bd): one table of every directive, order, notification, rule and guideline, back to 2000 (573 on 9 Dec).
  The regular check asks for this year only (and last year too in January); the daily full check reads the whole table
  (`sources/connector/bsec.py`). BSEC's "Office Order / Circular" page is not used: it holds the Commission's own staff
  orders.
- BSEC reuses file names ("Order.pdf", "Directive.pdf") for different documents, so a BSEC row is known by its date,
  subject and file together, not by the file address alone. The weekly archive re-check stays on Bangladesh Bank files.
- Each checker may only fetch from its own site, and sec.gov.bd has its own one-at-a-time gate (10 s apart), so it
  never slows the Bangladesh Bank checks.
- It is **off**: nothing from BSEC reaches readers. `backend/scripts/bsec_source.py add` creates the BSEC institution
  and its source switched off; `dry-run` shows what the checker would find without saving anything; `on`/`off`
  switch it. Before switching it on, the screens need the regulator tag and filter, and BSEC documents need a web
  address of their own (today they would fall under /circular/bb/...).

## 8 December 2026: one setup box on the dashboard

- "Tell us your institution type" and "Set up your institution" sat one above the other. The institution type is now
  the first step of the checklist (6 steps); "Choose" opens the same picker inside it, and the separate card is gone
  from the dashboard (`components/growth/TeamSetup.tsx`).

## 8 December 2026: no more page-load error for signed-in readers

- Every signed-in page load logged React error #418: the header read the saved user while the page was still being
  built, so it did not match the page the server sent, and React threw that page away and rebuilt it in the browser
  (slower first load). The header now reads the user just after loading and keeps the account corner empty for that
  moment, so "Sign in" never flashes for a signed-in reader (`components/AppHeader.tsx`). Checked signed in and signed
  out, on the dashboard, a circular, alert settings and the home page: no errors.

## 8 December 2026: misread words corrected when both second readers agree

- Our text of a scanned page comes from one reading of the image. When both second readings (two other
  models, reading just those lines) print the same other word at the same place, ours is the misread one, and
  it is now corrected the way wrong figures already were: the point is checked on the corrected sentence and
  its quote shows the corrected word, with a note of the change. Never corrected: a word only one reader
  differs on, a figure, a "no" word, a change that adds or removes a "shall" / "may" / "must not", a word that
  also stands elsewhere in the sentence, or more than 3 words in one sentence. Words never spread to other
  sentences (`claims/reading.py` `word_fixes`).
- Applied to the stored readings with no new calls: 41 sentences in 67 circulars corrected, e.g. "সংশিষ্ট" to
  "সংশ্লিষ্ট", "বিআরিপিডি" to "বিআরপিডি", and BRD Order 01/2026's "রেগুলেশন" to "রেজল্যুশন" (the page says
  Resolution Act). About 1,400 points checked again.
- BRPD-1 Circular No. 19 (safe deposit lockers): 99 of 107 points now show, including the agreement terms on
  locker **inactivity** (our text had "activity"). 8 stay hidden where the two second readers disagree with
  each other.

## 8 December 2026: What's new, feature popups and team invites in the app

Goal: more sign-ups and more teams. Readers now learn about features inside the app, and are led to bring their
colleagues into one workspace. Frontend only, no backend or database change (`components/growth/`, `services/growth.ts`).

- **What's new** in the bell: an Inbox / What's new switch. Cards with a picture, a line of text and a button; a red dot
  on new ones and on the bell. Items live in the `NEWS` list in `services/growth.ts`; each says how it appears once:
  big popup, corner card, pointer bubble next to its button, or feed only.
- **Registers and tasks showcase** for readers with no workspace: "Stop tracking circulars in spreadsheets", a small
  register picture and five points (registers, my tasks, evidence and sign-off, board report, audit trail), button
  "Create your workspace". Readers who already have a workspace see "Your register is ready" instead.
- **Invite your team** dialog (from the dashboard card, popups and the checklist): creates the institution's
  workspace, adds colleagues who already have an account, and for anyone else shows "hasn't signed up yet" with email
  and WhatsApp buttons. Share by WhatsApp, email, LinkedIn or copy link (`?utm_source=invite&utm_medium=...`).
  Joining automatically on sign-up is not live yet (needs the invites backend).
- **Dashboard:** "Set up your institution" checklist (workspace, departments, 2 colleagues, first assignment, a due
  date; shows the next step only) and the dark "Invite your team" card. Both can be hidden.
- **Pointer bubbles** the first time someone sees Assign to team, Email, Mind map, History & links and Add to list.
- **Nudges:** after clicking Assign with nobody to assign to; after 3 circulars read while the workspace is just them;
  an assignment due within 3 days; a workspace still one person after 7 days.
- **Rules:** at most one popup or corner card per browser session (a reaction to the reader's own click is the one
  exception), none in a reader's first session, none while a dialog is open; the big popup only on the dashboard.
  What was seen is kept in the browser (`regwatch_growth`).
- **PostHog events:** `growth_shown`, `growth_clicked`, `growth_closed` (with `id` and `surface`), `invite_opened`,
  `invite_shared`, `invite_member_added`, `invite_not_registered`, `workspace_created`.
- **Fixes after checking on the live site (same day):** a browser restoring the scroll position on reload no longer
  counts as the reader being busy, so the big popup is not turned into a corner card; on phones, where Assign to team,
  Email, History & links and Add to list sit inside "More", the pointer bubble points at "More" ("Tap More, then ...");
  the phone bell sheet has its close button in the Inbox / What's new row instead of an empty row.

## 8 December 2026: BRPD-1 Circular No. 19 (safe deposit lockers) analysed

- New circular, effective 1 January 2027: the first common rules for safe deposit lockers at every scheduled bank
  (board-approved locker policy, first come first served allotment with KYC, rent fixed for three years with
  2 months' notice of a change, security deposit up to 3 years' rent earning savings interest, SMS alert before
  each access, CCTV footage kept 360 days, nominee handover within 30 working days, dormant lockers after 3 years
  opened only after notices and before witnesses). 89 duties; it shows as Ready while its 6 scanned pages finish
  the second reading.
- The duty-word check did not know "করবেন" (polite "shall do") or "রাখবে" ("shall keep"), so true duties were
  held back. Both now count as "shall" (`claims/wording.py`).
- The second reading found the page's paragraph numbers are 2.1 to 2.4, not 1.1 to 1.4 as our page reading had
  them; the points were corrected by themselves and the clause numbers fixed.
- 12 points stay hidden because our page reading has a wrong or garbled word that both second readers read
  differently, e.g. "সক্রিয়তা" (activity) where the page says "নিষ্ক্রিয়তা" (inactivity), "সংথ্থয়ী" for "সঞ্চয়ী"
  (savings). The system corrects figures by itself but not words, so these wait.

## 7 December 2026: the free-circular count is hard to miss

- **On every circular a visitor opens:** a large card with the number left, one bar per free circular and a Register
  button: "1 free circular left / You have read 1 of 2". On the last free one it turns amber: "This is your last free
  circular / The next circular you open needs a free account" (`components/FreeMeter.tsx`, reader and public page).
- **In the header on every page, for visitors:** "2 free circulars left", then amber "1 free circular left", then
  "Free limit reached" (shorter on phones). It opens Register.
- **In Register and Sign in:** once the limit is used up, an amber "Free limit reached" box says "You have read 2 of 2
  free circulars on this device. Register free to keep reading every circular. No card, no payment." Before that,
  Register shows "Without an account you have N of 2 free circulars left."

## 7 December 2026: FEPD-2 Circular No. 13 analysed

- New circular: every Authorized Dealer sets up a dedicated hotline / contact number for inward wage remittance
  complaints, shows it prominently on its website, sends it to FEPD-2 by 31 December 2026, keeps it working and
  resolves complaints on time. 5 duties, all 16 points passed the checks, shows as Ready.

## 7 December 2026: FEPD-1 Circular Letter No. 26 analysed

- New circular (the USD 300 per-transaction limit for online card payments in FEPD-1 Circular No. 40/2026 covers
  only the purchases in its paragraph 2(20); card payments with their own facilities, such as education fees, visa
  fees, air tickets, freelancer IT costs, travel abroad and ERQ / RFCD balances, are not capped by it): 16 duties
  and permissions, all 29 points passed the checks, shows as Ready. Recorded as clarifying FEPD-1 Circular No. 40.
- The first upload had 5 points held back by the checks for loose wording on our side (a number or a "must not"
  the quoted sentences did not carry); they were reworded and the analysis replaced.

## 7 December 2026: Android app 1.1.1, same register rule as the website

- **Two free circulars in the app too.** Without an account the app opens 2 circulars in full (counted once per
  circular on the phone; opening one again is free). The circular shows "You can read 1 more circular free" or
  "This was your last free circular", with a Register button.
- **The 3rd circular shows "Register free to keep reading"** with Register, Sign in and "Back to the circular list".
  It has no way into the circular; the phone's back button returns to the list.
- **Need an account from the start:** Ask (on a circular and the Ask AI tab), the mind map, the full requirements
  (visitors see only their headings), the key dates, the source pages, the original PDF, Read later and "Applies to
  me". Each opens Register with a line saying what it is for. Visitors see the parts of a circular as a plain list
  instead of the mind map.
- **The lists stay free:** Home, Search and every filter. Opening a list is never counted.
- **Shorter sign-up:** email and password only. Name, phone, company and designation come next with "Skip for now",
  and can be finished later from "Finish your details" on the Profile tab.
- **Opens at once:** registering or signing in from the wall opens the circular straight away, and Home, Profile,
  Saved and Ask AI change with it.

## 7 December 2026: register to keep reading

- PostHog showed about 500 visitors in two weeks but only 3 sign-ups, so the free reading is much shorter now.
- **Two free circulars.** A visitor without an account can open 2 circulars in full. The 3rd opens "Register free to
  keep reading". It cannot be closed into reading; Sign in and the circular list stay on it. The 7-day open period
  is gone.
- **Need an account from the start:** Ask, the mind map, the full requirements and dates in the reader, the source
  pages, the PDF panel, email, assign, read later and lists. Each shows a short "Register free to ..." card.
- **Shorter sign-up.** Only step 1 (email and password) is needed. Steps 2 and 3 have "Skip for now" and can be
  finished later from "Finish your details" in the account dialog.
- **Opens at once.** Registering or signing in unlocks the page you are on straight away, with no reload.
- **Search engines see the same page as before.** The circular lists and the summary on each circular page are
  still sent in full by the server; the count runs only in the browser and skips search engines. The circular page
  carries the standard markup for content that is free with registration.
- **New PostHog events:** `gate_shown` (wall or feature), `gate_signup_started`, `gate_signup_completed`,
  `gate_signin_completed`, and `signed_up` now says where it came from.

## 7 December 2026: Android app 1.1.0, thumb-first Home

- **Header**: logo, an institution type pill, Search and the alerts bell. Signed in with an institution type, the pill
  reads e.g. "Bank · 15 deadlines" and opens the institution type picker; signed out it opens sign in.
- **One row of filter tiles** with counts: Today · This week · For you (signed in with an institution type) ·
  Deadlines · More. Each tile filters the list; tapping the chosen one again shows all. **More** opens a bottom
  sheet with This month, All circulars, the 12 busiest departments and every topic; while one of those is on, the More
  tile names it.
- **Deadlines** come from the website's applies grid (`/public/grid`): this year's circulars with a deadline today or
  later, soonest first, and only the For you ones when an institution type is set. Feed rows show "Due 15 Mar" when a
  circular has one. No HIGH / MED labels: circulars carry no priority data.
- **Quick topics** row under the tiles: topics this phone opens most first, then the biggest. The feed takes a
  `topic` filter.
- **Bottom tabs** now read Home · Ask AI · Saved · Profile, labels always shown. Search moved to the header (back
  arrow, keyboard up on open); the bar steps aside while the keyboard is up.
- Signed release `android-v1.1.0` (versionCode 2) updates 1.0.0 in place. Checked on the owner's phone against the live
  site (signed out) and against a local backend with a throwaway account (signed in, Conventional bank).

## 6 December 2026: two new circulars analysed

- **FEPD-2 Circular Letter No. 04** (designated Authorized Dealers must arrange the foreign currency for import
  payments and outward remittances themselves; no more "corporate deals" sending customers to other banks):
  4 duties, all 15 points passed the checks, shows as Ready. Bangladesh Bank's list gave it no subject, so its
  title read only "FEPD-2 Circular Letter No. 04:"; the subject from the circular itself was added.
- **SDAD Circular Letter No. 27** (finance companies no longer send the Excel copy of their FICL statements on CD
  each quarter under ISMD Circular No. 01 of 2020; hard copies are collected on request): no new duties, the
  change is recorded as amending that circular. Its page was read from the image, and the second reading hid 8 of
  its points: the reader gave the "।" after the paragraph numbers ("৩।") as a straight bar ("৩|"), so the
  stray number counted as an extra figure. A bar after a paragraph number now counts the same as "।"
  (`claims/reading.py`); once deployed, the stored readings are judged again with
  `backend/scripts/rejudge_readings.py --yes` (no new calls) so the points show.
- Both were run by hand on the server with the same checks as the upload endpoint (Phase 1, manual).

## 4 December 2026: Android app

- A native Android app (folder `android/`) shows everything the website does: the circular feed with Today /
  Week / Month and department filters, For you, the circular map and its sections, the page viewer, search, Ask,
  Read later, sign in / create account and institution type. Screens lead with icons and pictures, one idea each.
- **Phone alerts**: the app checks for new circulars every 30 minutes and shows a notification for each one;
  tapping it opens the circular. Readers can limit alerts to circulars that apply to them.
- Tested on a real phone: every tab and screen, light and dark, large text, landscape (side rail), notifications
  and their links. The phone's Wi-Fi had no internet, so testing used a copy of the server on the Mac; the
  build for amarcircular.com is in `android/dist/AmarCircular.apk`.
- 5 December: checked on the phone against the live site: feed, a circular with its History and Dates, search,
  and a live alert that opens its circular. Dates in points now read "3 Dec 2026" instead of "2026-12-03".
- Home now opens with the same four cards as the website (Today, This week, This month, All circulars) in the same
  colours; tapping one filters the list and turns it green. "Send a test alert" is gone from the app (it was a
  developer check, kept only in test builds).
- A sign-in that failed with "wrong email or password" was made on the earlier test build, which talked to a copy
  of the server on the Mac that does not have that account. The live build signs in against amarcircular.com.
- Signing in on the phone could still fail when a long saved password was typed by hand (O and 0, l and I look
  alike). The app is now linked to amarcircular.com (`/.well-known/assetlinks.json`), so the phone's password
  manager offers the password saved for the website, the same one Chrome fills in. Line breaks picked up when
  pasting a password are dropped.
- The real cause, from the live sign-in log: the website signed in with the saved password while the phone was
  refused with the same one. Text copied over to a phone often carries a space at the end or an invisible
  character, which the server rightly counts as part of the password. The app now drops spaces and invisible
  characters from the email, and if a sign-in is refused it tries once more with the password's end spaces and
  invisible characters removed (a password that really has them still works first time). Tested on the phone
  with a password of the same kind, pasted with a trailing space: refused before, signed in now.
- Still refused: the phone's password box held a zero where the saved password has the letter O (7th character),
  so the server was right to say no. Shown passwords (eye button) now use a monospace face with digits in green
  and symbols in red, as password managers do, so 0 and O, l and I can no longer pass for each other.
- The app is now signed with its own release key (kept off GitHub, backed up outside the code) and published as a
  download on GitHub Releases. Phones with an earlier test copy need it uninstalled once before installing.
- Not yet on Google Play: it needs a release signing key first (see `android/README.md`).

## 29 November 2026: yearly lists link year to year and end on their own

- Holiday lists (one per year, separate series for banks and for finance companies) are no longer treated as
  replacing each other: each one covers only its own year. Each list now shows its previous and next year's list
  ("Holiday list 2026 / Holiday list 2028") on the circular page.
- Once its year is over (Dhaka time) a list shows **Ended** instead of In force, linking to next year's list. The
  2026 lists stay In force until 31 December 2026. Compliance change alerts ignore Ended (nothing changed the rule).

## 28 November 2026: two much-searched BRPD circulars now on the site

- **BRPD Circular No. 15/2024** (Master Circular: Loan Classification and Provisioning, about 140 searches a
  month) was in the library but hidden: on 13 Nov a test record with the same number was made in the real
  database, and the archive import put the real PDF under it. The record is now a normal circular with its real
  date (27 Nov 2024), it was analysed (64 points shown) and it is Ready. The import now never matches a test
  record, by file or by number.
- **BRPD Circular Letter No. 26/2025** (about 170 searches a month) was stuck on "Analysing" because its page's
  second reading had not run yet. It ran today and the circular is Ready (18 points shown).

## 28 November 2026: no more circulars stuck on "Analysing"; fairer second reading for Bangla

- A circular whose points were all thrown out no longer says "Analysing" for ever: it loses the label and goes
  back to the analysis queue. 7 circulars were stuck like this since 13 November; all 7 were analysed again
  (FID Circular No. 03, FCRPD Circular No. 06/2026, FEPD-1 Circular Letter No. 14, DFIM Circular Letters 01 and
  06/2026, BRD Order 01/2026, BRPD-1 Circular Letter 02/2026). FCRPD Circular No. 06/2026 got its missing number.
- The second reading (the page image read again and compared with our text) counted Bangla spelling variants as
  misreadings. It now accepts: ya-phala (ফাইনান্স / ফাইন্যান্স), a paragraph number the strip catches ("৩।"),
  header lines read in another order, memo numbers with more or fewer zero groups, and Devanagari digits
  (२०२६ = ২০২৬). A word changed for another (রেগুলেশন / রেজল্যুশন) still fails. Saved readings were judged again
  with no new calls: 85 sentences cleared and 7 had a figure corrected across the library, 819 points re-checked.
- Still failing, correctly: BRD Order 01/2026 (our text says Regulation Act 2023; the page says Resolution Act)
  and BRPD-1 Circular Letter 02/2026 (the two readers disagree on the header date).

## 28 November 2026: new home page and header

- **Home page, rebuilt in full-screen sections** (snap scrolling on computers):
  - **Hero:** a much larger "Grab the updates first!" over a dotted background that glows green around the mouse, with the Today / This week / This month / All circulars cards below. Read later and the picture beside the title are gone.
  - **"Only a few need you now."** This year's circulars as dots on a grid: across is who they apply to, up is how urgent they are (a duty with a deadline ahead, a duty, or information only). Switch between Conventional bank, AD bank, Islamic bank, NBFI and MFS / payments to re-sort them, and hover any dot to see that circular. The data comes from the new `/public/grid` feed (cached 10 minutes).
  - **How it works:** five numbered steps (Caught, Explained, Proven, For you, Done). They play once the section is on screen, and hover jumps to a step.
  - **Dark band for compliance teams:** glowing cards, and dots that light up under the mouse.
  - **Four feature sections:** summaries, mind map, Ask, and history & links.
- **New dark footer on every page:** link columns, the disclaimer, and a giant dotted "Amar Circular" that lights up under the mouse.
- **Header:**
  - Computers: taller, with green-tinted glass and a bottom line, a bigger logo and larger text. Dashboard / Search sit centred, and the duplicate search box and the theme button are removed.
  - Phones: the bottom bar matches the header and is taller.
- **Search page** now opens with the same "Amar Circular Intelligence" heading and single search-or-ask box as the dashboard, instead of separate Search / Ask a question tabs. Words search every circular below; a question gets an answer with the pages it came from.

## 28 November 2026: For you (institution type, Applies to me)

- **Who each circular applies to** is now stored for every circular (`document_audiences`): the checked analysis
  first, else the circular's addressee line ("all scheduled banks", "Authorized Dealers", "সকল তফসিলি ব্যাংক"),
  else its department. No AI. Checked against 664 analysed circulars: scheduled banks 99% right / 95% found,
  authorised dealers 99% / 98%, NBFIs 92% / 89%. New circulars are filled in by themselves.
- **Institution type** per reader: conventional, Islamic, state-owned, specialised (not scheduled), foreign bank,
  NBFI, MFS / payment provider, money changer, auditor / consultant, company (importer / exporter), other, plus
  "AD branches?" for banks. Filled in from the company name for known banks, NBFIs, MFS and audit firms; otherwise
  sign-up asks once, and a one-time dashboard card says "Tell us your institution type". Changeable in Account.
  Workspace members without their own type inherit the workspace's.
- **For you**: a pill on each list row and a "For you" filter first among the category pills; hovering (or tapping)
  the pill shows why, with "Not for me". The circular page says who it applies to, with Applies to me / Not for me.
- **Marks teach similar circulars**: Applies to me flags later circulars sharing its department and categories;
  one Not for me never overrules the institution type (it takes repeated ones); nothing is ever hidden. Learned
  interests show in Account and each can be removed. In a workspace a mark counts for the team and is audited.
- **Daily email**: For you circulars come first, with a For you pill.
- Look (owner, same day): the For you pill is blue; "In force" is a small green dot and "Ready" a green check mark
  on lists, search results and the circular header (Amended / Replaced / Repealed keep their words). The For you
  note floats above the page so a list's edge never cuts it off.
- The green dot and check mark have tooltips (hover, or tap on phones): "In force: no later circular has changed
  or replaced this one." and "Ready: checked against the original circular."

## 28 November 2026: re-uploaded PDFs keep their analysis

- Bangladesh Bank sometimes replaces a published PDF with a corrected copy (a reformatted date, a fixed
  cross-reference). The site stored it as a new version without an analysis, so the circular went back to
  "Analysing" (FEPD-2 Circular Letter No. 03, FEPD-2 Circular No. 12, FEPD-1 Circular Letter No. 23; all three
  restored by hand).
- Now, after each hourly check, a new version whose pages read the same as the analysed one (97% or more of the
  words on every page, same page count) keeps the analysis automatically (`analysis/carry_version.py`). A real
  change still waits for a fresh analysis.

## 27 November 2026: daily email only when something came

- The daily update is no longer sent on days with no new circulars ("No new Bangladesh Bank circulars today"
  is gone).
- Removed the line "Each one opens with the summary and the exact page in the original." from the daily update.

## 27 November 2026: new logo

- The new Amar Circular logo (page with a star inside an open ring) replaces the old "A" square: full logo in the
  header (light and dark versions), the icon alone on phones, the browser tab icon, the installed-app icons and
  the link preview image. The app's icon cache was renewed so installed apps pick up the new icon.
- Phones: the full logo now sits centred on its own row at the top, with the search bar and Sign in / Register
  on the row below.

## 26 November 2026: FEPD-2 Circular Letter No. 03 analysed

- New circular (price verification platform and a central price monitoring cell for Authorized Dealers, due
  1 January 2027) analysed and uploaded; all 15 points passed the checks and it shows as Ready.
- Public circular pages now print "Who it applies to" as readable names (Authorised dealers) instead of
  codes like AUTHORIZED_DEALER.

## 26 November 2026: search engine pages (SEO)

- **Keyword research** (`docs/seo/KEYWORDS.md`): "bangladesh bank circular" is searched about 12,100 times a
  month in Bangladesh, "brpd circular" 1,900, "bfiu circular 26" 1,000, all with low difficulty. People search by
  department and number, which is how circular pages are already addressed.
- **List pages** that search engines can read: `/circulars` (newest), `/circulars/<department>` (BRPD, FEPD, DOS,
  BFIU and 22 more), `/circulars/<year>` and `/circulars/topic/<subject>` (29 subjects). A page exists only when at
  least 3 of its circulars have a summary. Each has a short unique intro, Bangla line, breadcrumbs and links to all
  the other lists.
- **Circular pages:** title starts with the full reference and year ("BRPD Circular No. 16/2022: ..."), a Bangla
  reference line ("বিআরপিডি সার্কুলার নং ১৬/২০২২"), a link to the original PDF on bb.org.bd, subject links and up
  to 8 related circulars.
- **Site-wide:** keyword title and description, Organization and WebSite (with search box) structured data, footer
  links to the main lists, Search Console and Bing verification tags read from `NEXT_PUBLIC_GOOGLE_SITE_VERIFICATION`
  and `NEXT_PUBLIC_BING_SITE_VERIFICATION`, `/llms.txt` for AI search, and the sitemap now lists the list pages too.
- **IndexNow:** the live server tells Bing about new pages every hour (`modules/library/indexnow.py`, key file in
  `frontend/public/`). Google reads the sitemap instead.
- Future SEO work is dated in TickTick, project "amarcircular seo".

---

## 24 November 2026 (night): site behind Cloudflare

- **The domain's DNS moved from Spaceship to Cloudflare** (free plan). The domain stays registered at Spaceship.
  Visitors now reach the site through Cloudflare, which hides the server's address and adds DDoS protection and
  caching. Encryption is "Full (strict)": Cloudflare checks the server's own certificate.
- **The server trusts Cloudflare's addresses**, so the sign-up and sign-in limits still count each visitor on their
  own instead of treating everyone as one Cloudflare address.

---

## 26 November 2026: email is on

- Brevo SMTP key installed on the server. A test daily email was delivered to the owner (Brevo log: Delivered).
- "Forgot password?" is back under the sign-in password.
- The daily email of new circulars goes to every registered person at 19:30 Dhaka time, covering circulars added
  after email was switched on (26 Nov, 06:52 UTC).

---

## 25 November 2026 (night): no human review anywhere; one meaning of "AI verified"

- **"AI verified" now means one thing everywhere** (list, reader, search, circular pages): at least one point of
  the circular passed the automated checks against the page. Until then it is an **AI draft**. Before, 282
  circulars showed "AI verified" in the list while the reader said "AI draft".
- **No link or point waits for a person** (owner's rule). A link the machine confirms keeps its type (amends,
  repeals, ...); one it cannot confirm is kept as a plain "cites" link that never changes a circular's in-force
  status; a link that fails its checks is dropped from History & links. 174 requirement points that were parked
  for a person were sent back through the automated checks.
- The admin-only tag now says "N links being checked" (the automated checks are still running), not
  "awaiting review".
- **Daily email (on hold with email):** sent every day at 19:30 Dhaka time to every registered person who has not
  unsubscribed, with how many circulars came that day and each one listed (also on days with none). No AI labels
  in emails, and no welcome email.
- **Known limit:** the second reading of page images uses Gemini's free quota. All 7 keys reached today's limit;
  5,879 sentences on 759 pages wait, and the free quota clears roughly 230–500 a day.

---

## 25 November 2026 (evening): sign-up in 3 steps, emails ready

- **Sign-up is now 3 steps** for everyone: email and password (the account is made here), then name and phone,
  then company and designation, with "Step N of 3". Owner-approved.
- **Forgot password:** "Forgot password?" under the sign-in password opens `/reset-password`. The emailed link
  works for one hour and only once.
- **Emails (owner-approved designs):** welcome email after sign-up; the branded daily digest of new circulars (each
  with its AI verified / AI draft mark and first summary point, linking to the circular's page); password reset.
  Digest and welcome come from "Amar Circular" <insights@amarcircular.com>, alerts and resets from
  "Amar Circular Alerts" <alerts@amarcircular.com>.
- **One-click unsubscribe** from the daily digest: mail apps' "Unsubscribe" button works without signing in, and
  the footer link opens a one-button page. It turns off only the digest.
- **Email is on hold (owner, 25 Nov):** Brevo's phone verification did not arrive, so no SMTP key is on the server
  and nothing is sent. While it is off, "Forgot password?" is hidden and the reset page asks people to write to
  insights@amarcircular.com. To switch email on later: `ssh -t amarcircular 'sudo bash /opt/regwatch/app/deploy/set-smtp.sh'`.

---

## 25 November 2026 (later): dashboard, search and reader improvements

- **Dashboard filters:** the five largest departments are pills, with **More departments** (searchable, full names
  where known, counts) and a searchable **Category** list. On phones both open as a sheet from the bottom.
  Department and category now apply together.
- **Filters are in the address** (`?dept=BRPD&topic=…&q=…&box=week`), so a filtered view can be shared, and Back
  and refresh keep it. Coming back to the dashboard returns to the same scroll position.
- **"Showing 30 of 4,786"** above the list; "Load 30 more" below it.
- **Reader actions in a clearer order:** Source pages, Mind map, History & links, Assign to team, then Save and
  Email. Original PDF, compare and add-to-register are under **More** (the PDF stays up front when a circular has
  no readable pages). On phones: Source pages, Mind map and Save, with the rest under More.
- **Search:** "Published" presets (last 30 days, last 12 months, last 3 years, this year) replace the two
  free-text year boxes, and **Sort by: Newest first / Best match**. Newest first stays the default.
- **Keyboard:** besides J/K (next/previous), **P** opens the source pages and **S** saves to Read later.
- **Mind map:** zoom in and out (up to 250%) and drag or scroll to move around large maps.
- **Navigation:** Dashboard stays highlighted on circular and History & links pages.
- **3-step sign-up** is built and can be tried at `amarcircular.com/?signup=steps`; everyone else keeps the
  one-form sign-up until it is approved.
- **Email drafts** (daily digest, welcome, password reset, saved-circular alert) are written for approval; nothing
  is sent.

---

## 25 November 2026: circulars Google can read

- **Every circular now has its own address**, for example
  `/circular/brpd/49-2024-transfer-of-jute-sector-outstanding-loans-to-block`. The page is built on the server, so
  Google and shared links see the real summary, what changed, the requirements and the dates, each with the page it
  comes from. "Open with source pages" opens the full reader.
- **Only circulars with an AI verified analysis are indexed** (659 at launch). The others still open but tell
  search engines not to index them, so thousands of empty pages do not hurt the site.
- **sitemap.xml and robots.txt** now exist. The library app (/dashboard) is not indexed; the circular pages are.
- The whole site now renders on the server first, instead of a loading spinner until JavaScript runs.

---

## 24 November 2026 (late): access rule, trust words, cited names

- **Visitor access:** a device's first 7 days are completely open, with no counter and no register prompts. From
  day 8, 5 more circulars can be read in full, then a free registration is asked. (Before: 3 free circulars.)
  Read later, lists and assigning always need an account.
- **Trust words:** readers now see only **AI verified** (points passed the automated checks against the page) or
  **AI draft**. No tooltips. Points not yet confirmed show "Page N · AI draft". Circulars with no analysis at all
  get no trust badge.
- **Cites:** the circulars a circular cites now show by name or number (for example "Guidelines for Foreign
  Exchange Transactions 2018…"). Before, unconfirmed links showed only "References a circular".

---

## 24 November 2026 (night): first audit fixes

- **Reader: "Back links" is now "Cites"**, and a new **"Cited by"** row lists newer circulars that cite this one
  without changing it (references, implements). Amended / Replaced / Repealed by stay as before.
- **Ask prompts for visitors** now say **Register free** (main button) with **Sign in** beside it. Before, the
  circular's Ask box said "Register free to ask" but its button said "Sign in".
- **Branded "page not found"** with a search box and the five newest circulars.
- **"Install the app"** is offered only from the third visit, or right after someone saves a circular, never on a
  first look.
- **Email:** Brevo authenticates amarcircular.com (DKIM, DMARC). Mail sent to insights@amarcircular.com is
  forwarded to the owner. No email is sent by the app yet (SMTP is still off).
- The full audit checklist is in `docs/audit-2026-11-24-plan.md`.

---

## 24 November 2026 (evening): home page

- **New home page at amarcircular.com.** A headline ("Grab the updates first!"), one line on what the site
  does, and right under it the **Today / This week / This month / Read later** cards. A card opens the dashboard
  with that filter on. The picture beside it is a real point from BRPD-1 Circular Letter No. 40, linked to its
  highlighted sentence on page 1; clicking it opens that circular. **Ask a question** sits below and answers right
  there. (The first version also had an "Open the library" button and three numbers; the owner asked for the cards
  in their place.)
- **Notice at the bottom of every page:** "This is not an official reference. Please verify the original reference
  at your own responsibility before making any decision."
- **The dashboard moved to /dashboard** and works as before. Old links such as `/?doc=…` (emails, alerts, bookmarks)
  still open the right circular there.
- **Card look** on both pages: each card has its own light tint (Today light red, This week light blue, This
  month light amber, Read later light grey). The card whose filter is on turns solid green with a "✓ Selected" tag,
  so it is clear what the list is showing. Today shows a red NEW tag and a red number when something was issued
  today. (The first version used strong, different colours per card; readers could not tell which one was selected.)

---

## 24 November 2026: go-live day

### Hosting and setup
- **Live at https://amarcircular.com.** One Spaceship VPS in Singapore (Standard 1: 1 core, 2 GB RAM, 25 GB
  disk), on the yearly plan ($42.44/year after the 7-day free trial). It runs the backend (FastAPI), the website
  (Next.js), the SQLite database and every PDF. Caddy gives HTTPS automatically.
- **Domain and DNS** are on Spaceship: `amarcircular.com` points to `104.207.77.129`, and `www` redirects to it.
- **Server security:** SSH only with a key, on port 22022 (Spaceship's port), with password login off. Firewall
  allows SSH, 80 and 443 only. fail2ban, automatic security updates and a 2 GB swap file are on.
- **Data moved from the laptop:** the database (4,791 circulars) and 1.7 GB of PDFs, integrity checked.
- **Demo logins:** all 22 demo and test logins (passwords were in the code) are switched off.
- **Backups:** a nightly copy at 02:30 Dhaka time to Cloudflare R2 (bucket `amarcircular-backup`), encrypted
  before upload. A restore was tested. The encryption passwords are with the owner.
- **Gemini:** Google refuses Gemini calls from the server's location, so they go through a small Cloudflare Worker
  relay that only the server may use. Page reading and "Ask a question" work through it.
- **The hourly bb.org.bd check runs on the server** (9:00 to 19:00 Dhaka). On its first day it found 4 new
  circulars by itself.

### Name and access
- **RegWatch is now Amar Circular** everywhere a user looks: name, logo, app icons, emails. Internal names in the
  code and server stay as they were.
- **Sign-up and sign-in:** visitors can read the dashboard and **3 circulars free**. After that, any click asks
  them to register. Register asks for name, email, phone, company, designation and password; next time they sign
  in with email and password. Readers stay signed in for 30 days.
- **Admin:** sign in at `/admin/login`. The admin console has a **Sign-ups** tab (everyone who registered, with
  search and a CSV download).

### What readers see on a circular
- **No hidden points.** Before, about 40% of summary points were hidden behind "N points are not shown here".
  Now every point is shown. Points confirmed against the page say "Page N · Checked"; the rest say **"Check page N"**,
  which opens the highlighted lines.
- **Fewer false failures** in the second page reading (Gemini reads the page image again and must agree with our
  text):
  - the strip read around a sentence is now wide enough (it often missed the sentence);
  - when it does miss, the whole page is read instead;
  - Bangla spelling variants (hasant, ি/ী, ু/ূ, । and .) no longer count as differences.
  Numbers, "not" words and circular numbers are still compared exactly.
- **Automatic number correction.** When both independent readings agree on a number and ours differs (for example
  ১৭৭ against ৭১৭), ours is corrected automatically, in the point and in its quote. The same number in the same
  place elsewhere in that circular is corrected too. 31 sentences were corrected on day one. Nothing here needs a
  person.
- Full review of the 10 cases behind these changes: `docs/review-2026-11-24-hidden-points.md`.

### Dashboard
- **Today / This week / This month / Read later cards:** clicking one jumps to the list and shows a chip such as
  "Since Sunday ✕" with the count. Click ✕ or the card again to show all.
- **Circular numbers for new departments:** new circulars from departments the checker did not know (BRD, FDIPP, …)
  now get their number, e.g. "BRD Circular No. 04".

### History & links (now automatic)
- **How it works:** when a circular is analysed, every other circular it mentions becomes a link (amends,
  repeals, supersedes, replaces, clarifies, implements or references). The app finds that circular in the library.
  It shows the links under "History & links" and marks older circulars as "Amended", "Replaced" or "Repealed".
- **Before:** every amends/repeals/supersedes link waited for a person, so no circular was ever marked as
  changed. Many cited circulars were not found because citations write the number differently.
- **Now, matching:** a citation that leaves out the department's section number ("ACD Circular No. 03" for
  "ACD-1 Circular No. 03/2026") or uses the old department name ("FE" for "FEPD") is matched when the date it gives
  agrees. The date also picks between two candidates. Never a guess.
- **Now, confirmation:** a change link is confirmed by the machine when the quote uses change words (also
  "replaced by", "extended", "relaxed", প্রতিস্থাপিত, বর্ধিত, শিথিল) and names the circular, exactly one older
  library circular matches, and the cited date agrees. The older circular's status changes by itself.
- **Live result:** 172 more citations matched; 68 change links confirmed (from 0); 63 circulars now show
  "Amended by" / "Replaced by" / "Repealed by" with a link to the newer circular; 172 circulars show links
  (from 66). Example: BRPD Circular No. 14/2012 shows "Amended by BRPD Circular No. 15/2024".
- **Still mentions only:** links whose quote is not yet confirmed by the page reading, whose quote has no
  change words, or whose cited circular is not in the library (very old circulars, GFET guidelines). They become
  confirmed by themselves when the page reading or the library catches up.

### Fixes along the way
- "Ask a question" no longer gives a server error when the answer service is unavailable; it lists the matching
  pages instead.
- A circular opened by a visitor no longer shows a red "sign in" error.

### Decisions
- **Summaries for new circulars (Phase 1):** run by hand on the laptop. Anthropic's consumer terms do not allow a
  scheduled, unattended Pro login for a commercial service. Phase 2 (Claude Sonnet through the API, about $10 a
  month) starts with the first paying bank.
- **Minimal human involvement:** no step should wait for a person by default.

### Known open items
- About 270 sentences where the two page readings disagree with each other stay "Check page N".
- Add a card to Spaceship before the trial ends, or the server stops.
