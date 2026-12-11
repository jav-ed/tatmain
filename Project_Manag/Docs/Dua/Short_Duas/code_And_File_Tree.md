# Short duas: code, comments and the file tree

*Where the code of ours goes, what its comments say, which tests earn their place and which existing files change. It follows the [file tree plan](../../../Live_Working/file_Tree_Plan.md), the [file-tree skill](../../../../.agents/skills/file-tree-optimization/SKILL.md) and [app structure](../../Architecture/app_Structure.md). Z-S1 and Z-S2 are built (2026-11-06): what is marked "built" in the tree exists. The screens come with Z-S3 and Z-S4.*

## Where the code lives

| Option | What | Verdict |
| --- | --- | --- |
| **T1. A folder named `ours` in each layer that needs one** | `core/dua/ours`, `feature/dua/ours` | **Recommended.** It keeps the layers (the model and the rules in `core`, the screens in `feature`). The folder name is the marker (`find . -type d -name ours`). A move tool takes a folder as a unit. |
| T2. A feature of its own (`core/shortduas`, `feature/shortduas`) | one name for all of it | Dropped. It would sit beside `dua` while sharing its catalog, hearts, search and emblems: a second home for one subject, which the plan's rule "a subject lies together" refuses. |
| T3. The provider's folders with files named `Own…` | no new folder | Dropped. A repeated prefix is what the file-tree skill groups into a folder, and the marker would live only in names. |
| T4. A Gradle module `:ours` | a hard wall | Dropped. A module for about ten files costs build time and visibility rules for the same job. |

The tree, as a proposal. Each folder stays under nine direct files and each file under 300 lines of code:

```
shared/src/commonMain/kotlin/com/example/quran/
  core/dua/
    Origin.kt                  built: the two origins; no default, on purpose (as DataProvider.islamicInstitution)
    Dua.kt, DuaCatalog.kt ...  built: Dua gets `origin`, FromSunnah gets `virtue` and an optional `count`
    ours/                      built
      readme.md                pointer: what "ours" means here, link to the marking page
      OwnDuas.kt               the result of reading: the category, the duas, the ids that are still drafts
      OwnDuasParser.kt         reads the file of ours (two blocks), strict, stamps Origin.Ours
      OwnDuaRules.kt           what only ours must hold: status, checked_on, the fingerprint's shape, the release gate
  feature/dua/ours/
      readme.md                pointer
      ShortDuasScreen.kt       the calm list
      SayItScreen.kt           one phrase with the counter
      TapCounter.kt            the pad and its state (saved over rotation)
      WorthLine.kt             the line on a phrase's worth and its source
  entries/dua/                 the slot for hearts and sharing, when Z-D12 and Z-D14 are built
shared/src/commonMain/composeResources/files/dua/short_duas.json    tracked, ours; written by the first import
shared/src/commonTest/kotlin/.../core/dua/ours/                      built: tests mirror the code
Code/Development/Duas/ours_check.py, ours_import.py, ours_file.py,
  ours_selftest.py, ours_sheet_template.txt                          built, beside dua_facts.py
Project_Manag/Docs/Dua/Short_Duas/register.md                       built: written by the script
```

`TapCounter` stays in the feature until a second feature needs a counter. Then the owner's rule for a reusable component applies: take the words of the feature out, place it by kind in `core/design/components/controls`, and write the exception into the file tree plan.

## The comments

Short, and they say what the next person must know: whose idea this is, who may change what, why it is apart. Each sits directly above the code it describes, and nothing narrates what the code plainly does.

**1. The first line of every file in an `ours` folder.** A fixed token, so the script and `rg` find it:

```kotlin
// ORIGIN: ours. The choice, the titles and the plain words here are the app maker's own, not a provider's.
// The Arabic wording is the phrase as the named hadith gives it: pasted by the owner, never typed or changed by an agent.
// Rules and the register: Project_Manag/Docs/Dua/Short_Duas/marking_Ours.md
```

