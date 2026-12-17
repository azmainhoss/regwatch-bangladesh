# Data safety, content rating and other declarations

Worked out from what the Android app actually does (checked 17 Dec 2026, version 1.2.0):

- **Libraries:** only AndroidX, Jetpack Compose, OkHttp and Coil. There are no analytics, crash-reporting, advertising or Firebase libraries. PostHog runs on the website only, not in the app.
- **Permissions:** internet, network state and notifications. There is no location, contacts, camera, microphone or storage permission.
- **Evidence files:** chosen by the user through Android's own file picker, one file at a time.
- **Where data goes:** to amarcircular.com only, over HTTPS.

## Data safety form (Play Console → Policy → App content → Data safety)

**Data collection and security**

| Question | Answer |
|---|---|
| Does your app collect or share any of the required user data types? | **Yes** |
| Is all of the user data collected by your app encrypted in transit? | **Yes** (HTTPS only; plain HTTP is allowed only for localhost in debug builds) |
| Which of the following methods of account creation does your app support? | **Username and password** (email and password) |
| Delete account URL | `https://amarcircular.com/privacy` (the "Deleting your data" section: email privacy@amarcircular.com with "Delete my account") |
| Do you provide a way for users to request that some or all of their data is deleted, without requiring them to delete their account? | **Yes**: the same email address handles it |

**Data types: tick these, and nothing else**

| Category → type | Collected | Shared | Optional? | Purposes |
|---|---|---|---|---|
| Personal info → **Name** | Yes | No | Optional (sign-up step 2 can be skipped) | App functionality, Account management |
| Personal info → **Email address** | Yes | No | Required | App functionality, Account management, Developer communications (daily email, which users can turn off) |
| Personal info → **Phone number** | Yes | No | Optional | Account management |
| Personal info → **Other info** (company, designation, institution type) | Yes | No | Optional | App functionality (shows what applies to you), Account management |
| Files and docs → **Files and docs** (evidence uploaded in the team workspace) | Yes | No | Optional | App functionality |
| App activity → **In-app search history** (searches and Ask questions) | Yes | No | Optional (only if the user searches or asks) | App functionality |
| App activity → **Other user-generated content** (list names, notes on duties, notes sent with an email or assignment) | Yes | No | Optional | App functionality |
| App activity → **Other actions** (circulars saved to lists, "applies to me" marks, circulars opened while signed in) | Yes | No | Optional | App functionality, Personalization |

For every type above:
- **Is this data processed ephemerally?** No.
- **Is this data collected, shared, or both?** Collected only.
- **"Shared":** answer No. Questions sent to Google Gemini to write an answer, and emails sent through Brevo, go to service providers acting on our behalf, which Play does not count as sharing.

**Do not tick:** location, contacts, financial info, health, messages (the app has no chat), photos or videos, audio, calendar, web browsing, app info and performance (there are no crash logs or diagnostics), or device or other IDs. The app keeps no advertising ID and sends no device ID; the sign-in token is stored on the phone only.

## Content rating questionnaire (IARC)

- **Category:** "All other app types"; it is not a game, and not a social or communication app.
- **Violence, sexual content, language, controlled substances, gambling, horror:** No to all.
- **Does the app allow users to interact or exchange content with other users?** Yes, but only within a user's own team workspace (assign a circular, task reviews), and by email to addresses the user types in. There is no public posting, chat or user profiles open to strangers.
- **Does the app share the user's current physical location with other users?** No.
- **Does the app allow users to purchase digital goods?** No.
- **Unrestricted internet access (a web browser)?** No. "Open on the web" and PDF links open the phone's own browser.

Expected result: rated for everyone (IARC 3+ / Everyone).

## Other App content declarations

| Declaration | Answer |
|---|---|
| Privacy policy | `https://amarcircular.com/privacy` |
| Ads | **No**, the app contains no ads |
| App access | **All or some functionality is restricted**. Give Play's reviewers a test account: create a fresh free account on amarcircular.com (for example review@amarcircular.com with its own password), and enter those details here. Do not give the owner's own account. |
| Target audience and content | **18 and over** only (bank and finance professionals); not designed for children |
| News app | **No**: it summarises regulators' published documents and is not a news publisher |
| Government apps | **No**: the app is not developed by or on behalf of a government. The listing says it is independent and not affiliated with Bangladesh Bank, BSEC or NBR. |
| Financial features | **None** of the listed financial features (no payments, loans, trading, crypto or banking services). If Console asks, choose "My app doesn't provide any financial features". |
| Health apps | No |
| Data safety | As above |
| COVID-19 contact tracing | No |
