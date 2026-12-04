# Amar Circular for Android

Native Android app (Kotlin, Jetpack Compose, Material 3) for the same API the website uses
(`https://amarcircular.com/api/v1`). Android 8.0 (API 26) and up.

## What it does

- **Home**: every circular, newest first, with All / Today / Week / Month and department chips (icons). Signed-in
  readers with an institution type also get a **For you** chip (blue star).
- **Circular**: a map of the circular (Gist, To do, Dates, Who, Changes, Exempt, History, Pages). Tap a node to read
  that section; swipe between sections. Every point links to the page it came from (page viewer with zoom).
- **Search** with highlighted matches; **Ask** (AI answer with the circulars it used).
- **Saved**: the Read later list, shared with the website.
- **Me**: sign in / create account, institution type, alerts, theme.
- **Alerts**: a phone notification when a new circular is published (see below).

## Build

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@21
./gradlew assembleRelease          # app/build/outputs/apk/release/app-release.apk
adb install -r app/build/outputs/apk/release/app-release.apk
```

`-PapiBase=http://localhost:8000/api/v1` points a build at a local backend (use `adb reverse tcp:8000 tcp:8000`).
Cleartext is only allowed for localhost.

The release build is signed with the debug key for now. Before Google Play: create a release keystore, keep it
out of git (`*.jks` and `keystore.properties` are ignored) and add a `signingConfigs.release` that reads it.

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
