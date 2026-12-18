# Open features: Reading and search

Unfinished reading and search behavior. Definitions and built parts are in [Reading and views](../Reading_Views/linker_Reading_Views.md) and [Navigation and search](../Navigation_And_Search/linker_Navigation_And_Search.md). All displayed Quran text and translations remain exactly as imported; a derived index or selection never replaces them.

| ID | Unfinished part | State and dependency |
| --- | --- | --- |
| R15 | Word selection and a choice of what copying contains. | Open. Copying a whole selected range is already built under P1 and is not an open task. |
| N4 / R18 | Show Arabic search results in another selected script while keeping every match on the correct imported word. | Waits for an explicit mapping approach. Current search results intentionally use the Madani text; changing the font alone cannot implement this. [Script decision](../../../Decisions/arabic_Scripts.md). |
| R2 / P3 | The 604-page Mushaf reader and a separately remembered page position. | Waits for the source/layout route and its licence. Mushaf pages (Quran_Resources, `Project_Manag/Docs/Internal/Categories/mushaf_Pages.md`). |
| R9 | Tajweed as an optional, separately sourced script with a legend. | Later; waits for an approved dataset. Never recolour or rewrite the base text ourselves. |
| R18 | A second Indo-Pak look using QUL text 566 with Digital Khatt. | Waits for the text licence; AlQuran Neo is the current Indo-Pak style. The permission route is in Needs from the owner (Quran_Resources, `Project_Manag/Live_Working/needs_Owner.md`). Phone acceptance is tracked under [Platform and verification](Platform_And_Quality/linker_Platform_And_Quality.md). |
| R5 / R19 | Further Arabic faces and fonts for the other translation scripts. | Waits for suitable licensed text/font pairs and platform shaping checks. Download delivery is tracked once under [Downloads and settings](downloads_And_Settings.md). |
| N11 | Voice search for a reference or a few words. | Later; needs a platform speech-recognition approach and privacy decision. |
| N5 optional engine | Evaluate complete native substring candidates and relevance before offering or replacing search with milli. | Kotlin stays default. JNI and optional Android download/offline proofs passed, but engine equivalence remains open. [Milli limitations](../../../Investigation/Search/milli_Limitations.md) owns existing `CONTAINS` support, long-key exposure and the next bounded comparison. |

Hiding pause marks (R10) is not an implementation task: those marks belong to the imported text. Separate Arabic/translation line-spacing controls (R6) are also not open; the recorded choice is one shared spacing. Root, topic and similar-ayah search (N6 and N7) share the data work in [Study and duas](study_And_Duas.md). iOS deep links (N9) belong to [Platform and verification](Platform_And_Quality/linker_Platform_And_Quality.md).
