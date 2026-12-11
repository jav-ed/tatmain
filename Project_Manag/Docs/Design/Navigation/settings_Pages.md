# The settings pages (N11, 2026-10-22)

*The list of topics, the pages of the topics (translation, view, marks, reading aids, theme, background, text size, fonts, touch and feedback), the page that holds all the reading choices, the home's settings and its starting picture. The versions drawn, the direction and what to know when building ([Navigation N11](linker_Navigation.md)). The reciter's own pages are in [the reciters record](reciters_Page.md).*

## Versions drawn

Three versions of each, light and Night, with the real palettes (the words are ours; the icons are stand-ins).

| Part | A. Before | B | C | Verdict |
| --- | --- | --- | --- | --- |
| The list | eight groups for eighteen rows (four of them a gold name over one row), "How you read" a row of its own | four groups, a link under the reading choices, no word alone | B's groups with the value at the right and one line a row | **B.** C is short but a value like "Amiri Quran · Figtree · System" or "Saheeh International" does not fit at the right. |
| The translation | chips in three groups | language as tabs, translators as rows with a ring, the extra ones as rows with a plus | one list of all translations under their language, the extra ones as ticks | **B.** A flat list grows long with every download and loses the question a first run asks (which language do you read). |
| A page of switches | dark knob, narrow note, chips, no hairlines | outline and small knob when off, the note across the page, tabs for the speed, hairlines | B with a gold label over each choice | **B.** C's labels name what the titles already name. |
| The cards | a box with a wash | a ring set outside the page, the name under it | no box, the chosen drawing underlined | **B.** It is what the themes already were, so one look serves every choice that is a picture of itself. |

**Direction: B for all four.** The rules that came out of it: **a group of one row is no group** (the gold name over a single line is chrome: put the row in the group it belongs to); **a choice among several that is a picture of itself is a page with a ring round it and its name under it, the same for themes, views, line spacings and backgrounds, and the chosen one is told by the ring, a tick or an underline, never by a wash over the picture**; **an answer that adds is a plus in a ring, a choice among several is a ring that fills** (the two are not drawn alike); **a switch that is off is quiet**; **a label never repeats the title of the page it stands on**; **a way to the whole of a list is a link under the list, not a row of its own** ([calendar pages](calendar_Page.md)). Chips stay where the choice is its own specimen: **the Latin fonts are chips, each name set in its own face** ([choice controls](choice_Controls.md)).

## The sheet behind "Aa" (2026-11-04)

**What was wrong.** The sheet was the page of all the reading choices in a frame: the ten topics of the settings in the order of the enum (translation, view, marks, reading aids, theme, background, text size, fonts, reciter, touch and feedback), about 3,400 dp of controls in a sheet 560 dp high, with no sign of where one kind ended and the next began. The owner called it an accident.

**The kinds of information in it.** What is shown (view, translation, marks); how the words are set (sizes, line spacing, the faces); the colours and the picture behind the text (theme, background); what the reader does (keep the screen on, focus mode, auto-scroll, vibration); what is heard (the reciter). The first three change the page behind the sheet at once, which is what a quick view switch is for; the last two do not change how the page looks and are set once.

| Option | Verdict |
| --- | --- |
| A. Everything in one list, as it was | Dropped: it is the settings page without its structure. |
| B. Tabs by kind, only what changes the page, "All settings" at the foot | **Chosen.** One screenful or two under each tab, the effect seen behind the sheet, nothing lost: what is not in the sheet is one link away. |
| C. The settings list in a sheet (a row per topic with its value) | Dropped: it opens a page to change one thing, which is what the sheet is there to avoid. |
| D. The three most used controls on one screen, no tabs | Dropped: line spacing, the faces, the extra translations and the background have no home then. |

**Chosen: B.** Three tabs in the order a reader reaches for them: **Text** (text size, which holds line spacing and the sizes of the extra translations, and the fonts), **Theme** (the theme, fixed or following the system, and the background) and **View** (the layout, then the translations). "Aa" is the sign for the size of the text, so the text is the first tab. The controls are the ones of the settings pages ([`TopicControls`](../../../../shared/src/commonMain/kotlin/com/example/quran/feature/settings/reading/controls/ReadingControls.kt)), over the same state, so the sheet and the pages never disagree. A topic that carries the name of its tab drops its own label (Theme under Theme, View under View): a label never repeats the title it stands under. The sheet is as tall under every tab (70 % of the free height, at most 560 dp, 86 % of a short window) so the tabs stay under the finger, and "All settings" is pinned under a hairline at its foot (at the end of the page where the window is too short to keep it in place). **Not in the sheet:** the marks, the reading aids, the reciter and touch and feedback. The reciter is also on the Options page of the player; auto-scroll has its own button in the reader once a speed is chosen. If readers ask for the aids or the marks while reading, a fourth tab "Reading" fits; it is not built.

## Gotchas

- **A flow row does not make equal cards.** `FlowRow(maxItemsInEachRow = 2)` with `weight(1f)` sizes each child by its natural width first: the two cards whose lines were longest did not fit two to a row and each took a whole row. A grid of equal cards is rows of `chunked(n)` with `weight(1f)` and a spacer for each missing one (as `ThemeGrid` does).
- **A trailing lambda binds to the last parameter.** `TabsSection(title, labels, selected, onSelect, modifier)` takes the callback by name (`onSelect =`), or the lambda is read as the modifier.
- **The driver draws one Urdu letter badly at regular weight** (the heh of a translator's name in a row of body weight is a stroke); the same name in a medium-weight chip was right. It is the fallback font of the desktop renderer, and an Android phone uses its own system font: look at it on a phone.
