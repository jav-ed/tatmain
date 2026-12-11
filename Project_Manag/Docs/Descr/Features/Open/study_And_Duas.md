# Open features: Study and duas

These features need approved published material or a curated reference list before implementation can be called ready. Definitions are in [Study tools](../study_Tools.md) and [Duas](../duas.md); sources and licence questions belong to Study data (Quran_Assets, `Project_Manag/Docs/Categories/study_Data.md`) and Duas source (Quran_Assets, `Project_Manag/Docs/Categories/duas_Source.md`). Nothing is composed from memory or machine-translated.

| ID | Unfinished part | State and dependency |
| --- | --- | --- |
| S5 | Tap a word for its meaning, transliteration and root. | Waits for approved word-by-word data and its alignment with the displayed script. |
| S6 / N6 | Other meanings of a word or root, and root/form search. | Later; waits for the owner's lexicon choice and licensed morphology data. |
| S7 | Word grammar explained in ordinary language. | Later; waits for morphology data. |
| S8 | Tafsir by ayah/group, chosen by author and language, available offline. | Later; waits for approved commentary and licences. Asset delivery also uses the download kinds tracked in [Downloads and settings](downloads_And_Settings.md). |
| S4 | Main themes in each surah's introduction. | Waits for an approved dataset. The metadata facts are built. |
| S13 | Letter counts on the surah facts page. | Waits for the owner's rule for what counts as a letter. Word counts and the other facts are built. [Word count decision](../../../Decisions/word_Count.md). |
| S10 | A translator's footnotes as linked notes. | Later; waits for licensed footnote data. |
| S11 | Reasons of revelation with citations. | Later; waits for a licensed source and scholarly review. |
| S12 / N7 | Similar ayat and topic browsing/search. | Later; waits for sourced similarity and topic datasets. |
| D1 / D2 / D4 | The first duas section: Quranic references, categories, opening the exact place in the reader. | Built for our own test builds with the list of Quran.com; a public build waits for our own list (owner, 2026-11-28, deferred), not for a provider ([the plan](../../../Dua/plan.md)). |
| D6 and the redesign (Z-D8 to Z-D15) | Saving and sharing a dua, and the redesign of every page of the section. | Direction chosen on 2026-11-06. Z-D8, the nine emblems, Z-D9, the first page, and Z-D10, a topic, are built (2026-11-06) and wait for the owner's look; the other blocks wait for the owner's yes: [the redesign](../../../Dua/Redesign/linker_Redesign.md). |
| D3 | A link from an ayah back to its dua category. | Later; follows the same approved reference list. |
| D5 | Duas from hadith with source, number and grading where available. | Waits for the owner-approved cited source and wording licence. They are wanted, not excluded from scope forever. |
| D7 | Dua audio. | Later; waits for licensed recordings. |
| D8 | An optional dua-of-the-day notice. | Later; follows the curated list and notification policy. |
| Short duas of ours (Z-S1 to Z-S6) | A small section of the shortest words of remembrance and asking (Subhanallah, Alhamdulillah, Astaghfirullah and their like), our own choice and plain words, each with the hadith that names its worth and a counter; the Arabic wording is pasted by the owner. | Z-S1 and Z-S2 built on 2026-11-06 (the model, the reader, the marking and the check scripts); the paste sheet waits for the owner's Arabic; the screens Z-S3 to Z-S6 are open: [short duas](../../../Dua/Short_Duas/linker_Short_Duas.md). |

The decisions only the owner can make are in Needs from the owner (Quran_Assets, `Project_Manag/Live_Working/needs_Owner.md`), not a second task list here. S1's remaining question is what translations ship, covered under [Downloads and settings](downloads_And_Settings.md); choosing by language, comparing translations and transliteration are built.
