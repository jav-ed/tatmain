# Channels: GitHub Releases and the Play Store

The two ways the app is to reach readers (owner, 2026-12-11), what each needs, and the facts that decide how they fit together. **Order (owner, 2026-12-11): GitHub first; the Play closed test starts at the same time and Play follows once its 14 days and Google's review are through.** Checked on the web on 2026-12-11; links at the end.

## GitHub Releases

- A release of the public repository carries the signed APK (and its SHA-256 beside it), with short notes of what changed. Anyone can install it; Android asks the reader to allow installs from the browser or file app once.
- GitHub keeps no install count we can use and does not update the app by itself. A reader on this channel learns of a new version only from the app itself ([updates](updates.md)) or from a tool that watches releases, such as Obtainium.
- The public repository does not exist yet: it is a gate in [open issues](../../Live_Working/open_Issues.md) (a new repository instead of the old one, the private details taken out first).

## Play Store

- **A new personal developer account cannot publish to production at once.** It first runs a closed test with at least 12 testers who stay opted in for the 14 days before it applies for production access. An open test does not count. An organization account does not have this rule. So the first Play release is about three weeks of lead time, and we need 12 real testers (family, friends, the people we have written to).
- Play installs and updates the app by itself where the phone allows auto-updates; most readers on Play are on the newest version within days without anything from us.
- An app bundle (AAB) is uploaded, not the APK; Play builds the APKs for each phone.

## One signing key for both

- Android updates an app only from an APK signed with the same key. With Play App Signing Google signs what Play delivers. If Google generates that key, a reader who installed from GitHub cannot update from Play (and the other way round) without uninstalling, and loses the app's data.
- Play App Signing lets us upload our own existing key instead (an RSA key of 2048 bits or more, uploaded with Google's PEPK tool). Then GitHub's APK and Play's install carry the same signature and update each other. Google recommends a separate upload key beside it.
- **So:** we make the app signing key ourselves before the first public build, keep it in our secrets (the `secrets` skill), give Google a copy when the app is created in the Play Console, and sign the GitHub APK with it. Decided by the owner on 2026-12-11; the steps are in [open tasks](open_Tasks.md).

## Developer verification

Google is rolling out developer verification: apps on certified Android phones must come from a verified developer whose package name is registered. It started on 2026-09-30 in Brazil, Indonesia, Singapore and Thailand; the rest of the world follows in 2027. An unregistered app still installs through adb or an extra "advanced flow", which most readers will not get through, so the GitHub channel needs it too. The owner is willing (2026-12-11).

- **What it asks of a person:** legal name and contact details, a government photo ID and a proof of address, depending on the country. The owner enters these himself in Google's console; an agent never handles them.
- **What it asks of the app:** the package name (`com.javedab.tatmain`) and the SHA-256 fingerprint of the signing key, so the key must exist first.
- **One account for both channels:** the Play Console can register apps that are spread outside Play too, so one personal Play account (with its identity check) covers GitHub and Play. The separate Android Developer Console is only for those who never use Play.
- **What it gives us:** GitHub readers can install without the extra flow after 2027, and our app id is tied to our key, so a copy signed by someone else cannot pass as ours on those phones. It does not lift the 12-tester rule.
- **Order:** switch to the real app id, then the signing key, then the Play account with the identity check, then registering the package.

## Where the version lives today

`androidApp/build.gradle.kts`: `applicationId = "com.example.quran"` (a placeholder; the real id is `com.javedab.tatmain`, owner 2026-12-11, switched with the release preparation: [app name](../Brand/app_Name.md)), `versionCode = 1`, `versionName = "1.0"`. The `release` build type has no signing on purpose (the owner's key); `releaseCheck` is the same shrunk build signed with the debug key, only for our own phones. Every public release raises `versionCode` by one; the update check compares that number, never the name.

## Sources

- Google Play, app testing requirements for new personal accounts: https://support.google.com/googleplay/android-developer/answer/14151465
- Play App Signing (own key, upload key, other stores): https://support.google.com/googleplay/android-developer/answer/9842756 and https://developer.android.com/studio/publish/app-signing
- Android developer verification: https://developer.android.com/developer-verification/guides, its FAQ https://developer.android.com/developer-verification/guides/faq, documents by country https://support.google.com/android-developer-console/answer/16501669, registering in the Play Console https://developer.android.com/developer-verification/guides/google-play-console
