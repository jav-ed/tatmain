# Research: Versions Snapshot

The versions the build uses, with where each was checked. The single source in the build is `gradle/libs.versions.toml`, which points here. Never take a version from memory: look it up (Maven metadata, the official release notes) and update this page with the date.

## Build and platform (verified at setup, 2026-10-08)

| Piece | Version | Note |
| --- | --- | --- |
| Gradle wrapper | 9.7.1 | runs on Android Studio's JBR 21 |
| Android Gradle Plugin | 9.3.3 | the new KMP library plugin, configured with the `android {}` block (the older `androidLibrary {}` block is deprecated) |
| Kotlin | 2.4.21 | |
| Compose Multiplatform | 1.12.1 | foundation, runtime, ui and resources at the same version |
| compileSdk / targetSdk / minSdk | 37 / 37 / 24 | |
| `androidx.activity:activity-compose` | 1.13.0 | |
| foojay toolchain resolver plugin | 1.0.0 | fetches JetBrains Runtime 25 for Compose Hot Reload, see [Run the desktop app](../Setup/desktop_Setup.md) |

## Libraries added for the app (checked 2026-10-08)

| Library | Version | Checked how |
| --- | --- | --- |
| `org.jetbrains.compose.components:components-resources` | 1.12.1 | same as Compose Multiplatform; stable list on Maven Central |
| `org.jetbrains.androidx.navigation3:navigation3-ui` | 1.1.2 | the pairing in the [Compose Multiplatform 1.12.1 release notes](https://github.com/JetBrains/compose-multiplatform/releases), latest stable on Maven Central |
| `org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-compose` and `-navigation3` | 2.11.0 | the pairing in the same release notes, latest stable on Maven Central |
| `org.jetbrains.kotlinx:kotlinx-coroutines-core` | 1.11.0 | already used by the project |
| `org.jetbrains.kotlinx:kotlinx-serialization-core` and the serialization compiler plugin | 1.11.0 and 2.4.21 | latest stable on Maven Central, the plugin follows the Kotlin version |
| `io.github.pdvrieze.xmlutil:core` | 1.0.2 | latest release on Maven Central, Apache-2.0, Kotlin Multiplatform (JVM, Android and iOS variants exist) |
| `androidx.datastore:datastore-preferences-core` | 1.2.1 | latest stable on Google Maven on 2026-10-08 (1.3.0 is still alpha), Kotlin Multiplatform, keeps the reader's choices and last position ([App structure](../Architecture/app_Structure.md)) |
| `org.jetbrains.compose.ui:ui-test` | 1.12.1 | same version as Compose Multiplatform, used only by the offscreen tool in `desktopApp` to run the app headless and drive it ([Run the desktop app](../Setup/desktop_Setup.md)) |

## Libraries added later

| Library | Version | Checked how |
| --- | --- | --- |
| `androidx.glance:glance-appwidget` | 1.2.0 | latest stable on Google Maven on 2026-12-19 (1.3.0 is alpha); draws the [home screen widget](../Widgets/linker_Widgets.md) |
| `org.robolectric:robolectric` and `android-all-instrumented` | 4.18.1 and 16-robolectric-13921718-2-i7 | latest stable on Maven Central on 2026-12-19 (4.19 is beta); Android 16 as this Robolectric draws it. Test only: draws the [widget faces](../Widgets/building_Widgets.md#seeing-the-faces) with no emulator |
| `junit:junit` | 4.13.2 | the last JUnit 4, which Robolectric runs on; test only |
| `androidx.work:work-runtime` | 2.12.0 | latest stable on Google Maven on 2026-12-19; Glance brings an older one, ours is named so WorkManager starts on demand ([Building a widget](../Widgets/building_Widgets.md)) |

Release notes pairing for Compose Multiplatform 1.12.1 (from the Kotlin Multiplatform docs clone in `Repos/`): Lifecycle 2.11.0, Navigation 2.10.0-beta01, Navigation3 1.1.2, Material3 1.12.0-alpha03 (alpha, not used), Material3 Adaptive 1.3.0-rc01.

## Seen but not used yet

- `androidx.datastore:datastore-preferences-core` 1.2.1 is the latest stable on Google Maven and supports Kotlin Multiplatform. It is the candidate for storing reading preferences.
- `org.jetbrains.androidx.navigation:navigation-compose` 2.9.2 (the older Navigation 2 library) exists as stable. Navigation 3 was chosen instead, see [App structure](../Architecture/app_Structure.md).