**2. On `Origin`: why there is no default.**

```kotlin
/**
 * Whose choice a dua is. [Provider] is a list we imported and do not edit; [Ours] is the app maker's own choice and words.
 * There is no default on purpose: whoever builds a Dua has to say, so ours can never pass as a provider's and a provider's can never be edited as if it were ours.
 */
```

**3. Where the two files meet.**

```kotlin
// Two files, two roles: the provider's list is rewritten by its importer on every refresh, ours is tracked here. They are joined only after each is checked on its own,
// and an id in both stops the load naming both, because ids are the keys of routes and of saved duas.
```

**4. At the release gate.**

```kotlin
// A draft row never reaches a reader. The release step stops first (ours_check.py --release); this stop is the second line, and it is a hard stop on purpose:
// skipping the row quietly would hide a wording the owner has not read.
```

**5. In the data file**, the `notice` field at the top (JSON has no comments), as shown on [marking ours](marking_Ours.md#the-shape-of-a-row).

**The pointer `readme.md`** in each `ours` code folder is allowed by the doc-start skill where a recorded decision binds the code. Five lines: what the folder holds, that each file begins with `ORIGIN: ours`, that the wording is never typed by an agent, and the path `Project_Manag/Docs/Dua/Short_Duas/linker_Short_Duas.md`. It holds no steps and no numbers.

## Tests worth writing

The owner's rule: a test is written when its benefit is above 6 of 10 and it can be justified; only the classes touched are run; nothing goes online; the rows are made up, with no real wording and no text of the Quran.

| Test | Why it earns its place | Benefit |
| --- | --- | --- |
| A file of ours is read in its order with the wording exact (its spaces kept), every dua stamped `Ours`, and no count where the hadith names none (`OwnDuasParserTest`) | The wording is shown as pasted, and the origin is the point of the whole file | 8 |
| A row that does not add up stops the load with its id and the way out: fourteen cases in one test (a missing block, no hadith, no meaning, no date, an impossible date, a draft with the marks of a check, a supplier other than the owner, a wrong status, a count of zero, a repeated id, a wrong version, a wrong origin, a field the form does not know, the provider's file). The last two also cover a swapped file, since each reader refuses the other's | The hard stop is the contract of the whole file | 8 |
| A draft is shown in a test build and refused in a public one | The gate is the only thing between a draft and a reader | 8 |
| The same id in the provider's list and in ours stops the join and names both origins (`DuaCatalogTest`) | A clash would make a route or a saved dua ambiguous | 7 |
| No test for the screens (pictures and the emulator walk prove them), the `Origin` enum or the register (the script checks the register) | Benefit below 6 | - |

## Existing files that change

The first bullet is built; the others change with the screens (Z-S3, Z-S4).

- Built: `core/dua/Dua.kt` (`origin` on every dua; `virtue` and an optional `count` on `FromSunnah`), `DuaCatalogParser.kt` (stamps `Provider`; its error for a form it does not know points at the other reader), `DuaCatalog.kt` (the message of a repeated id names the origins; the caller still joins the two lists), `feature/dua/page/DuaScreen.kt` (shows a count only where there is one).
- `entries/dua/DuaEntries.kt` and the loader: a second file is read, and the line on the page of all features shows when the app holds any catalog, not only the provider's.
- `feature/dua/DuaEmblems.kt` and `DuaWords.kt`: the new category id `short` needs an emblem (or the check that stops on an unknown id names it), and the words of the card.
- `androidApp/build.gradle.kts`: the file of ours is a resource of every build, not a local copy like the provider's.
- The credits (one line) and `AGENTS.md` (the standing rule, if the owner agrees).

## After the build

`crowded.py`, `long_files.py`, `describe.py` and `layers.py` of the `Code/Tree/` scripts of the app-skills skill check the counts, the length, what each folder declares and the layer rules. If the owner later wants another name, `refac` or `move_by_hand.py` moves the folder as one unit (file tree plan, "How Kotlin moves are done here").
