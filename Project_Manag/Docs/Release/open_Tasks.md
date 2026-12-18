# Release tasks in order

GitHub comes first. The Play test can run alongside it when the testers are available. Both channels use the same signing key ([channels](channels.md)).

## Before publishing 0.9.0

1. **Check the app on a phone.** Cover the [player bar, Aa, notes and reading actions](../../Live_Working/Owner_Checks/on_The_Phone.md) with the new package. Preserve the existing test installation and its data.
2. **Confirm distribution permissions.** Match the files actually shipped to the Quran_Resources permission register and [review the bundled language files](../../Live_Working/Owner_Checks/to_Decide.md). Check the first-start files and the permissions for each language and font. Keep the local-only duas out of the signed APK.
3. **Confirm public access.** Follow the [hosting handoff](../Setup/asset_Hosting.md) for removal and retention (every hosted file is public since 2026-12-18). Review the [launch commitments](../../Live_Working/open_Issues.md#before-the-public-launch) and check the release notes against [the feature summary](../Descr/Features/at_A_Glance.md).
4. **Replace the obsolete draft with the owner's approval.** The current draft uses the old package. Push the reviewed commit, retire the obsolete draft and [build a new draft](build_A_Release.md). Verify the signature, checksum and package `com.javedab.tatmain`.
5. **Try the signed APK on a clean installation.** Verify first start, Arabic (Quran), fonts, playback, offline reopening and stored choices. Check that the existing test app is untouched. Publish only with the owner's approval.

## Alongside or after GitHub

- **Website.** Review the website against [the feature summary](../Descr/Features/at_A_Glance.md) in a separate run after the app launches.

- **Developer verification.** The owner enters his own identity in Play Console and registers the package with the signing key fingerprint. See [developer verification](channels.md#developer-verification).
- **Play.** Recruit the 12 testers for the closed test and prepare the AAB. GitHub does not depend on filling those places.
- **First update.** Check the notice with the first published version, add the short account of changes (E) and keep the minimum version gate (D) for an actual incompatibility. See [updates](updates.md).
- **App Store.** After the app has run on the iPhone: the owner chooses individual or organisation and joins the Apple program, then the app record, the key in fnox, a first TestFlight upload. See [App Store](app_Store.md).
- **Outreach and automation.** Follow the [outreach plan](../Outreach/linker_Outreach.md) once the release is available. Every push already builds the APK into the public pre-release "Latest build" ([Build a release](build_A_Release.md)).
