# Go to a surah

One sheet for moving between surahs, with two doors. Built 2026-12-11; the owner's word on the look is open ([to look at](../../../Live_Working/Owner_Checks/to_Look_At.md)).

## What was wrong

Moving to another surah from the reader meant going back to All surahs. The player's page had rows for the previous, the next, the next Meccan and the next Medinan surah, and two of them often led to the same surah.

## Two doors, one verb each

| Door | What a choice does | The line under the title |
| --- | --- | --- |
| The name of the surah on the reader's top bar (a small arrow beside it) | **Opens** the surah to read and plays nothing | "You are reading 36. Yaseen, revealed in Makkah" |
| The row "Go to a surah" on the player's page "Go to" | **Plays** it, and the sheet is the player again | "You are listening to ..." |

The previous and next surah rows stay on the player's page, where one tap plays.

## What is on it

- **Next surah**, with its place of revelation, and **Next from** the other place. The two rows never name the same surah. Both follow the order of the Quran and do not go round to the start: after the last of a place the row says "None after 110", and at 114 one row says it is the last.
- **The rail** of all 114: a hairline with the surahs revealed in Madinah as small gold stretches, and a legend with their count. The round buttons go one surah at a time. A drag raises a dark lens with the number, the name, the place, the count of ayat and the surahs around; going up from the rail steers finer, as on [every seek bar](ayah_Scrubber.md). A tap picks the surah under it.
- A finger or a round button only **shows** a surah. Under the rail one button then opens or plays it, "Stay on ..." goes back, and a small ring keeps the place of the surah you are in. The buttons' room is kept while there is nothing to choose, so the sheet does not grow under a finger that taps a round button twice; until then it holds the ends of the scale and a quiet "Slide to see any surah", so the room is not a gap and the rail teaches itself.
- **All surahs** at the foot.

## Makkah and Madinah

The app says **Makkah** and **Madinah** wherever it shows where a surah was revealed (owner, 2026-12-11). The Tanzil metadata says `Meccan` and `Medinan` and is read as it is; our word is `RevelationPlace.placeName`.

## Options weighed

| Version | Verdict |
| --- | --- |
| A. Keep the player's page and rearrange its rows | Dropped: the reader still has no way on |
| B. A rail of all surahs on the player's page, with the place as a filter | Dropped as a page of its own; the rail went into the sheet, without a filter |
| **C. A sheet opened by the surah's name** | **Chosen**, with a second door on the player's page and the verb set by the door |
| D. All surahs with the place as a filter | Dropped here: it belongs to the page of all surahs, not to a quick move |

## Where the code is

`feature/surahsheet/`: `SurahSheet`, `SurahDoor`, `surahChoices` and the rail in `rail/` (`SurahRail`, `RailTrack`, `SurahLens`). The reader and the player cannot import it (features never import each other): `entries/QuranEntries.kt` hands it to the reader, `App.kt` shows it in the player's sheet. The row of both pages is `core/design/components/rows/JumpRow.kt`.
