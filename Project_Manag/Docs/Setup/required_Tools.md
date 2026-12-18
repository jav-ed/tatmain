# Setup: Required Tools

What a machine needs to build and run the Quran app, checked on `javPc` (Manjaro Linux) on 2026-10-08. The machine-specific paths live in the javPc environment page of the `app-skills` skill. This page says what is needed and why, so a contributor can install the same things on any machine.

## For Android and desktop (Linux, macOS or Windows)

| Tool | Version | Why | State |
| --- | --- | --- | --- |
| JDK | 21 for the original Android build; JVM tests also verified with OpenJDK 24.0.2 | Runs Gradle. The Android build was proven with JetBrains Runtime 21.0.6; the JVM test investigation on 2026-10-21 used OpenJDK 24.0.2. See [Test caching](../Investigation/Tooling/Test_Caching/linker_Test_Caching.md) for that separate proof. | verified |
| JetBrains Runtime 25 | downloaded by Gradle itself | Runs the desktop app for Compose Hot Reload. About 1.4 GB in `~/.gradle/jdks`, fetched on the first `hotRun` through the `foojay-resolver-convention` plugin in `settings.gradle.kts`. Nothing to install by hand. See [Desktop setup](desktop_Setup.md). | verified |
| Android SDK | platform `android-37.0` (our `compileSdk`), platform-tools, licenses accepted | Compiles the Android app and installs it | verified |
| `local.properties` | `sdk.dir=<path to the SDK>` | Tells Gradle where the SDK is. The file is per machine and gitignored. | verified |
| Gradle | none to install | The wrapper (`./gradlew`) downloads Gradle 9.7.1 itself | verified |
| Git, `gh` | any recent | Clone, and the private GitHub repo `jav-ed/quran_App` | installed |
| Node (`npx`) | any recent | Installs agent skills with `npx skills add` | installed |

## Optional

| Tool | Why |
| --- | --- |
| Android CLI (`android`) | Lets an agent or a developer install, launch and screenshot the app from the terminal. Install on Linux: `curl -fsSL https://dl.google.com/android/cli/latest/linux_x86_64/install.sh \| bash` (Google's script, read it first; Mac builds have their own line in the `android-cli` skill). Findings and the SDK path pitfall: [Android CLI](../Investigation/Tooling/android_Cli.md). |
| Android Studio Otter 2025.2.1 or newer, or IntelliJ IDEA 2025.2.2 or newer | The Kotlin Multiplatform plugin (iOS launching, previews in common code, Compose Hot Reload). The command-line build does not need it. |
| `just` | Runs `just scratch-clean`, see [Scratch cleanup](scratch.md). Do not run that casually. |
| `scrcpy` | Mirrors a phone screen to the computer |
| Caddy | Current optional local asset-server adapter; `v2.11.1` already on `PATH` on 2026-10-25, no installation needed. The [hosting setup](asset_Hosting.md) owns the isolated loopback experiment. The app's format is server-independent. |
| `uv` | Runs the helper scripts in `.agents/skills/app-skills/Code/` (`Device/` for a phone or emulator, `Preview/` for the app without a device; `uv run <script>`, no installation of packages needed). See the page "Drive an Android device" of the `app-skills` skill. |

### Temporary test-caching tools (2026-10-21)

Moon 2.5.3 was already installed and was not changed. Nx and `@nx/gradle` 23.3.0 were installed only into ignored Scratch for comparison, with `npm install --prefix Scratch/Investigation/Test_Caching/Tools --no-audit --no-fund --ignore-scripts nx@23.3.0 @nx/gradle@23.3.0`. They are not required tools or adopted app dependencies. Findings and verdicts: [Test caching](../Investigation/Tooling/Test_Caching/linker_Test_Caching.md).

### Isolated Rust prototype tools (2026-10-27)

Rust/Cargo 1.98.1 and Android NDK 29.0.13846066 were already present. Rustup targets are toolchain-specific: installing them under default stable did not supply `std` to the pinned named toolchain. `rustup target add --toolchain 1.98.1 x86_64-linux-android aarch64-linux-android` installed both there, and the native builder now selects/preflights that toolchain. Cargo fetched the prototype's pinned dependencies into its usual user cache. These tools are for the [offline milli experiment](../Investigation/Search/milli_Prototype.md), outside the app's Gradle build. The [Rust integration branch](../Architecture/Rust_Integration/linker_Rust_Integration.md) owns reusable cross-build instructions; [ARM64 validation](../Investigation/Rust_Delivery/Validation/arm64_Release.md) owns the compiled/static result and deferred physical test.

### Local audio-timing pilot (2026-10-28)

The LFM3 research command used the checksum-pinned official llama.cpp `b11960` Linux x86_64 Vulkan/CPU release privately under `Local_Data/Audio_Timing/Models/`, with its model and projector. These downloads were removed on the owner's 2026-10-28 request; they are not required tools. The [LFM3 workflow](../Investigation/Audio_Timing/liquid_Lfm3.md) retains licence scope, exact revisions, commands, measured results and the removal record.

The higher-precision control used a separate locked `Reference/infer.py` environment: Python 3.12.14, torch 2.15.0+cpu, transformers 5.20.2, accelerate 1.15.0, librosa 1.0.0, soundfile 0.14.0 and safetensors 0.8.0. The isolated environment was removed with the local models; shared Python/package caches were preserved. Its specification/lock, executed source and outputs remain available for audit. Returning to Cloudflare does not require reacquiring these dependencies.

## For iOS (macOS only)

Gradle alone cannot link the iOS app on Linux; the iOS build runs through omarchy-apple-dev instead, see [iOS](Ios/linker_Ios.md).

## Desktop

The desktop target (`:desktopApp`) runs with Compose Hot Reload, which needs a JetBrains Runtime 25 that Gradle downloads by itself. Why the target exists: [Desktop target](../Decisions/desktop_Target.md). Steps and what we saw: [Desktop setup](desktop_Setup.md). For the screenshot helper the machine needs `wmctrl` and ImageMagick (`import`).
