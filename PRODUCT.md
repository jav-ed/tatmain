# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

<!-- Assumption (2026-10-10): the closest value. The UI is one shared Compose Multiplatform design language on Android, iOS and desktop, it does not adapt per OS. Android is the only mobile target built so far, iOS waits for a Mac. -->

## Users

Muslims who read, hear and study the Quran on a phone, every day. Features and owner's list: [Features](Project_Manag/Docs/Descr/Features/linker_Features.md).

## Product Purpose

Built for public installation and use. Its code should inshallah become open source. The [release direction](Project_Manag/Docs/Decisions/repo_License.md) owns GitHub APK/source releases, store channels, the possible website explaining features and thanks, and resource-licence scope.

Tatmain, a Quran app that reads, sounds and feels as good as we can make it, inshallah. UI, UX and design are extremely important: it must feel like a high-end product, not a utility. Name: [App name](Project_Manag/Docs/Brand/app_Name.md).

## Positioning

The text is imported and shown byte for byte, and the app can prove it ([Quran text boundary](Project_Manag/Docs/Decisions/quran_Text_Boundary.md)). No reader account or tracking is required. The [asset delivery decision](Project_Manag/Docs/Decisions/asset_Delivery.md) allows permitted self-hosted resources to keep the package small, with the essential experience available offline.

## Capabilities and Constraints

- The Quran is never changed, restyled in meaning or generated. Design works around the text, never on it.
- Offline first. Downloads come from a permitted provider or hosted copy, checked byte for byte ([how](Project_Manag/Docs/Architecture/downloads.md)).
- Icons, marks and the open decision on the Islamic touch (ornament, patterns, geometry): the owner's design rules are in [DESIGN.md](DESIGN.md), nothing is repeated here.

## Brand Commitments

Our own words follow the [voice](Project_Manag/Docs/Brand/voice.md). The character is dignified, joyful and engaging; the owner's current direction and the room for visual expression are in [DESIGN.md](DESIGN.md). [Polish](Project_Manag/Docs/Design/Polish/linker_Polish.md) owns the motion and verification rules.

## Product Principles

1. High-end quality in every detail, on every screen, in every state.
2. Make interaction immediate and satisfying, exploration enjoyable, and reading comfortable and focused.
3. The reader chooses: a setting beats a fixed taste.
4. One fact in one place: link to the file that holds it.

## Accessibility & Inclusion

Reduced motion, scalable text, contrast in every theme, right-to-left and Arabic first ([Design and quality](Project_Manag/Docs/Descr/Features/design_And_Quality.md)).
