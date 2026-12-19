# Reply to Google Play: Misleading Claims (government information)

**What happened:** Google rejected the app on 19 Dec 2026 for a "Broken or Inaccessible Source Link".

**What was fixed (version 1.2.2, versionCode 6):**
- The full description now opens with the disclaimer and the three official source links.
- The app has a new "About and sources" screen (Profile → About and sources) with the same disclaimer and links.
- Every circular now shows a source card: the regulator's name, "Official source" (the document's own page on the
  regulator's website), "Original PDF", and "Independent app, not a government app".
- The first-run screen carries the disclaimer.

**Where to paste the note below:**
1. Play Console → Test and release → Production (or the track that was rejected) → upload `AmarCircular-1.2.2.aab`.
2. Grow users → Main store listing: paste the new full description from `listing.md`.
3. Policy and programs → Policy status → the Misleading Claims issue: open it. If Console offers a box to describe
   the changes, paste the note. Otherwise use Send changes for review on the new release, and add the note under
   Publishing overview → Notes for reviewers, if shown.

**Reviewer test account (App access):** give a working test account for amarcircular.com (not the owner's own), so
the reviewer can open every screen, including the original PDFs.

---

## Note for the reviewer (paste as is)

```
Thank you for the review. Amar Circular is an independent app and is not affiliated with any government. We have made these changes in version 1.2.2:

1. Disclaimer: the first lines of the store description now say "Amar Circular is an independent app. It is not a government app and does not represent Bangladesh Bank, BSEC, NBR or any government body." The same statement is in the app on the first screen, on every circular, and on the "About and sources" screen (Profile > About and sources).

2. Official sources: the description lists the official source of all government information in the app:
- Bangladesh Bank circulars: https://www.bb.org.bd/en/index.php/mediaroom/circular
- Bangladesh Securities and Exchange Commission: https://www.sec.gov.bd/act-rules-and-regulations
- National Board of Revenue: https://nbr.gov.bd/regulations/sros/income-tax-sros/eng
In the app, every circular shows its regulator and an "Official source" link to that document on the regulator's website.

3. About the Bangladesh Bank link: bb.org.bd is the official website of Bangladesh Bank, the central bank of Bangladesh. It works, but it first shows an image security check (type the characters shown) to visitors it does not recognise, including many visitors outside Bangladesh. After the check, the circular list opens. To let anyone verify a circular, every circular in the app also has an "Original PDF" link that opens the exact official PDF from our server. For example, Bangladesh Bank FEPD-2 Circular No. 14 (15 Dec 2026):
- Official: https://www.bb.org.bd/mediaroom/circulars/fepd-2/dec152026fepd-214e.pdf
- The same PDF from our server: https://amarcircular.com/api/v1/documents/267e8c8a-2f55-4ddf-8d6e-a0e8d76e007c/pdf

The BSEC and NBR links open directly.
```
