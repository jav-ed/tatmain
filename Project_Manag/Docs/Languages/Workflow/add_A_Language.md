# Add a language

*A new language is one row, one folder and one page. No screen changes.*

1. **The row** in `shared/src/commonMain/words/languages.json`: `name` (English, it becomes the saved name and never changes), `tag` (the language code, `tr`), `ownName` (how its speakers write it), `direction`, `plural`, and `"complete": false`.
2. **The plural rule.** `one-other` fits languages with one form for 1 and one for everything else. Another rule (Arabic, Russian) is added in two places that name each other: `PLURAL_FORMS` in `buildSrc/src/main/kotlin/quran/build/words/WordFiles.kt` and `formOf` in `core/language/LanguageChoice.kt`. The rules are listed by Unicode CLDR.
3. **The folder** `words/<tag>/`, with the files as they get translated. It may start with a single one.
4. **The page** `Per_Language/<language>.md`, linked from [the overview](../linker_Languages.md): how the reader is addressed, the word list, what is special, "Learned".
5. **The letters.** Check that the interface fonts have them. Figtree and Newsreader cover German, French, Italian, Spanish and Turkish. They have no Cyrillic, Bengali, Hindi, Chinese or Arabic letters: there the phone's own font steps in (checked 2026-12-25).
6. **The translation of the Quran.** The first open selects one in the new language only if it is on the phone already. If none is built in, it has to be brought by a download there first; that is not built yet.
7. **Translate,** following [the steps](translate.md).

## Complete or not

`"complete": true` is a promise: every sentence is there, and from then on the build stops when one is missing.

| | Complete | Not complete |
| --- | --- | --- |
| A phone in this language | starts in it | starts in English |
| The reader can choose it | yes | yes, and it says that parts are still English |
| Right to left | the same | only in a test build: English sentences stand wrong in a mirrored page |

Set it when all subjects are translated, a native speaker has read them, and no text is left in the code.
