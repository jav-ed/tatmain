# The settings pages (N11, 2026-10-22)

*The list of topics, the pages of the topics (translation, view, marks, reading aids, theme, background, text size, fonts, touch and feedback), the page that holds all the reading choices, the home's settings and its starting picture. The versions drawn, the direction and what to know when building ([Navigation N11](linker_Navigation.md)). The reciter's own pages are in [the reciters record](reciters_Page.md).*

## Finding a setting

Open Settings from the gear or from **All settings** in the reader. A reader who knows what to change can search. A reader who is exploring can still see every choice in order, without opening a category or guessing a tab. Each label sits above the current value, including at a large text size.

[SettingsIndex.kt](../../../../shared/src/commonMain/kotlin/com/example/quran/feature/settings/SettingsIndex.kt) owns the groups, names, search terms and destinations together. Add a choice once. Search includes current values and familiar names such as adhan. Keep unavailable actions out of the list and the results. Back from a choice retains the query. **All reading settings** belongs with Reading.

The Settings list and prayer preferences share the faint rosettes in `SettingsPaper`. The paper stays still. It mirrors with the page and uses the theme’s ornament ink. The Home row previews the actual selected scene, fading into a solid surface behind its label. A short movement settles on entry or when that scene changes. Filtering, a new minute or an unchanged Back must not replay it. After editing a reading choice, its changed value briefly uses the primary ink. The preview, switch and portrait have their own feedback. Respect reduced motion throughout.

**Prayer times** opens [first setup](../../Azan/screens.md#first-setup) until a place exists and [prayer settings](prayer_Settings.md) thereafter. The call and calendar sit alongside it.

**About → The name Tatmain** opens the [welcome illustration](welcome_Page.md#replay-and-selection). The searchable row shows the saved scene. Use Replay to watch again or select a different illustration to remember it.

**Appearance → App icon** previews Water drop and Classic before applying the selection. Its value belongs to the [phone](../../Investigation/Ui_Assets/app_Icon_Choice.md). Keep this choice separate from the reading theme.

## Choosing a translation

Reading preferences, Settings and the reader’s **Translations** tab open the same [language sheet](../../../../shared/src/commonMain/kotlin/com/example/quran/feature/translation/TranslationSheet.kt). The row shows the current choice. The old tabs showed only installed languages, which hid the rest of the catalogue on first use.

- **Arabic only** clears the additional lines and selects the Arabic layout. Choosing an edition or enabling a reading aid from that layout shows it beneath the Arabic. **Transliteration** opens independent reading aids. The app preserves the original files, saved IDs, reading order and three-line limit.
- The device language appears once when known. It never changes the selection. Search checks language, edition and translator names. A matching name narrows both the languages and the editions on the next step. Offline choices come from the verified reading list. The [index](../../../../shared/src/commonMain/kotlin/com/example/quran/feature/translation/LanguageIndex.kt) merges the catalogue by ID and keeps transliteration out of translator lists.
- Opening a language lets the reader browse. Choosing an installed edition applies it. Other editions open the [download confirmation](downloads_Pages.md). Only an explicit choice after verification changes what is read. Back restores the previous level and filter.
- Settings retains the controls for ordering and comparing multiple installed editions. A selected reading aid occupies one of those places. Moving a row changes the setting immediately. The names move while the controls keep their places. The raised name briefly takes the accent color.

## Earlier options for the topic pages

Three versions of each, light and Night, with the real palettes (the words are ours; the icons are stand-ins).

| Part | A. Before | B | C | Verdict |
| --- | --- | --- | --- | --- |
| The list | eight groups for eighteen rows (four of them a gold name over one row), "How you read" a row of its own | four groups, a link under the reading choices, no word alone | B's groups with the value at the right and one line a row | **B.** C is short but a value like "Amiri Quran · Figtree · System" or "Saheeh International" does not fit at the right. |
| The translation | chips in three groups | installed languages as tabs | one list of all translations | Replaced by the searchable [language sheet](#choosing-a-translation). |
| A page of switches | dark knob, narrow note, chips, no hairlines | outline and small knob when off, the note across the page, tabs for the speed, hairlines | B with a gold label over each choice | **B.** C's labels name what the titles already name. |
| The cards | a box with a wash | a ring set outside the page, the name under it | no box, the chosen drawing underlined | **B.** It is what the themes already were, so one look serves every choice that is a picture of itself. |

**Original choice for the topic pages.** The rules that came out of it: **a group of one row is no group** (the gold name over a single line is chrome: put the row in the group it belongs to); **a choice among several that is a picture of itself is a page with a ring round it and its name under it, the same for themes, views, line spacings and backgrounds, and the chosen one is told by the ring, a tick or an underline, never by a wash over the picture**; **an answer that adds is a plus in a ring, a choice among several is a ring that fills** (the two are not drawn alike); **a switch that is off is quiet**; **a label never repeats the title of the page it stands on**; **a way to the whole of a list is a link under the list, not a row of its own** ([calendar pages](calendar_Page.md)). Chips stay where the choice is its own specimen: **the Latin fonts are chips, each name set in its own face** ([choice controls](choice_Controls.md)).

## How you read (Aa, 2026-12-13)

A taller sheet still crowds the font samples between the handle and playback. A single list gives each choice room but makes the reader scroll through unrelated controls. **A full page with four tabs** keeps the reader or dua underneath and uses the same controls and saved choices as Settings.

- **Text** shows a live example from the installed text, the sizes and three rows with their current choices. Arabic style, App font and Translation font each open their own list. Back returns to Text, then to the reading place.
- **Layout** puts line spacing beside the arrangement of Arabic and translation. The example sits below both choices so a change in its height leaves the controls in place. In Settings, Reading layout has both controls. Text size also offers line spacing under the rulers so the reader can judge both changes in one preview. The full list shows spacing once.
- **Theme** holds colours and backgrounds.
- **Translations** holds languages and translators. The settings button in the header opens All settings.

Keep the four [navigation tabs](choice_Controls.md#choosing-the-interaction) in place while the panel changes. The new panel starts at the top. Keyboard focus stays on its tab until the reader presses Tab to enter the panel.

Each installed Latin face shows the same words at the size used for its purpose. Translation font uses the imported sample when all the installed faces can set it. Otherwise a line of interface copy demonstrates the Latin letters. Optional faces need a verified download before they can show a sample. The app never labels a substitute face as the requested one.

## Gotchas

- **A flow row does not make equal cards.** `FlowRow(maxItemsInEachRow = 2)` with `weight(1f)` sizes each child by its natural width first: the two cards whose lines were longest did not fit two to a row and each took a whole row. A grid of equal cards is rows of `chunked(n)` with `weight(1f)` and a spacer for each missing one (as `ThemeGrid` does).
- **A trailing lambda binds to the last parameter.** `TabsSection(title, labels, selected, onSelect, modifier)` takes the callback by name (`onSelect =`), or the lambda is read as the modifier.
- **The driver draws one Urdu letter badly at regular weight** (the heh of a translator's name in a row of body weight is a stroke); the same name in a medium-weight chip was right. It is the fallback font of the desktop renderer, and an Android phone uses its own system font: look at it on a phone.
