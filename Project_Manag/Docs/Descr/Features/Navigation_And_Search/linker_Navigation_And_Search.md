# Features: Navigation and Search

Finding a place must be faster than thinking about it. The owner's example: you type `2`, then `34`, and you stand at Al-Baqarah ayah 34. This page covers that quick jump, the lists to browse by surah, juz, page or ruku, searching the text, and links that open the Quran at an exact place. Data behind it: metadata (Quran_Resources, `Project_Manag/Docs/Internal/Categories/metadata.md`) (surah names, juz, hizb, page, ruku boundaries), Arabic text (Quran_Resources, `Project_Manag/Docs/Internal/Categories/arabic_Text.md`), translations (Quran_Resources, `Project_Manag/Docs/Internal/Categories/translations.md`), study data (Quran_Resources, `Project_Manag/Docs/Internal/Categories/study_Data.md`).

## Features by topic

- [The quick jump and the lists](jump_And_Lists.md): Typing a reference, and browsing by surah, juz, hizb, page or ruku.
  - N1 Quick jump: Built
  - N2 Surah list: Built
  - N3 Browse by juz, hizb, page, ruku: Built
- [Search](search.md): Searching the Arabic and the translations, the history of searches, and the kinds of search still to come.
  - N4 Arabic search: Built
  - N5 Translation search: Built
  - N6 Root search: Later
  - N7 Search by topic or similar ayah: Later
  - N8 Search history: Built
  - N11 Voice search: Later
- [Moving around](moving_Around.md): Links to an ayah, the way back after a jump, the fast scroll, the ayah slider, moving between surahs and the slides from the home.
  - N9 Deep links: Built
  - N10 Way back: Built
  - N12 Quick scroll: Built
  - N13 Ayah slider in the reader: Built
  - N14 Go to a surah: Built
  - N15 Slides from the home: Built

## Notes for the design

- The quick jump is the entry point most readers use. It sits where a thumb reaches it, and it works from the first launch without any download, because surah names and counts ship with the app.
- A search result always shows the reference (surah name and number, ayah number) next to the text, so a result can be told apart even when the text repeats.
- The search index is derived data. If the index and the text ever disagree, the text wins, and the index is rebuilt from it.
