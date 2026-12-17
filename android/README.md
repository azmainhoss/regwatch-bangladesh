# Amar Circular for Android

Native Android app (Kotlin, Jetpack Compose, Material 3) for the same API the website uses
(`https://amarcircular.com/api/v1`). Android 8.0 (API 26) and up.

## What it does

Version 1.2.0 (17 Dec 2026) brings the website's features to the phone.

- **Home**:
  - A header with the institution type pill and its deadline count ("18 due"), Search, What's new (red dot until read) and the alerts bell. The bell opens the alerts inbox when signed in.
  - A regulator row: All · Bangladesh Bank · BSEC · NBR, with counts.
  - Filter tiles: Today · This week · For you · Deadlines · More. More opens a sheet with month, all, departments, topics and Guides.
  - Then every circular, newest first. BSEC and NBR rows carry their regulator tag, in the website's colours.
- **Circular**:
  - A map of the circular: Gist, To do, Dates, Who, Changes, Exempt, History, Pages. Tap a part to read it, and swipe between parts. Every point links to the page it came from.
  - The ⋮ menu has Add to list, Email, Assign to team, Add to register, Compare, Original PDF and Open on the web.
  - Newer / Older buttons step through the list the circular was opened from.
- **History**: in force by, now in force, the yearly series (previous / next year), what this circular amends, replaces or repeals, what changed or cited it, and the timeline.
- **Compare**: two versions word by word (changes only, or the whole text). It offers the circulars this one replaces or amends, its earlier version, or any circular found by search.
- **Search**: highlighted matches, with filters for regulator or department, date, type, status and sort order.
- **Amar Circular AI (Beta)** tab: the matching page lines show at once while the answer is written, then the answer with the circulars it used.
- **Lists**: Read later, Favourites and your own lists (new, rename, delete), shared with the website. Assigned shows circulars sent to you or by you, which you can mark done.
- **Team workspace** (Profile, or a Team tab for members):
  - Registers, duties, tasks and evidence upload.
  - Sign-off, a report, the audit log, and team members and departments.
  - With no workspace yet, a screen to create one.
- **Alerts inbox and Email settings**:
  - The daily summary, right away or off, per alert group, plus the master switch for all email.
  - Which regulators you follow, a departments filter, keywords, and topics marked not for me.
- **What's new**: the website's news items. A popup shows at most once per app session and never on the first launch.
- **Invite colleagues**: WhatsApp, email, other apps or copy the link (`utm_source=invite`).
- **Guides**: the website's guides, rebuilt in the app. Circular links in a guide open in the app.
- **Profile**: register / sign in, "Finish your details", institution type, Team workspace, Email settings, Invite colleagues, phone alerts, theme, What's new and Guides.
- **Alerts**: a phone notification when a new circular is published (see below).

Google Play: everything for the listing (App Bundle notes, texts, icon, feature graphic, screenshots, Data safety and
content rating answers, and the clicks left for the owner) is in `play-store/`.

## Reading without an account

Same rule as the website (`frontend/services/freeViews.ts`); in the app it lives in `ui/AppModel.kt` (`FREE_LIMIT`,
`canRead`) and the count is kept in the app's prefs (`free_views_v1`).

- 2 circulars open in full. Each circular is counted once; opening it again is free. The circular shows how many
  free ones are left.
- The 3rd shows the Register wall (Register, Sign in, back to the list). Back never goes into the circular.
- Need an account from the start: Ask, the mind map (visitors get a plain list of the parts), the full requirements
  (headings only), key dates, source pages, the PDF, Read later and "Applies to me".
- Lists (Home, Search, filters) are free and never counted. Signed-in readers are never metered.
- Sign-up step 1 is email and password; step 2 (name, phone, company, designation) can be skipped.

## Build

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@21
./gradlew assembleRelease          # app/build/outputs/apk/release/app-release.apk
adb install -r app/build/outputs/apk/release/app-release.apk
```

`-PapiBase=http://localhost:8000/api/v1` points a build at a local backend (use `adb reverse tcp:8000 tcp:8000`).
Cleartext is only allowed for localhost.

Release builds are signed with the Amar Circular release key when `android/keystore.properties` exists (never
committed; `*.jks` and `keystore.properties` are ignored). It names the keystore, kept outside the repo in
`../android-signing/` with a copy of the properties file. Back both up: an app signed with a different key can
not update this one. Without the file, release builds fall back to the debug key (local testing only).

Release key SHA-256: `E0:5C:D7:0F:C1:C1:9E:F2:7E:9D:FD:E9:14:28:3F:AF:98:C9:A7:7D:8F:91:20:7A:4C:37:90:81:76:EC:AF:2A`
(also in `frontend/public/.well-known/assetlinks.json`). If the app goes on Google Play with Play App Signing, add
Play's key fingerprint there too.

## How alerts work

WorkManager checks `/feed` every 30 minutes when online. The first check only remembers the newest circular. Later
checks post one notification per new circular, grouped as "N new circulars"; tapping one opens it
(`amarcircular://circular/<id>`). With "Only what applies to me" on (signed in), only For you circulars alert.
In debug builds, "Send a test alert" on the Me tab shows the newest circular.

Debug builds can replay the last N circulars as new:

```bash
adb shell am start -n com.amarcircular.app/.MainActivity --ei rewind 3
```

Later: real push (Firebase Cloud Messaging from the backend) would make alerts instant instead of up to 30 minutes.
