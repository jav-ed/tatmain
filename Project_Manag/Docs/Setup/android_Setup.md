# Setup: Run the Android Demo

How to build the app and see it on a phone or an emulator. Proven on `javPc` on 2026-10-08: the debug APK builds in about 4.5 minutes on a cold cache and showed the word "Quran" centered in the first scaffold (the app now opens on the surah list), on a Samsung SM-S926B (Android 16) and on the Pixel_8a emulator (Android 14). Tools needed first: [Required tools](required_Tools.md).

## 1. Tell Gradle where the SDK is

Create `local.properties` at the repo root (it is gitignored):

```properties
sdk.dir=/home/jav/Progs/Android
```

Use your own SDK path. On `javPc` it is the one above.

## 2. Build

```bash
JAVA_HOME=/home/jav/Progs/android-studio/jbr ./gradlew :androidApp:assembleDebug
```

The APK lands in `androidApp/build/outputs/apk/debug/androidApp-debug.apk`. Replace `JAVA_HOME` with your own JDK 21.

**A build for a test phone that downloads the hosted files (2026-10-30):** the address of our asset service is written into the app at build time, and a plain build uses the loopback test address (`https://127.0.0.1:18470`), where nothing answers on a phone. `compile.py --apk --origin https://tatmain.javedab.com` builds the debug APK for the live preview instead (it passes `-Pquran.assets.fontBaseUrl`; the origin is read back from the APK's `files/reciters/origin.txt`). The preview is behind the shared password ([object access](../Design/Navigation/downloads_Center.md)); a debug and a `releaseCheck` build carry the row **Downloads, For testers, Test access** where the owner types it once on the phone, a release build has neither the row nor any code that sends a password. Install with `adb install -r` (replace, never uninstall). The password is never in the APK, in a script, in a log or in a chat: the owner types it.

**Compilation without test execution (2026-10-25):** `uv run .agents/skills/app-skills/Code/Build/compile.py` compiles Android, desktop and regression sources; add `--apk` to package the debug APK too. Stop the owned emulator first. This agent tool takes `/tmp/quran-gradle.lock`, refuses startup below 4 GiB available RAM and uses one worker, an in-process Kotlin compiler and a single-use 1.5 GiB Gradle heap. The daemon exits afterwards. It runs no tests and installs nothing; iOS still requires a Mac. Test execution follows the [testing rules](../../../.agents/skills/coding/Tooling/Testing/testing.md), including the owner's current pause.

## 3. Pick a device

- **Phone (preferred):** enable Developer options and USB debugging, plug it in, choose File transfer as the USB mode, and allow the computer on the phone. `adb devices` must list it as `device`, not `unauthorized`.
- **Emulator:** `emulator -avd Pixel_8a -no-window -gpu swiftshader_indirect` (headless) or without those flags for a window. The windowed one crashed on `javPc`'s X display, see [Android CLI](../Investigation/Tooling/android_Cli.md) for what we saw.

## 4. Install and launch

```bash
android --sdk=/home/jav/Progs/Android run --device=<serial> --apks=androidApp/build/outputs/apk/debug/androidApp-debug.apk
```

`<serial>` comes from `adb devices`. Always pass it when more than one device is attached. The `uv` script `build_and_run.py` does steps 2 and 4 in one command, see the page "Drive an Android device" of the `app-skills` skill. The `android` tool and everything it can do for the next steps (screenshot, screen layout) is in [Android CLI](../Investigation/Tooling/android_Cli.md). The shrunk build that will go to the store (R8 on, `isMinifyEnabled` and `isShrinkResources`) is tried with `build_and_run.py --shrunk`: it builds the `releaseCheck` type, which is the release type signed with the debug key, only for trying, never given to anyone. First tried 2026-10-08 on the emulator: 3.2 MB against 12.5 MB for the debug APK (the Quran text, the four translations and both fonts are in), and the reader, the settings, the search, the saved ayat and the system dark mode all worked, with no keep rules needed beyond the libraries' own (`androidApp/proguard-rules.pro` is empty on purpose). The real release signing is the owner's and is not set up. Plain `adb install -r <apk>` followed by `adb shell am start -n com.example.quran/.MainActivity` does the same without it.

For the 2026-10-27 isolated committed build and actual in-place phone update, use [Quran app installation](../Investigation/Rust_Delivery/Validation/product_Install.md). Its runner separates build, artifact audit and install, checks the existing signer/UID, and never uninstalls to solve a mismatch. That page owns current APK sizes and the launch evidence; the older emulator sizes above are historical.

## The application id

The application id is `com.javedab.tatmain`, held in one place: `tatmain.applicationId` in `gradle.properties`, which `androidApp/build.gradle.kts` reads. The namespace and the Kotlin package stay `com.example.quran` (a reader never sees them), so a component of the app is named in full on the command line: `com.javedab.tatmain/com.example.quran.MainActivity`. The scripts that drive a phone cannot read `gradle.properties`, so `app_skills.toml` keeps a copy (`android.package`, with the full class name in `android.activity`); the Android build stops, naming both files, when the copy differs. The iOS bundle id (`BUNDLE_ID` in `iosApp/Configuration/Config.xcconfig`) is kept the same by hand. A new id is a new app on a phone: an install of this id does not update one of `com.example.quran`.
