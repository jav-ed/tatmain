# Duas redesign: blocks and decisions

*The building blocks of the redesign, one at a time, and the decisions that are the owner's. Z-D8 to Z-D15 are built (2026-11-06 and 2026-11-07, the first after the owner's yes, "you decide" or "keep going", the rest in the sequence the owner chose with "just keep going"); the first seven blocks are in [the plan](../plan.md) and this page continues them. The pages are in [the pages as chosen](pages.md), the reasons in [facts and ratings](ratings.md).*

## Building blocks

One block at a time, each shown by pictures and checked before the next. "Needs" is what must exist first.

| Id | Block | Needs | Proof owed | Tests worth writing |
| --- | --- | --- | --- | --- |
| Z-D8 | **The nine emblems (built):** the four new marks, a stroked ellipse and arc, one drawing of a `Mark` shared with the reciter's portrait plus its draw-on, the medallion, and the emblem of each topic id (an id it does not know stops with the id named; the same check at load time comes with Z-D9, see [emblems and motion](emblems_And_Motion.md#the-nine-emblems)) | the owner's yes | each emblem at 24, 40 and 96 dp, light and dark, drawn on and at rest, beside the five that exist: `emblems: on` of the offscreen driver ([desktop setup](../../Setup/desktop_Setup.md)); the owner looks before anything uses them | an unknown topic id stops with the id named; the marks stay in their frame |
| Z-D9 | **The first page (built):** search, today's dua, tiles and rows at large text, the new words; the load check that a topic id without an emblem stops the load, and the made-up lists of the tests and of the driver moved to the nine real ids | Z-D8 | 360 dp light and dark, text size 1.5, wide, mirrored; a search hit and the empty state; the arrival as a filmstrip (opened by a tap, because a film strip of a first composition is over before its first picture, see [the offscreen page](../../../../.agents/skills/app-skills/Operations/look_Without_A_Window.md)) | the day's rotation (same day, same dua, wraps at the end), the filter of titles |
| Z-D10 | **A topic (built):** header, size lines, search above eight duas, the resting emblem; the row, the line under a name and the hits of a search moved up into `feature/dua/` because the first page and the topic share them | Z-D8 | a long topic (28) and a short one (4); large text; dark; search with no hit | the size line of a dua |
| Z-D11 | **One dua (built):** lazy cards, the hero with the topic's emblem, the title moving into the bar, the pill and the sheet, the foot, and the reader's "Aa" sheet with its layouts on the cards. The pieces that the reader, the player sheet and the cards had drawn each in their own way became one: `AyahInColumn`, `Modifier.paper`, `PillButton`, `RingNumeral` and the `AaButton` ([file tree plan](../../../Live_Working/file_Tree_Plan.md#the-design-components-by-kind)) | Z-D8 | one passage, 15 and 22 passages, the longest passage (18 ayat); large text; dark; the sheets; the layouts; the pill as a filmstrip | which card is the current one |
| Z-D12 | **The actions of a passage:** Listen (**built**, only where `startsAtAyah`) on a second player that lives with the page, while the recitation is paused and taken up again ([listening to a dua](listening_To_A_Dua.md)), with "Listen to the whole dua" on the hero of a dua of several passages; Share (**built**: the reader's own two sheets, the choice of text or picture and the card, as a slot of the entry, `DuaSharing`); Open in the reader (as it was) | Z-D11 | the states of the card (ready, starting, playing, paused, problem, no start), the hero's button, the card that sounds; the share choice and the card of the picture opened from a card; `dumpsys audio` on the emulator | the coordinator with two fakes (built), what the card shows (built); resume only if it was playing, the stop that resumes; the saved state of the sharing sheets (built), a passage sent as text and as a picture from a card (built) |
| Z-D13 | **The home slide** (compact) and a look at the line on the page of all features | Z-D8, Z-D9 | the slide with a saved choice, light and dark, large text | none |
| Z-D14 | **Save a dua (built):** the heart on the bar of a dua, one table in the personal store with its migration (`2.sqm`, schema 3, [local database](../../Decisions/local_Database.md)), the backup format 2 with `savedDuas` and the line of the backup page, and "Your duas" on the first page (three rows, "Show all N") | decision 3 (answered) | saved and not saved; a backup out and in; a backup made before the change; the first page with nothing, one, three and four saved duas | the migration on a version 2 database that holds data, the backup round trip, a backup of format 1, the order, an id this build does not hold, and the heart and the section through the app |
| Z-D15 | **Motion and polish (built):** the wake of the emblems (`MarkWake.kt`: once after the drawing on of an emblem that stands alone, on each press of a tile), the pop and the ring of the heart, the crossfade of the Listen word; the arrivals and the tick were built with their pages, see [emblems and motion](emblems_And_Motion.md#movement) | Z-D9 to Z-D13 | filmstrips at exact moments (`filmstrip.py`) of a wake and of the heart, and the sweep of the first page, a topic and a dua with remove-animations on | every wake at rest at both ends, seen in the middle, smooth and out of step, and every emblem has a part that wakes (`MarkWakeTest`) |

How a block is done: read `coding`, `file-tree-optimization` and `mobile-app-quality` first; pictures at real size before and after (the offscreen routes `duas`, `duas:<topic>`, `duas:<topic>:<dua>` with the lines for size, text size, theme and direction, see [the pages as built](../screens.md#looking-at-it)); only the tests of the classes touched, none online, and made-up rows in them, never a real dua or any text of the Quran; the shared build lock is waited for; nothing is committed until the owner says so. A check on the owner's phone is an item for the owner ([owner checks](../../../Live_Working/Owner_Checks/linker_Owner_Checks.md)).

### The file tree these blocks suggest

Each folder stays under nine direct files and each file under 300 lines of code. The marks of the reciters are not touched. The emblem part is as built; the rest is what the blocks suggest.

```
shared/src/commonMain/kotlin/com/example/quran/
  core/design/marks/
    MarkCanvas.kt          draws a Mark (shared with ReciterPortrait) and draws one on
    emblems/
      EmblemKind.kt        the nine emblems (an enum of its own) and emblemMark(kind)
      EmblemMarks.kt       the four new marks, from the shapes of the marks
      EmblemMedallion.kt   EmblemMark, and the circle that holds an emblem
  core/dua/
    DuaOfTheDay.kt         the rotation by the day number
    DuaSearch.kt           the filter of the titles
  feature/dua/
    DuaEmblems.kt          the emblem of each topic id
    DuaWords.kt            our own words: counts, the size line of a dua, the place of a passage
    DuaRow.kt              a row of a list of duas, shared by a topic and the search of the first page
    DuaLine.kt             the line under a name, set so it breaks well
    DuaHits.kt             the duas whose names hold a word, or the open hands
    categories/            DuaCategoriesScreen, TopicTiles, TodaysDuaCard
    list/                  DuaListScreen, TopicHeader, RestingEmblem
    DuaListening.kt       what the page knows of hearing a dua (plain values: the page never imports the player)
    DuaSharing.kt         what the page knows of sending a passage out: a slot (the sheets are the reader's, the entry hands them in)
    page/                  DuaScreen, DuaHero, DuaCards (the card, a passage, a Sunnah wording), PassageActions, ListenAction (the play ring with its word, the states), PositionPill, JumpSheet, DuaFoot
  feature/reader/ayah/
    AyahLayouts.kt         ArabicBlock, TranslationBlock, AyahInColumn: an ayah set by the reader's layout (the reader, the player sheet and the duas)
  core/audio/
    SecondPlayer.kt        the second player beside the recitation: pauses it, plays a passage on a controller of its own, gives the recitation back
  core/design/components/
    cards/Paper.kt         Modifier.paper: the surface with a hairline edge
    controls/PillButton.kt the finger-high capsule of paper that floats over a page
  feature/reader/share/
    PassageSharingState.kt the state of the two sheets that send a passage out (saved with the reader's, or alone for a dua)
    PassageSharingSheets.kt the two sheets, hosted by the reader and by the page of a dua alike
  entries/dua/             DuaEntries (the slots: passage text, the reader's sheet, listening, sharing), DuaListeningEntry (listening from the second player; the observer that ends the sound when the page is left), DuaSharingEntry (the reader's two share sheets for a passage), DuaPassageText
  entries/home/overview/   DuasOverview (compact)
  EmblemsPreview.kt        the proof gallery of the emblems for the offscreen driver (`emblems: on`)
```

## Decisions

Each with the agent's recommendation. The pages stay as they are until the owner answers the first.

1. **Build it?** Which blocks, in which order. Recommendation: Z-D8 to Z-D13, then Z-D15, in that order and one at a time, each shown before the next; Z-D14 when decision 3 is answered.
2. **The titles.** *Our own list will have titles of our own (owner, 2026-11-28), so this concerns only the test builds.* They are Quran.com's words, shown as the file gives them: 7 say "Verses" (our voice says ayat, a provider's own term may stay as it is), 38 say "Quran", 45 begin "Duas for", and one, "Quran Duas in Arabic, English, and Transliteration", promises a transliteration the app does not have. Options: (a) keep all as written; (b) replace the few that break our voice or promise what the app cannot do (at most eight) with short titles of our own, kept in one table with the reason beside each; (c) a title of our own for each of the 101; (d) show the rows of a list without the opening "Duas for" (the header of the topic and the page of the dua keep the whole title): for a reader who glances, 45 rows that begin with the same two words hide the one word that tells them apart, but it shortens the provider's words on screen, so it needs the owner's word first and stays a proposal. Recommendation: (b) now, and (d) judged on the pictures of Z-D9 with the whole titles beside the short ones, because (a) leaves one promise the app cannot keep and (c) is 101 titles for the owner to read. The titles of ours are the owner's to read word by word.
3. **Save a dua** (Z-D14), answered yes: the owner chose the whole sequence Z-D8 to Z-D15 on 2026-11-06 ("just keep going"), and it is built. It needed one new table in the personal store with its migration and a change of the backup format; "Your duas" appears on the first page once there is one.
4. **The words of the dua inside a long ayah, in a tint** (333 of the 467 places carry word ranges in the held list). It touches the [Quran text boundary](../../Decisions/quran_Text_Boundary.md): no letter changes, but a colour would lie on some words of the reader's Arabic (Quran), and only the owner may allow that. Gap: the word numbers are Quran.com's own division of the words and have not been compared with the words of the reader's script. Recommendation: not now; compare the two divisions on the held files first, and ask with a picture if they agree.
5. **Emblems drawn by us instead of Lucide glyphs** (decided by the agent after the owner invited new drawings; tell me only if you disagree). The medallion is a slot, so a glyph in its place is one line.
6. **No new ornament:** the deep card keeps the lattice and the gold frame that the app has; the Islamic touch as ornament stays open (tell me only if you disagree).
7. **Today's dua is a plain rotation** by the day number and claims nothing more; we do not write a curated list (tell me only if you disagree).
8. **Two words of the pages.** "Passages" (the parts of a dua that stand in different places of the Quran) and "each with the places it comes from" are the language of a book for a reader who glances. Candidates: say "ayat" alone (the word of the reader's own screen), or "N places in the Quran". Not "parts": a reader knows that word as the thirty parts (juz') of the Quran. The sentences are the owner's to read word by word, and the pages keep the present words until the owner chooses.
9. **The topic name "Prophetic Duas"** (28 duas, Quran.com's own name for the duas of the earlier prophets that the Quran gives). On the real phone it reads as the duas of the Prophet, peace be upon him, from the Sunnah, which is what the word means in everyday talk, and it will collide with the duas of the Sunnah (Z-D6, [the plan](../plan.md)) the day they arrive. The 28 titles inside already name the prophet (Adam, Ayyub, Ibrahim, Musa, Nuh and the others, and one that is the duas of the Prophet Muhammad, peace be upon him, in the Quran), so the candidate is "Duas of the Prophets". The topic's id (`prophet-duas`) and its emblem do not change. The owner's to choose.

10. **The header: the emblem, the title, or both** (asked by the owner on 2026-11-06, "since each dua now has an icon, the header title could also only show that icon, or maybe both"). Decided by the agent: both. The emblem stands in a medallion beside the topic's name, and the bar keeps its words, because our own bar says an icon always has a word and the nine drawn marks are learnt by the word first. Tell me only if you disagree.
11. **Hearing a dua** (asked by the owner on 2026-11-06). Decided by the agent after weighing six options in [listening to a dua](listening_To_A_Dua.md): a second player that lives with the page, the recitation paused and taken up again. One choice inside it is the owner's to overturn: the recitation takes itself up again after the dua when it was playing before.
12. **What the cards show** (the owner's third point of 2026-11-06). The cards follow the reader's own layout and the reader's "Aa" sheet, one set of choices for the reader, the player sheet and the duas. Decided: yes, built.

The questions that wait for the owner are also in [to decide](../../../Live_Working/Owner_Checks/to_Decide.md).

## Not in this direction

The duas of the Sunnah (Z-D6), dua audio (D7), a link from an ayah back to its dua (D3), a notice for the dua of the day (D8) and a search that looks inside the words of the duas stay where [the plan](../plan.md) and the [feature table](../../Descr/Features/duas.md) have them. A public build still waits for the Quran Foundation's yes ([open issues](../../../Live_Working/open_Issues.md)): the redesign changes nothing about that gate.
