# Release tasks in order

GitHub comes first. The Play test can run alongside it when the testers are available. Both channels use the same signing key ([channels](channels.md)).

## Android release checks

Use the [release checklist](build_A_Release.md#publishing-a-draft) for each numbered version. Run the lightweight checks first. Keep the existing phone installation and its data.

- Check the [player bar, Aa, notes and reading actions](../../Live_Working/Owner_Checks/on_The_Phone.md) on a phone.
- When the first-run experience, storage or delivery changes, check playback, offline reopening and stored choices in a disposable install.
- Review [launch commitments](../../Live_Working/open_Issues.md#before-the-public-launch) and the people waiting for the link (Quran_Resources, `Project_Manag/Docs/External/Communication/our_Word.md`) with the owner.

## Alongside or after GitHub

- **Website.** Review the website against [the feature summary](../Descr/Features/at_A_Glance.md) in a separate run after the app launches.

- **Developer verification.** The owner enters his own identity in Play Console and registers the package with the signing key fingerprint. See [developer verification](channels.md#developer-verification).
- **Play.** Recruit the 12 testers for the closed test and prepare the AAB. GitHub does not depend on filling those places.
- **First update.** Check the notice with the first published version, add the short account of changes (E) and keep the minimum version gate (D) for an actual incompatibility. See [updates](updates.md).
- **App Store.** After the app has run on the iPhone: the owner chooses individual or organisation and joins the Apple program, then the app record, the key in fnox, a first TestFlight upload. See [App Store](app_Store.md).
- **Outreach and automation.** Use the [numbered release](https://github.com/jav-ed/tatmain/releases/latest) for [outreach](../Outreach/linker_Outreach.md). Use the [development build](build_A_Release.md#when-github-builds-the-apk) for testing.
