# Continue reading

The surah and ayah where the reader stopped, with the page and how far through the surah that is; a tap opens the reader there. The same place and words as the Continue reading card of the main menu. Built 2026-12-19; how every widget is drawn and seen is in [Building a widget](building_Widgets.md).

## Where the code lives

- `shared/.../feature/reader/widget/ReadingWidgetState.kt`: what it says. The place is the reader's saved last position; the surah's names and its page come only from the imported metadata, never typed. Before the first reading it says "Start reading" at the first ayah of Al-Faatiha.
- `shared/src/commonMain/words/en/shared/pages.json` (`SharedPagesText`): "Start reading", "Continue reading", "Ayah 255 of 286" and "Page 42", one wording for the menu card, the All surahs page and the widget.
- `shared/.../navigation/ReaderLink.kt`: `readerLink` makes the link `quran://read/2:255` that the tap opens. A reader already showing that place is not stacked twice (`AppScreens`), so Back does not land on the same page.
- `androidApp/.../widget/reading/` loads the saved position and imported metadata. `design/drawing/personal/` draws it.

## The faces

The strip shows the name and position. The square can show the Arabic name above them. The wide card has room for the page as well. The progress line appears only with a saved ayah and enough height. The editor lets the reader hide the Arabic name or the progress line.

## When it is drawn again

Only when the reader leaves the app (a new position) and after a restart or an update; it has no moment of its own, so it sets no alarm.
