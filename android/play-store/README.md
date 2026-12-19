# Putting Amar Circular on Google Play

Everything the listing needs is in this folder. The steps below are the ones only the owner can do, because they
need the owner's Google account and the one-time $25 developer fee.

| File | What it is |
|---|---|
| `AmarCircular-1.2.2.aab` (in `../dist/`, not in git) | The signed App Bundle to upload (version 1.2.2, code 6) |
| `review-note.md` | After the 19 Dec rejection (government information): what changed and the note to paste for Google's reviewer |
| `listing.md` | App name, short and full description, category, release notes |
| `data-safety-and-rating.md` | Answers for Data safety, content rating and the other declarations |
| `icon-512.png` | Store icon, 512 × 512 |
| `feature-graphic-1024x500.png` | Feature graphic |
| `screenshots/` | Eight 1080 × 1920 images, each with the phone in the centre: the Bangladesh Bank / BSEC / NBR Venn over the app, six screens where one part lifts off the screen enlarged, and the team features |

Facts checked for the build:
- Package name: `com.amarcircular.app`. It cannot be changed after the first upload.
- Target SDK 36 and minimum SDK 26 (Android 8.0). Play's current rule is target SDK 35 or higher, so this meets it.
- The bundle is signed with the Amar Circular release key (`android-signing/amarcircular-release.jks`), SHA-256
  `E0:5C:D7:0F:C1:C1:9E:F2:7E:9D:FD:E9:14:28:3F:AF:98:C9:A7:7D:8F:91:20:7A:4C:37:90:81:76:EC:AF:2A`.

## What to click in Play Console

1. **Create the developer account.** Go to https://play.google.com/console, sign in with the Google account that
   should own the app, choose **Organization** (or Personal), pay the **$25** fee, and finish identity verification.
   Verification needs an ID and, for an organization, a D-U-N-S number; Google can take a few days.
   - New *personal* accounts must run a closed test with at least 12 testers for 14 days before they can publish to
     everyone. *Organization* accounts skip this, so register as an organization if Amar Circular has a trade licence.
2. **Create app**: app name `Amar Circular`, default language English (United States), **App**, **Free**, then tick
   the two declarations and click **Create app**.
3. **App signing.** Go to **Test and release → Setup → App integrity → App signing**. Choose **Use a different key →
   Export and upload a key from Java keystore**. Play shows a PEPK command. Send it to me and I'll run it against the
   release key, so you never handle the password; then upload the encrypted file it makes.
   - This keeps the key everyone's phone already trusts. People who installed the APK from GitHub can then update
     from Play without uninstalling.
   - If you would rather let Google create a new key, choose **Let Google manage and protect your app signing key**
     instead. In that case, existing APK users must uninstall once before installing from Play, and I'll add Play's
     key to `frontend/public/.well-known/assetlinks.json`.
4. **Policy → App content**: fill in each section from `data-safety-and-rating.md`, in this order:
   1. Privacy policy
   2. App access (create a reviewer test account first)
   3. Ads
   4. Content rating
   5. Target audience
   6. News app
   7. Data safety
   8. Government apps
   9. Financial features
5. **Grow users → Store presence → Main store listing**: paste the texts from `listing.md`, then upload `icon-512.png`,
   `feature-graphic-1024x500.png` and the screenshots in `screenshots/`. Set the category and contact details in
   **Store settings**.
6. **Test and release → Production → Create new release**. Upload `AmarCircular-1.2.2.aab`, paste the release
   notes from `listing.md` and click **Next**. Fix anything it flags (I can help), then click **Save** and **Send for
   review**. On a personal account, do this under **Closed testing** first, as in step 1.
7. **Countries:** under **Production → Countries/regions**, add Bangladesh (and any others you want).

Google's first review usually takes 1 to 7 days. Later updates need only a new `.aab` with a higher version code. I
build it with `./gradlew bundleRelease` after raising `versionCode` in `app/build.gradle.kts`.
