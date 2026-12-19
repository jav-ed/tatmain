# Release: how the app reaches readers

Readers can install the signed APK from the [latest Android release](https://github.com/jav-ed/tatmain/releases/latest). Each numbered release keeps its APK and checksum. The [development build](https://github.com/jav-ed/tatmain/releases/tag/latest-build) updates after [qualifying pushes or a manual run](build_A_Release.md#when-github-builds-the-apk). Publishing a numbered release requires the owner's approval.

This folder covers app signing, version numbers, update notices and store plans. Quran_Resources handles publication of the separate assets.

- [Channels](channels.md): GitHub Releases and the Play Store side by side: what each needs, the Play rule for a new personal account (a closed test, 12 testers, 14 days), the one signing key that lets a GitHub install and a Play install update each other, Google's coming developer verification, and where the version number lives today. Read it before the first public build or before touching signing.
- [Telling readers of an update](updates.md): why we want it, the options (the store alone, Play's in-app update, our own quiet check against GitHub's latest release, a minimum version, "what's new" after an update), what each costs and rules out, and the mix the owner chose. Read it before building any update notice.
- [Build a release](build_A_Release.md) covers automatic and manual builds, the runner on javPc, `tatmain.version`, release notes, signing checks and publishing the numbered draft. Read it before raising the version or making a release.
- [Signing key](signing.md): the release key (RSA 4096, its public fingerprint), where it lives in fnox and its two backups, the rules for handling it, and how Play takes the same key. Read it before anything that touches signing.
- [App Store](app_Store.md): the only way the iOS app reaches readers, all from Linux: the paid Apple program (individual or organisation, who shows as seller), the app record, the App Store Connect key in fnox, the upload with the toolkit's `ship.sh`, TestFlight, review, and what to watch (Xcode 27.3 is the last `.xip`, the SDK licence, the distribution key). Read it before joining the Apple program or the first iOS upload.
- [Open tasks](open_Tasks.md): what is still to decide and to build, in order.
