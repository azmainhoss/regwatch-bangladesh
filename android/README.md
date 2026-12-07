# Amar Circular for Android

Native Android app (Kotlin, Jetpack Compose, Material 3) for the same API the website uses
(`https://amarcircular.com/api/v1`). Android 8.0 (API 26) and up.

## What it does

- **Home**: a header with the institution type pill (with its deadline count), Search and the alerts bell; one row of
  filter tiles (Today · This week · For you · Deadlines · More, where More opens a sheet with month, all, departments
  and topics); a quick topics row; then every circular, newest first, with its due date when it has one.
- **Circular**: a map of the circular (Gist, To do, Dates, Who, Changes, Exempt, History, Pages). Tap a node to read
  that section; swipe between sections. Every point links to the page it came from (page viewer with zoom).
- **Search** (header icon) with highlighted matches; **Ask AI** tab (answer with the circulars it used).
- **Saved**: the Read later list, shared with the website.
- **Profile**: register / sign in, "Finish your details" (when sign-up details were skipped), institution type,
  alerts, theme.
- **Alerts**: a phone notification when a new circular is published (see below).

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
