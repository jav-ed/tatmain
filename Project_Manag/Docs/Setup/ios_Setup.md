# Setup: iOS

**The app has not yet run on iOS.** On Linux, Gradle compiles all our iOS Kotlin (below); the link into a framework, the app and the iPhone install go through omarchy-apple-dev.

Without a Mac, the Mac steps can run on Linux or in the cloud: [iOS from Linux](../Investigation/Tooling/ios_From_Linux.md).

## What a Mac needs

- macOS with Xcode. Open Xcode once before the first Kotlin build and again after every Xcode update. JetBrains' compatibility table pairs Kotlin 2.4.20 and 2.4.21 with Xcode 26.4, see the KMP tooling learnings page of the `app-skills` skill for the dated source.
- JDK 21 for Gradle, same as in [Required tools](required_Tools.md).

## How the pieces fit

- `shared/` builds a static framework named `Shared` for `iosArm64` and `iosSimulatorArm64`.
- `iosApp/iosApp.xcodeproj` has a build phase that runs `./gradlew :shared:embedAndSignAppleFrameworkForXcode` from the repo root, so Xcode builds the Kotlin part itself.
- `iosApp/iosApp/ContentView.swift` imports `Shared` and shows the Compose screen through `MainViewControllerKt.MainViewController()`.
- `iosApp/Configuration/Config.xcconfig` holds `TEAM_ID` (empty, stays empty in git), `BUNDLE_ID` (`com.javedab.tatmain`, the same id as the Android app, see [Android setup](android_Setup.md#the-application-id)) and `APP_NAME`. A personal override goes into the gitignored `Config.local.xcconfig`.
- Deployment target is iOS 15.3, the same as the template.

## Compiling the iOS Kotlin on Linux

Gradle compiles all of `shared/` for iOS on Linux (not the link into a framework). Run it after changing shared or iOS code, since the Android build does not see what only fails on iOS:

```bash
uv run .agents/skills/app-skills/Code/Build/bounded_gradle.py :shared:compileKotlinIosArm64 -Pkotlin.native.enableKlibsCrossCompilation=true
```

What compiles on Android and fails here (2026-12-17):

- `@Volatile` needs `import kotlin.concurrent.Volatile`; `Dispatchers.IO` needs `import kotlinx.coroutines.IO`.
- `.use { }` on an Okio source or sink needs `import okio.use` (on Android it is Java's `Closeable`).
- Java-only collection calls such as `toSortedMap()`; sort the entries instead.
- An Objective-C method from a category (`AVAudioSession.setActive`, `AVPlayerItem.forwardPlaybackEndTime`, `UIViewController.popoverPresentationController`) is a Kotlin extension and needs its own `platform.*` import; a plain class method (`AVQueuePlayer.removeAllItems`) needs none. To look up a name: `klib dump-metadata-signatures` on the library in `~/.konan/kotlin-native-prebuilt-linux-x86_64-<version>/klib/platform/ios_arm64/`.
- `PlatformServices.systemReducesMotion` is a `@Composable` lambda, so pass `{ systemReducesMotion() }`, not a function reference.

## Checking the app icon

The [app icon choice](../Investigation/Ui_Assets/app_Icon_Choice.md) uses the AppIcon and Classic asset sets. Check that the generated app bundle declares both icons, that the picker reflects the active choice after returning to the app, and that restoring Water drop selects the primary icon.

For an isolated type check on Linux with the Kotlin/Native distribution installed, run the following from the repository root with its `bin` on PATH. The adapter uses only the platform and standard library. The check cannot validate the generated asset catalog or UIKit's notification.

```bash
mkdir -p Scratch/Checks
for target in ios_arm64 ios_simulator_arm64; do
    kotlinc-native -target "$target" -produce library \
        shared/src/commonMain/kotlin/com/example/quran/core/settings/AppIcons.kt \
        shared/src/iosMain/kotlin/com/example/quran/IosAppIcons.kt \
        -o "Scratch/Checks/icons-$target"
done
```

## First build on a Mac

1. Clone the repo, create `local.properties` only if you also want the Android side.
2. Open `iosApp/iosApp.xcodeproj` in Xcode, set your team under Signing, pick a simulator and run.
3. Write what broke into [Open issues](../../Live_Working/open_Issues.md) and fix this page.
