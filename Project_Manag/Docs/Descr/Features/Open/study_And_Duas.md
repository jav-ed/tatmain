# Open features: Study and duas

These features need approved published material or a curated reference list before implementation can be called ready. Definitions are in [Study tools](../study_Tools.md) and [Duas](../duas.md); sources and licence questions belong to Study data (Quran_Resources, `Project_Manag/Docs/Internal/Categories/study_Data.md`) and Duas source (Quran_Resources, `Project_Manag/Docs/Internal/Categories/duas_Source.md`). Nothing is composed from memory or machine-translated.

| ID | Unfinished part | State and dependency |
| --- | --- | --- |
| S5 | Tap a word for its meaning, transliteration and root. | Waits for approved word-by-word data and its alignment with the displayed script. |
| S6 / N6 | Other meanings of a word or root, and root/form search. | Later; waits for the owner's lexicon choice and licensed morphology data. |
| S7 | Word grammar explained in ordinary language. | Later; waits for morphology data. |
| S8 | Tafsir by ayah/group, chosen by author and language, available offline. | Later; waits for approved commentary and licences. Asset delivery also uses the download kinds tracked in [Downloads and settings](downloads_And_Settings.md). |
| S4 | Main themes in each surah's introduction. | Waits for an approved dataset. The metadata facts are built. |
| S13 | Letter counts on the surah facts page. | Waits for the owner's rule for what counts as a letter. Word counts and the other facts are built. [Word count decision](../../../Decisions/word_Count.md). |
| S11 | Reasons of revelation with citations. | Later; waits for a licensed source and scholarly review. |
| S12 / N7 | Similar ayat and browsing or searching reviewed topics. | Later. Needs approved similarity and topic datasets. [Direct semantic search is shelved](../../../Decisions/translation_Search.md#direct-semantic-search-is-shelved). |
| D1 / D2 / D4 | The first duas section: Quranic references, categories, opening the exact place in the reader. | Built for our own test builds with the list of Quran.com; a public build waits for our own list (owner, 2026-11-28, deferred), not for a provider ([the plan](../../../Dua/plan.md)). |
| Z-D8 to Z-D15 | The owner's look at the redesigned pages of the section. | The blocks are built (2026-11-06 and 2026-11-07): [the redesign](../../../Dua/Redesign/linker_Redesign.md). |
| D3 | A link from an ayah back to its dua category. | Later; follows the same approved reference list. |
| D5 | Duas from hadith with source, number and grading where available. | Waits for the owner-approved cited source and wording licence. They are wanted, not excluded from scope forever. A lead with Arabic, grade and collection but no number: Quran_Resources, `Project_Manag/Docs/External/Providers/Collections/islamic_Content_Association.md` (The hadith file). |
| D7 | Dua audio. | Later; waits for licensed recordings. |
| D8 | An optional dua-of-the-day notice. | Later; follows the curated list and notification policy. |
| Short duas of ours (Z-S1 to Z-S6) | A small section of the shortest words of remembrance and asking (Subhanallah, Alhamdulillah, Astaghfirullah and their like), our own choice and plain words, each with the hadith that names its worth and a counter; the Arabic wording is pasted by the owner. | Z-S1 and Z-S2 built on 2026-11-06 (the model, the reader, the marking and the check scripts); the paste sheet waits for the owner's Arabic; the screens Z-S3 to Z-S6 are open: [short duas](../../../Dua/Short_Duas/linker_Short_Duas.md). |

The decisions only the owner can make are in Needs from the owner (Quran_Resources, `Project_Manag/Live_Working/needs_Owner.md`), not a second task list here. S1's remaining question is what translations ship, covered under [Downloads and settings](downloads_And_Settings.md); choosing by language, comparing translations and transliteration are built.
