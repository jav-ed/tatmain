# Decision: Code Naming

**Decision (2026-10-08):** Kotlin and Swift code uses the Standard naming style, the community defaults of each language. The owner chose it when the `coding` skill asked whether to use Standard or Improved naming.

**Kotlin rules** (official conventions, https://kotlinlang.org/docs/coding-conventions.html):

| Element | Rule | Example |
| --- | --- | --- |
| Packages | lowercase, no underscores | `com.example.quran.reader` |
| Classes, objects, interfaces | PascalCase | `SurahRepository` |
| Functions, properties, local variables | camelCase | `loadSurah()` |
| Constants (`const val`, deeply immutable top-level values) | UPPER_SNAKE_CASE | `MAX_RETRY_COUNT` |
| Composable functions that return Unit | PascalCase noun, as the Compose guidelines ask | `SurahList()` |
| Files | PascalCase, named after the main declaration | `SurahList.kt` |

**Names the tools dictate stay as they are:** Gradle modules (`androidApp`, `shared`, `iosApp`), source-set folders (`commonMain`, `androidMain`, `iosMain`), the Xcode project files and Android resource names. Swift follows the Swift API design guidelines.

**Docs and other non-code files keep the Improved style:** file names start lowercase with capitalised nouns after underscores (`natural_Voice.md`), and folder names start with a capital (`Project_Manag/`). That is the `coding` skill's rule for non-code files and what the existing docs use.
