# Build and run Tatmain on Android

To try Tatmain without building it, install the signed APK from the [latest Android test build](https://github.com/jav-ed/tatmain/releases/tag/latest-build). The steps below are for a local debug build. Run the commands from the repository root.

## 1. Check the build inputs

Install [JDK 21 and the Android SDK](required_Tools.md), including Android API 37 and Platform-Tools. Set `JAVA_HOME` to your JDK and put `adb` on your `PATH`. Create a gitignored `local.properties` in the repository root with your SDK's absolute path.

```properties
sdk.dir=/absolute/path/to/Android/Sdk
```

**A clone alone cannot build the app.** Gradle also needs the prepared files, manifests and catalogues from `Quran_Resources`. The [asset import](../Architecture/asset_Import.md) describes what Gradle reads and checks. The [Android debug build](../../../androidApp/build.gradle.kts) also requires `Duas/duas.json` in that directory.

The [shared build](../../../shared/build.gradle.kts) looks in `../02_Quran_Resources` by default. If you have those resources elsewhere, add `-Pquran.assets.dir=/absolute/path/to/02_Quran_Resources` to the build command.

## 2. Build the debug APK

For a phone or emulator that downloads files from Tatmain's public service, use the same origin as the [release configuration](../../../Code/CI_CD/Config/env.env).

```bash
./gradlew :androidApp:assembleDebug -Pquran.assets.fontBaseUrl=https://tatmain.javedab.com
```

The APK is written to `androidApp/build/outputs/apk/debug/androidApp-debug.apk`. On Windows use `gradlew.bat`.

For [local delivery tests](asset_Hosting.md), omit `-Pquran.assets.fontBaseUrl`. The default, `https://127.0.0.1:18470`, points to the device itself. The test service must be reachable there. This setting controls downloads when the app runs. Gradle still needs the build inputs in step 1.

## 3. Choose a test device

Start an emulator or connect a phone with USB debugging enabled and authorise the computer. Run `adb devices` and use the serial of an entry marked `device` in place of `SERIAL` below.

The debug build and the signed GitHub APK share an application ID and use different signing keys. Use a separate emulator if the phone already has the GitHub build. Uninstalling the app can erase local notes, bookmarks and settings.

## 4. Install and launch

```bash
adb -s SERIAL install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk
adb -s SERIAL shell am start -n com.javedab.tatmain/com.example.quran.MainActivity
```

If Android reports a signing mismatch, stop and check the installed build. See [installation checks](../Investigation/Rust_Delivery/Validation/product_Install.md) for the update procedure. For signed builds, see [Build a release](../Release/build_A_Release.md).

## The application id

[`gradle.properties`](../../../gradle.properties) sets `tatmain.applicationId` to `com.javedab.tatmain`. The Kotlin namespace remains `com.example.quran`, so the launch command uses the full activity name. The Android build checks the ID against `android.package` in [app_skills.toml](App_Skills/app_skills.toml). Keep the iOS bundle ID in `iosApp/Configuration/Config.xcconfig` in sync when changing it.
