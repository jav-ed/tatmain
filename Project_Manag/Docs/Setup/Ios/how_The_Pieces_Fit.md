# iOS: how the pieces fit

*How the Xcode project, the Kotlin framework and the generated xtool package of the Linux build belong together, which values live where, and what to check on a device. How to build is in the [iOS linker](linker_Ios.md).*

## The pieces

- `shared/` declares a framework named `Shared` for `iosArm64` and `iosSimulatorArm64` (`shared/build.gradle.kts`). On a Mac it is static; the Linux build links it dynamic, because a static Compose framework carries some Skia objects twice and SwiftPM's `-all_load` then fails on duplicate symbols.
- `iosApp/iosApp.xcodeproj` is the one source of the app's iOS settings. On a Mac its build phase runs `./gradlew :shared:embedAndSignAppleFrameworkForXcode`, so Xcode builds the Kotlin part itself.
- `iosApp/iosApp/ContentView.swift` imports `Shared` and shows the Compose screen through `MainViewControllerKt.MainViewController()`; `shared/src/iosMain/.../MainViewController.kt` builds it.
- `iosApp/Configuration/Config.xcconfig` holds `TEAM_ID` (empty, stays empty in git), `BUNDLE_ID` (`com.javedab.tatmain`, the same id as the Android app, see [Android setup](../android_Setup.md#the-application-id)) and `APP_NAME`. A personal override goes into the gitignored `Config.local.xcconfig`.
- `iosApp/iosApp/Info.plist` must keep `CADisableMinimumFrameDurationOnPhone`: Compose checks it at launch and stops the app without it.
- Deployment target is iOS 15.3, the same as the template.

## The Linux build

`ios_app.py build` (the `app-skills` skill) generates an xtool package from the Xcode project into `Scratch/Ios_Xtool/`: `Package.swift` with `Shared.xcframework` as a binary target, `xtool.yml` with the bundle id, `xtool.env` saying where the Gradle build is. It is never edited by hand and never committed: a change to the app's iOS settings goes into the Xcode project, and the next build carries it. The values the script reads are `[ios]` in `app_skills.toml`. The built app is `Scratch/Ios_Xtool/xtool/iosApp.app`.

## On a Mac instead

Open `iosApp/iosApp.xcodeproj` in Xcode, set the team under Signing, pick a simulator or the phone and run. Kotlin 2.4.21 pairs with Xcode 26.4 or later (the KMP tooling learnings of the `app-skills` skill keep the dated source).

## Checking on a device

- **The app icon** ([app icon choice](../../Investigation/Ui_Assets/app_Icon_Choice.md)) uses the AppIcon and Classic asset sets. Check that the app declares both icons, that the picker shows the active choice after returning to the app, and that restoring Water drop selects the primary icon. The Linux `actool` skips the empty `AccentColor` colour set with a warning.
- **Code written without a compiler:** the iOS adapters (audio engine, share sheet, place, screen-on, reduce motion) compiled first on 2026-12-17. The app itself runs on an iPhone since 2026-12-24, but these adapters have not been checked there. Their comments still say "Unbuilt": treat each as unproven until it was used on the phone.
