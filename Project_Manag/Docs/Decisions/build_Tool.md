# Decision: Build Tool

**Decision (2026-10-08):** the project is built with classic Gradle, the build tool that the Kotlin Multiplatform wizard in IntelliJ IDEA and Android Studio generates and that almost all Compose Multiplatform examples use. The owner agreed.

**Alternative considered:** JetBrains Kotlin Toolchain (https://kotlin-toolchain.org, a `./kotlin` wrapper with `project.yaml` and `module.yaml` files). JetBrains presents it as a CLI with a declarative configuration that suits AI-assisted work. Its page in the official docs (`Repos/kotlin-multiplatform-dev-docs/topics/tools/kotlin-toolchain.md`) says it is in Alpha, and only one of the eight examples in the compose-multiplatform repo had been migrated to it. On 2026-10-01, with release 0.13, JetBrains announced that it now recommends the Toolchain for most new Kotlin Multiplatform projects and will feature it in wizards and guides. The same post admits gaps, especially for existing Gradle projects, and does not yet recommend migrations ([JetBrains blog](https://blog.jetbrains.com/kotlin/2026/10/start-your-next-kmp-app-with-kotlin-toolchain-0-13/), read on 2026-10-08).

**Why Gradle for now:** stable tooling, full support in Android Studio and IntelliJ IDEA, and the widest compatibility with the libraries and Gradle plugins we will inshallah need later (database, serialization and similar compiler plugins). Contributors also know Gradle.

**Status:** the owner agreed to Gradle on 2026-10-08, before the 0.13 recommendation was known to us. The owner may reconsider now that it is. The first demo is built with Gradle meanwhile.

**Revisit when:** the Toolchain leaves Alpha and the libraries we depend on support it. Moving later means rewriting the build files and renaming the source-set folders (for example `androidMain` becomes `src@android`).
