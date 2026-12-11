# Investigation: tools for end-to-end UI tests (Maestro and the others)

*Asked by the owner on 2026-10-21: should we look at Maestro (`mobile-dev-inc/maestro`), what is it good for, when would it help, and are there better options? Checked with `gh`, the official Android documentation (`android docs`) and a web search. The web comparisons are mostly written by vendors (one of them is Maestro's own blog and gets its licence wrong), so the facts below come from GitHub and the official pages.*

**Verdict: shelve, with triggers.** We do not need a new tool today. What it would add is a repeatable walk through the app on a real device, and our layers already cover most of the risk while the screens still change every week. When the triggers below arrive, the first to try is Maestro for plain flows and UI Automator for what touches the phone's own screens. Using both is a real possibility (Maestro for the smoke flows, UI Automator for system dialogs, notifications and the speed measurements); the owner agreed on 2026-10-21 to do the deeper research then and not now.

## What we have today

| Layer | What it covers | What it cannot see |
| --- | --- | --- |
| Flow tests on the JVM (`runSkikoComposeUiTest`, about 160 test files, the whole app headless) | Logic and every screen flow, with fakes for the player, the clock and the place | The real phone: system dialogs, notifications, Back gesture, rotation, process death, the release build |
| The offscreen driver | Pictures of any screen, theme and size, no window | The same as above, and the real system bars and keyboard |
| `device.py` and the `android` CLI on the emulator or phone | Taps by text, typing, swipes, annotated screenshots, `dumpsys` | Nothing is repeated for us: each check is typed again, with no assertions or waiting |
| The owner's own eyes on the phone | Everything, once | Not repeatable |

## Maestro, as read on 2026-10-21

- **What it is.** YAML flows (`launchApp`, `tapOn`, `assertVisible`, `takeScreenshot`) that drive the app from outside through the accessibility layer, on Android, iOS simulators and web. Built-in waiting and retries. Commands for permissions, clearing app state, dark mode, airplane mode, orientation, location, the Back key and screenshot comparison. A visual inspector, Maestro Studio, is free but closed source. Maestro Cloud is the paid device farm.
- **Health.** `mobile-dev-inc/maestro`, Apache-2.0, 16,161 stars, created 2022, pushed 2026-10-19, release 2.11.0 on 2026-09-29 (monthly releases), 336 open issues.
- **Compose.** It finds elements by visible text, content description or resource id and needs no test code in the app. Compose Multiplatform on iOS had accessibility-tree problems that were fixed upstream in Compose Multiplatform 1.8 (issue closed). iOS runs only on a Mac, and not on a physical iPhone.
- **Costs and snags.** About 315 MB to download (`maestro.zip`), Java 17 or newer, the CLI sends usage analytics unless `MAESTRO_CLI_NO_ANALYTICS=1` is set, and an open issue (#3694) reports each Android tap taking about 2.5 seconds. Flows hold the screen texts, so every wording change or translation touches them.
- **It cannot open the notification shade.** Open feature requests #2666 (open the notification shade) and #832 (simulate a notification). The call to prayer is exactly that kind of check. `adb shell cmd statusbar expand-notifications` plus `device.py texts` does it today.

## The options

| Option | Fit for us |
| --- | --- |
| Maestro | The easiest way to turn "walk the main paths on the phone" into a file anyone can read and run, on Android now and iOS later. Weakest on system screens. |
| UI Automator 2.4 (Google, Kotlin DSL) | Tests from outside the app's process, so it can test the minified release build and system screens: it has a watcher for permission dialogs and can open the notification shade. Lives in the Gradle build as an `androidTest` module, Android only, code to maintain. The better fit for the call to prayer. |
| Compose and Espresso tests on the device | In-process and fast, but cannot see system dialogs, and we already run the same flows on the JVM. No. |
| Appium | Broadest and heaviest: a server, drivers, a second language. No. |
| [Argent](argent.md) | Investigated 2026-10-08: shelved for Android, adopt when a Mac arrives. |
| Roborazzi (Robolectric) or Paparazzi | A different question: golden pictures that catch an unintended visual change. Paparazzi fails on Compose Multiplatform resources, Roborazzi is the candidate. Not investigated further here. |
| Cloud device farms (Firebase Test Lab, Maestro Cloud, BrowserStack) | Many real phones at release time. Paid, and the app is uploaded to a third party. Only for a release check. |

## Why not now, and when it becomes useful

Not now: the screens change often (every flow would break and be rewritten), there is no CI, no release, no iOS build, and the JVM flow tests cover the logic.

Revisit when one of these is true:

1. **A first store release is near.** Write three to five smoke flows (fresh install and first run, open and read, settings, the prayer page, the call permission walk) and run them on the release build. That is the moment a repeatable check pays for itself, and the trial should compare Maestro and UI Automator on those same flows, half a day each.
2. **A bug that only a phone shows slips through twice** (a minified build, a system dialog, a notification that never came).
3. **An iOS build exists.** One flow syntax for both phones (Maestro) or Argent, decided then.
4. **Continuous integration exists.** Flows then run on every change on an emulator.

The 30-minute trial of one flow is off: the owner said on 2026-11-01 that we do not need Maestro. The triggers above stay as the moments to think about it again.

## Sources

- [Maestro on GitHub](https://github.com/mobile-dev-inc/maestro): the facts above, read with `gh` on 2026-10-21. Compose targeting and the command list: [docs.maestro.dev](https://docs.maestro.dev/platform-support/android-jetpack-compose).
- [Write automated tests with UI Automator](https://developer.android.com/training/testing/other-components/ui-automator): outside-the-process testing, the permission dialog watcher.
- [Testing Compose Multiplatform UI](https://jetbrains.com/help/kotlin-multiplatform-dev/compose-test.html): the test API we already use.
