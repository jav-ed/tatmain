# Setup: iOS

**Status: written, never built.** The Xcode project in `iosApp/` came from JetBrains' KMP-App-Template and was adjusted (Koin removed, no app icon image, placeholder bundle id). `javPc` runs Linux, and Kotlin/Native cannot build iOS targets there, so nothing here was compiled. The first real build waits for a Mac, inshallah.

## What a Mac needs

- macOS with Xcode. Open Xcode once before the first Kotlin build and again after every Xcode update. JetBrains' compatibility table pairs Kotlin 2.4.20 and 2.4.21 with Xcode 26.4, see the KMP tooling learnings page of the `app-skills` skill for the dated source.
- JDK 21 for Gradle, same as in [Required tools](required_Tools.md).

## How the pieces fit

- `shared/` builds a static framework named `Shared` for `iosArm64` and `iosSimulatorArm64`.
- `iosApp/iosApp.xcodeproj` has a build phase that runs `./gradlew :shared:embedAndSignAppleFrameworkForXcode` from the repo root, so Xcode builds the Kotlin part itself.
- `iosApp/iosApp/ContentView.swift` imports `Shared` and shows the Compose screen through `MainViewControllerKt.MainViewController()`.
- `iosApp/Configuration/Config.xcconfig` holds `TEAM_ID` (empty, stays empty in git), `BUNDLE_ID` (`com.javedab.tatmain`, the same id as the Android app, see [Android setup](android_Setup.md#the-application-id)) and `APP_NAME`. A personal override goes into the gitignored `Config.local.xcconfig`.
- Deployment target is iOS 15.3, the same as the template.

## First build on a Mac

1. Clone the repo, create `local.properties` only if you also want the Android side.
2. Open `iosApp/iosApp.xcodeproj` in Xcode, set your team under Signing, pick a simulator and run.
3. Write what broke into [Open issues](../../Live_Working/open_Issues.md) and fix this page.
