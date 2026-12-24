# Duas: plan, file tree and building blocks (2026-10-30)

*The owner asked for the duas as "its very own big section". This page weighs the options per part, gives the direction, the file tree and the blocks that are built one at a time. What a dua is and how the two kinds differ: [features](../Descr/Features/duas.md) (D1 to D8, unchanged). Where the lists could come from: [sources](sources.md).*

## The rule that shapes everything

The Quran text is imported and never typed ([Quran text boundary](../Decisions/quran_Text_Boundary.md)), and a list of duas is a curation we do not write ourselves. (On 2026-11-06 the owner let the agent decide on a small curation of our own, the short duas: the choice, titles, order and plain words are ours and the Arabic wording is the named hadith's, pasted by the owner. This rule stands for the large lists: [Short duas](Short_Duas/linker_Short_Duas.md).) So:

- **A Quranic dua is a reference, never a text.** It holds one or more passages (each a surah with its first and last ayah), a category and a title. The Arabic and the translation are read from the verified text of the reader at the moment of showing, exactly as imported, in the script and the translation the reader chose. Nothing of the Quran is stored in the duas data.
- **A dua of the Sunnah carries its own text**, so it needs a named source for the wording, the collection and the number, a grading where one exists, and a licence for the wording and its translation. Where a remembrance of the Sunnah is itself an ayah (Ayat al-Kursi, the last surahs), it is a Quranic entry and holds the reference only.
- **Both kinds are data, not code.** The app has a file of duas that the importer checks and the code reads. No dua is written in Kotlin.

## Options per part

| Part | Options | Verdict |
| --- | --- | --- |
| **Where the section lives** | A. A tab or an icon bar: dropped by the owner for the whole app (calm, nothing pressed). B. A line in the page of all features, in a section of its own. C. A slide of the home. | **B first**, C later as a choice of the home settings. The line says what is there now ("101 duas"), like the other lines. |
| **How a Quranic dua is stored** | A. Copy the Arabic and translation into the duas file. B. Store the passage; read the text from the reader's data. | **B.** A copy would be a second Quran text outside the one verified source, and could drift. Text shown is always the text the reader sees, in the reader's script and translation. Quran.com's entries are topics with several passages each, so a dua holds a list of passages (file format version 2). |
| **How the section is arranged** | A. One long list. B. Categories first, a list in each, one page per dua. C. Search first. | **B**, with a search later (the app has one search over the Quran; a field for the duas is a separate block). Nine categories is few enough to show all at once. |
| **What a dua page holds** | A. Only the text. B. Arabic, translation, the place it comes from (Quran or collection and number), "open in the Quran", save and share. | **B**, built in steps ([blocks](#building-blocks)). "Open in the Quran" is D2: the reader at the passage, the way back returns to the dua. |
| **Which kind comes first** | A. Both together. B. Quranic first. | **B** (D4 of the feature page): its text and references can come from verified sources; the Sunnah side waits for its source and its scholarly check. |
| **When the section is shown** | A. Always, with an empty page until the data arrives. B. A line on the menu only when the app holds a checked duas file. | **B.** An empty page is a dead end for the reader ("Everything works or it is not there"). The release gate is one place: the menu line is built from the catalog the app was given, and an app without a catalog has no line. No soft fallback inside the screens: a screen opened without a catalog is a bug and stops with a clear message. Only the debug and releaseCheck builds get the file (`BuildConfig.LOCAL_DUAS` and `copyLocalDuas` in `androidApp/build.gradle.kts`): a release build has none, so the section is not public. |

## File tree

Looked at with `eza` on 2026-10-30. The app is grouped the same way for every section: `core/<topic>` holds the rules and data of the topic, `feature/<topic>` holds its screens, `entries/` wires a feature to the app, `navigation/Routes.kt` lists the pages. The calendar and the prayer times are the precedents (`core/calendar` with `count/` and `notices/`; `feature/calendar` with `month/`, `convert/`, `notices/`; `entries/prayer/PrayerEntries.kt`, `entries/home/CalendarOverview.kt`).

```
shared/src/commonMain/kotlin/com/example/quran/
  core/dua/
    Dua.kt                  one dua: the Quranic kind (one or several passages) and the kind of the Sunnah (a text and its source)
    DuaCategory.kt          a category: id, the provider's title; the one shape of an id
    DuaSource.kt            the collection, number and grading of a dua of the Sunnah
    DuaCatalog.kt           the checked whole: categories and duas, every id unique, every passage inside the Quran
    DuaCatalogParser.kt     reads the duas file; a broken file stops the app with the id of the row that is wrong
  feature/dua/
    DuaWords.kt             our own words of the section, in one place
    categories/             DuaCategoriesScreen: the page of all categories
    list/                   DuaListScreen: the duas of one category
    page/                   DuaScreen: one dua, the arrows to the one before and after
  entries/dua/
    DuaEntries.kt           wires the three pages to the back stack and checks the build's duas file
    DuaPassageText.kt       the reader's own Arabic and translations for a passage, handed to the feature as a slot
  navigation/Routes.kt      DuaPage, DuaCategoryPage(id), DuaDetailPage(id); StartRoute.kt: duas, duas:<category>, duas:<category>:<dua>
  PlatformServices.kt       duasFile: the text of the build's duas file, null for a build with none
Code/Development/Preview/Fixtures/made_up_duas.json   the made-up rows for pictures (the offscreen line `duas: path`)
Quran_Resources, Code/Duas/
    fetch_quran_com.py      reads the list on quran.com/duas (entries and the passages each points to) into the held assets folder: Duas/quran_com_duas.json, read-only, recorded in the manifest
    import_duas.py          turns it into the duas file (Duas/duas.json, format version 2) with the same checks as the app makes at load
Code/Development/Duas/dua_facts.py   counts the held file for the design (passages, ayat, topics, titles; `uv run`), the numbers of Redesign/ratings.md
androidApp/build.gradle.kts copyLocalDuas puts the file into the debug and releaseCheck builds only; MainActivity hands it to PlatformServices.duasFile
```

Kept apart on purpose: `core/dua` knows nothing of screens or of the reader's text (it holds passages, not text); `feature/dua` is given the Quran text by the entry as a slot, because the features never import each other. Each folder stays under nine direct files; `feature/dua` splits by page as `feature/calendar` does, and `entries/dua/` is a folder because `entries/` already held seven files. A `DuaControl` (a state with the ways to change it) was planned and is not needed: the section keeps nothing of the reader's yet, the pages are given the catalog and callbacks like the collections pages.

## Building blocks

One block at a time, each shown and tested before the next. "Needs" is what must exist first.

| Id | Block | Needs | State |
| --- | --- | --- | --- |
| Z-D1 | **The model.** `Dua`, `DuaCategory`, `DuaSource`, `DuaCatalog`, the parser and the checks that stop a broken file (unknown category, a passage that leaves its surah, a Sunnah dua without a source, a duplicate id). Tests with made-up rows that are plainly not duas. | nothing | **built 2026-10-30** (`core/dua`, five files; `DuaCatalogTest`, 7 tests) |
| Z-D2 | **The screens:** categories, the list of a category, one dua. Pictures first, at real size, light and dark, narrow, large text, RTL. | Z-D1, the pictures | **built 2026-10-30** with made-up rows, see [screens](screens.md) |
| Z-D3 | **The way in:** the line on the page of all features, the three routes, `DuaEntries`, the release gate. | Z-D2 | **built 2026-10-30** with Z-D2: routes, entries and the line "Duas" on the page of all features, shown only when the build holds a duas file |
| Z-D4 | **Check the exact edition and visible credits.** IslamHouse approved its Arabic and English editions for Tatmain. Keep the Morning and Evening database and its transliteration separate. | Translator confirmation and source review | Conditional grant 2026-12-13. See [sources](sources.md). |
| Z-D5 | **The list of Quranic duas:** `fetch_quran_com.py` reads the list, `import_duas.py` writes the file, the owner looks over the categories. **For the public: our own list** (owner, 2026-11-28), which replaces it and waits for no reply. | the owner's check of our list (public only) | **local part built 2026-10-30** (our own test builds carry the Quran.com list); our own list is deferred ([open issues](../../Live_Working/open_Issues.md)) |
| Z-D6 | **The duas of the Sunnah:** one source chosen, wording checked word for word against it, grading, count. | owner, Z-D4 | later (D5); a small first step of our own, the short duas, is being built block by block in [Short duas](Short_Duas/linker_Short_Duas.md) |
| Z-D7 | **Open in the Quran, save, share** (D2, D6) and the small mark in the reader (D3). | Z-D3 | open in the reader is built (D2); share and save are planned as Z-D12 and Z-D14 of [the redesign](Redesign/blocks_And_Decisions.md#building-blocks); the mark in the reader is later |
| Z-D8 to Z-D15 | **The redesign of the pages:** the emblems, the first page, a topic, one dua, the actions of a passage, the home slide, saving a dua, the motion and polish. | the owner's yes | direction chosen 2026-11-06; Z-D8, the nine emblems, Z-D9, the first page, and Z-D10, a topic, are built (2026-11-06) and wait for the owner's look, the other blocks wait for the owner's yes: [the redesign](Redesign/linker_Redesign.md) |

## Letters

Both were sent on 2026-11-28. Their status is in letters (Quran_Resources, `Project_Manag/Docs/External/Communication/linker_Communication.md`), what they allow in the register (Quran_Resources, `Project_Manag/Docs/External/Permissions/register.md`):

- Quran Foundation, the list of duas from the Quran: asked 2026-11-28, and not asked again (owner, 2026-12-03: we do not ask Quran.com). Our own list is the public way.
- IslamHouse approved the Arabic and the IslamHouse English edition of Hisn al-Muslim on 2026-12-13. For Z-D4 and Z-D6 follow Quran_Resources, `Project_Manag/Docs/External/Permissions/Granted/islam_House.md`.

## State

Built: the model, the three pages and the way in (Z-D1 to Z-D3), and the local part of the list (Z-D5). The debug and releaseCheck builds carry the list of Quran.com (101 duas in nine categories, 467 places); **a release build carries no duas file, so the section is not public until our own list is built and checked by the owner** ([open issues](../../Live_Working/open_Issues.md)). Not started: our own list, the Sunnah side (Z-D4, Z-D6) and open, save and share (Z-D7).

A dua from the Quran holds only its places and the parser refuses a row that also carries text; a dua of the Sunnah must have a source and a count; a passage that leaves its surah, a duplicate id, an unknown or empty category, an unknown field and a wrong version each stop the load with the id of the row. The file format is the one `DuaCatalogParser` documents (version 2). The tests use made-up rows and the made-up structure data of `testMetadata`, so no Quran text or real dua is in them.

**When the list for the public is there** (our own, or theirs if they say yes and the owner chooses it): put the file into the release build (the `LOCAL_DUAS` flag and the asset copy in `androidApp/build.gradle.kts`) and bundle it with a test that the shipped file passes the checks like the Quran text. If it is theirs, also update the register and credit them as they asked ([Thanks and du'a](../Brand/thanks_And_Dua.md)). Until then the made-up rows live only in tests and in the preview tools, never in `commonMain`.
