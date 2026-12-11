# Decision: Desktop Target

**Decision (2026-10-08):** besides Android and iOS, the project also gets a desktop (JVM) target. It is a development tool, not a product. The owner agreed to JetBrains' recommendation.

**Why:** the official quickstart (`Repos/kotlin-multiplatform-dev-docs/topics/quickstart.md`) recommends the desktop target even for mobile-only apps, because it brings Compose Hot Reload, which shows UI changes as soon as a file is saved. On the Linux development machine iOS cannot run at all and the Android emulator is heavy, so desktop is the fastest way to see UI work.

**Scope:** the apps we ship are Android and iOS. No desktop release, installer or store listing is planned. If one is ever wanted, the owner decides.

**Cost:** one extra Gradle module (`desktopApp`) and one extra target in `shared`. The desktop code stays minimal: it only opens a window around the shared screen.
