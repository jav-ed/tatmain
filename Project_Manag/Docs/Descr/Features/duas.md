# Features: Duas

A section just for duas. The owner's picture: you see the duas, and for a dua that is known to come from a specific place in the Quran there is a link, and tapping it opens the Quran right there. Data behind it: duas source (Quran_Resources, `Project_Manag/Docs/Internal/Categories/duas_Source.md`) (our own list, owner 2026-11-28, not built yet).

Two kinds of dua must be kept apart, because they have different rules:

- **Duas from the Quran.** The dua is an ayah or part of one. Its Arabic text and its translation come from the same verified sources as the reader and are shown exactly as imported. The Quran text boundary applies in full ([Quran text boundary](../../Decisions/quran_Text_Boundary.md)). What we add is only the reference (surah and ayah numbers, and the start and end of the part that is the dua), and our own words around it.
- **Duas from the hadith and other sources.** These are not Quran text. They need a named, cited source for each dua (the collection and the number, with the grading where it exists) and a license that lets us use the wording. They are not added until a source is chosen and the owner agrees. Nothing is written from memory.

| ID | Feature | What it does | Needs | Level | From |
| --- | --- | --- | --- | --- | --- |
| D1 | Duas section | A home for duas in the main navigation. Categories such as morning and evening, sleep, travel, forgiveness, difficulty, family, gratitude. Each dua shows its Arabic, a translation and its source. **Partly built 2026-10-30:** the pages (categories, the duas of a category, one dua with arrows to the dua before and after); missing is the list for a public build. **Our own test builds carry the Quran.com list (2026-10-30); a public build waits for our own list** ([screens](../../Dua/screens.md), [sources](../../Dua/sources.md)). | a duas dataset | Next | Owner |
| D2 | Open in the Quran | On a dua that comes from the Quran, a link "open in the Quran" opens the reader at that exact ayah with the dua part highlighted. The way back returns to the dua ([way back](Navigation_And_Search/linker_Navigation_And_Search.md)). **Built 2026-10-30** as the button "Open in the reader" of the dua page (a passage opens marked, as a saved passage does; a flow test covers the way there and back); it shows only where a list exists. | dua to ayah references | Next | Owner |
| D3 | From the Quran to the dua | In the reader, an ayah that is a dua carries a small mark. Tapping it shows which category it belongs to and opens it in the duas section. | the same references | Later | Added |
| D4 | Quranic duas first | The first release of the section contains only duas from the Quran, because their text and references can come from the verified Quran sources. **Built locally 2026-10-30** with the Quran.com list; public after its yes. | references list | Next | Added |
| D5 | Duas from hadith | Duas from the Sunnah (for example the morning and evening remembrances), each with source and number. | a cited and licensed source, scholarly check | Later | Added |
| D6 | Favorites and sharing | Save a dua, share it with its source, same as ayat ([favorites](Personal_Space/linker_Personal_Space.md)). **Built** (2026-11-06 and 2026-11-07, with [the redesign](../../Dua/Redesign/linker_Redesign.md)); it is in the builds that have the duas (D1). | none | Next | Added |
| D7 | Dua audio | Hear the dua recited. | licensed audio | Later | Added |
| D8 | Dua of the day | An optional daily notification with one dua. | notifications | Later | Added |

## Where the list comes from

The Quranic duas get **our own list** (owner, 2026-11-28, deferred): our own selection of passages, categories and titles, with Quran.com and other lists only as witnesses, never copied, and checked by the owner before it is public. The duas of the Sunnah need one chosen source and its yes. Evidence, plan, file tree and building blocks are in the topic [Duas](../../Dua/linker_Dua.md). See also Needs from the owner (Quran_Resources, `Project_Manag/Live_Working/needs_Owner.md`).
