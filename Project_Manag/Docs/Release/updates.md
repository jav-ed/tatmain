# Telling readers of an update

How a reader learns that a newer version of the app is there, and how strongly we ask them to take it. **Decided (owner, 2026-12-11): the mix C + D + E below.** The Android release checks for a newer GitHub version (C). D applies only if an old build stops working. E begins with the first update.

## Feedback and releases

**First public release (2026-12-14).** The [reading preferences step](../Design/Navigation/welcome_Page.md#reading-preferences) offers **About this release** below the reciter. Readers can also open the note from **Overview → About the app → About this release**, directly below **Feedback**, from either the Home drop or its assigned swipe. **Open Feedback** dismisses the note before opening Feedback, so Back returns to the page underneath. **Close**, Back, a swipe down or a tap outside dismisses the sheet and keeps the reader’s place. It never opens automatically. Set `EARLY_RELEASE` in `feature/settings/about/news/EarlyReleaseNotice.kt` to false to retire the sheet and its rows. The GitHub release channel is independent.

The [sunrise](../../../shared/src/commonMain/kotlin/com/example/quran/feature/settings/about/news/ReleaseDawn.kt) plays once when the sheet opens. It uses the theme’s ink and ornament colors and shares the fir silhouette with Stillwater. It reserves its height from the first frame. The words, link and footer action are immediately available. With reduced motion the sun is already up. [ReleaseDawnTest](../../../shared/src/jvmTest/kotlin/com/example/quran/feature/settings/about/news/ReleaseDawnTest.kt) compares the resting frames in both Ink palettes.

**Overview → Feedback (2026-12-19)** offers five topics for private email first. The reader can copy the address directly. The version shown on the page goes into the editable subject. Only the reader sends the draft. The credit and removal topic uses the existing source request wording. If the device cannot open email, return to the notice and address. The separate GitHub section explains that posts are public before its links to bug reports, ideas, known issues and releases.

Before distributing a build with these links, put `.github/ISSUE_TEMPLATE/bug.md` and `suggestion.md` on the default branch. The [GitHub links](https://docs.github.com/en/issues/tracking-your-work-with-issues/using-issues/creating-an-issue#creating-an-issue-from-a-url-query) in `core/release/GitHubRelease.kt` select the templates by filename.

On Android, the first visit to the home screen after three days offers feedback once, when the player and the loader are quiet. The first day and whether the invitation was offered stay on this installation (`core/contact/FeedbackStore.kt`). Closing it, including with **Not now**, keeps it closed across updates. The menu stays available. A visit to the GitHub page starts only on a tap.

On a quiet Home screen the Android release checks the [latest GitHub release](https://docs.github.com/en/rest/releases/releases#get-the-latest-release) at most once per day under the download network policy. The app compares the published version with its own and offers each newer version once. An installed preview such as `0.10.0-dev.18` qualifies for the finished `0.10.0` release. The feed accepts only published three-part version tags. Debug builds skip the check. Only the version number is used. The destination is fixed in the app. No file is installed by the check. See `core/release/`.

The notice waits for a quiet Home: no page over it, no loader and no recitation loaded, even a paused one, so it never interrupts listening. After "Not now" the update stays as the first line of **Overview → About the app** ("Tatmain 0.9.1 is ready", "View the update on GitHub") until the app is updated (owner, 2026-12-18). Both use the words and the address of `feature/settings/about/news/WaitingUpdate.kt` and `releasePage` in `core/release/GitHubRelease.kt`.

**Seeing it before a release.** Debug and release-check builds never ask GitHub, so start one with a version it treats as published: `adb shell am start -n com.javedab.tatmain/com.example.quran.MainActivity --es start_route home --es update_preview 0.9.1`. The notice comes on Home and the line stands in About the app for as long as that start lasts. A plain start from the launcher shows nothing again. A published build ignores the extra, because another app could send it.

## Why at all

- **We are early.** Every version fixes and adds a lot, and a reader on an old one meets bugs we already fixed and judges the app by them.
- **An old app can stop working.** When the hosted files change their form (a new manifest, a new address), an old app may no longer download what it needs. That is the one case where we must be strict.
- **Against it:** a notice is one more thing between the reader and the Quran, a check reaches the internet, and a nag drives people away. So the notice is calm, rare and easy to put aside.

## The options

| Option | What the reader sees | Reaches | Cost | Rules out |
| --- | --- | --- | --- | --- |
| A. The store alone | Nothing from us; Play updates by itself | Play only | None | GitHub readers never hear of updates |
| B. Play's in-app update | Google's own sheet or bar ("Update available") | Play installs only | Small: Google's `app-update` library | Builds outside Play (a Google library in every build), GitHub readers |
| C. Our own quiet check | A calm line, at most once per version: "A new version of the app is ready", with a button to Play or to GitHub depending on where it came from | Both channels | Small to medium: read GitHub's latest release (public, no server of ours), at most once a day, only when online | Nothing; a setting turns it off |
| D. A minimum version | Below it, a full page that says plainly that this version can no longer fetch what it needs, and the one button | Both | Small, on top of C (a field in the release notes or a small file in the repository) | Being used for anything but a real break |
| E. "What's new" after an update | Once, after the update: a few lines of what changed | Both | Small | Long release notes |

## The chosen mix: C + D + E (owner, 2026-12-11)

- **C is the everyday way:** one calm line that can be put aside, shown once per new version, in the same quiet look as the early-version note ([open tasks](open_Tasks.md) links that task). It knows its channel from how it was built, so a Play reader is sent to Play and a GitHub reader to the APK.
- **D only for a real break,** when the hosted files change form and an old app would fail. Then the page says what is wrong in plain words, as our errors do, and never blames the reader.
- **E makes updating worth it:** after an update a few lines say what is new, and the early-version note can live in the same place ("the app is young and grows with each version").
- **Not B for now:** C already covers Play readers, and B adds a Google library for only one channel. If C proves too weak on Play, B can be added later for that build alone.
- Rule 11 holds here too: the words say the *app* is new or updated, never anything about the Quran.
