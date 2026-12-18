# Descr: App Overview

The goal is a Quran app for Android and iOS. Both apps share one Kotlin codebase built with JetBrains' Kotlin Multiplatform and a shared Compose Multiplatform user interface, so a feature is written once and runs on both platforms. Platform-specific code stays small and lives next to the shared code in the same project.

The owner clarified on 2026-10-25 that this is for public installation and should inshallah become open source. The [release direction](../Decisions/repo_License.md) owns GitHub APK/source releases, Google Play, the possible App Store and project website, and the public-distribution licence requirements.

What the owner wants to be true of it, in short: the Arabic Quran, translations of every kind, recitation in many voices that you can follow ayah by ayah, quick ways to find and switch things, a section for duas that opens the Quran at the right place, tafsir and word meanings, and a look and feel that is the best we can build. It speaks in the [natural voice](../Brand/natural_Voice.md). The full list is the [feature catalogue](Features/linker_Features.md).

## Status

The Android/shared implementation includes the reader, recitation player, personal tools, prayer times and calendar. Android/desktop compilation is verified; the iOS app compiles and builds on Linux without a Mac but has not yet run on an iPhone ([iOS setup](../Setup/Ios/linker_Ios.md)). The [catalogue](Features/linker_Features.md) records built behavior and the [central open list](Features/Open/linker_Open.md) records remaining implementation and proof. The local asset copy (Quran_Resources, `Project_Manag/Docs/Descr/inventory.md`) and permission register remain distinct from publication readiness.

## Not decided yet

- Application id. The app is [Tatmain](../Brand/app_Name.md) and its id is `com.javedab.tatmain`, held in `gradle.properties` ([Android setup](../Setup/android_Setup.md#the-application-id)); the Kotlin package stays `com.example.quran`.
- Which features make the first release (the catalogue proposes levels, the owner decides).
- Which verified Quran text source to use, and under which license it may be shipped (Tanzil is suggested, see Arabic text (Quran_Resources, `Project_Manag/Docs/Internal/Categories/arabic_Text.md`)).
- Which translations and languages, which reciters, and the route for audio (Needs from the owner (Quran_Resources, `Project_Manag/Live_Working/needs_Owner.md`)).
- Additional interface languages and approved wording. Product/design direction lives in [PRODUCT.md](../../../PRODUCT.md) and [DESIGN.md](../../../DESIGN.md).
- Release setup for the selected channels: signing, developer accounts and listings; whether to add App Store distribution and the project website. The intended channels are recorded above, not undecided from scratch.

Open points are tracked in [Open issues](../../Live_Working/open_Issues.md).
