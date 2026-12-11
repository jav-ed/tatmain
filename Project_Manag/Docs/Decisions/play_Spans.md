# Decision: playing a page or a juz (feature A8)

**Status (2026-10-21):** the agent's choice after weighing the options below, owner may overrule. The owner asked for options first on anything complex, with a mix allowed and one building block per part. A page or a juz is the one piece of A8 that was left because it crosses surahs, and the player knew one surah at a time (state, queue and files all count ayat inside one surah). Where it stands and what it does: [Audio player](../Descr/Features/Audio_Player/linker_Audio_Player.md), row A8.

## The parts and the options

**1. What a "page" or "juz" is for the player**

| Option | For | Against |
| --- | --- | --- |
| a list of every ayah | the simplest idea | up to about 700 refs for a juz, and it is cut by surah again before it can play |
| **a list of parts, one per surah (chosen)** | a part is exactly what the player already plays (a surah and a run of ayat inside it), small, easy to test | none worth naming |
| only a start and an end | smallest | every user must cut it by surah again, so the cutting would be written twice |

The boundaries come from the structure data we already check at start (`pageStarts`, `juzStarts`), so nothing is typed in: `core/audio/PlaySpan.kt`, tested against the imported structure data (numbers only).

**2. How the parts follow one another**

| Option | For | Against |
| --- | --- | --- |
| **play one part, start the next when it ends (chosen)** | the engines (ExoPlayer, AVPlayer, desktop) stay as they are, and iOS cannot be built here so touching it is the costly thing; the same way "go on to the next surah" already works; the reader already follows the player into the next surah | a short gap between two parts, which is a new queue |
| one queue across all parts | gapless | the state counts ayat inside one surah (`queueIndexOf`, `atQueueIndex`), so it needs a queue of places instead of arithmetic, in three engines |
| a mix: the first now, the second only if the gap is heard on a phone | the second can come later without changing anything else, because the state says only "part 2 of 4" | none |

**3. Repeating**: the existing choice "Play a range, a page or a juz: Once, 2×, 3×, 5×, 10×" (it was "Play a chosen range" before) applies to the whole page or juz, as the rounds of the span (a surah alone repeats inside its queue, a span repeats by starting again at the first part).

**4. After the last part**: the player stops, like a range does. What follows a surah (go on, play again) belongs to a surah played whole. A sleep timer that stops at the end of the surah stops at the end of the part that plays.

**5. Moving inside it**: the step buttons stay within the part, and a step past its edge goes into the next or the previous part (the first ayah of the next, the last of the previous). The seek bar over a surah is not shown, and the progress line under the bar card follows the whole span.

**6. Where it starts**

| Option | For | Against |
| --- | --- | --- |
| **two rows in the sheet of a held ayah, "Listen to page N" and "Listen to juz N" (chosen first)** | listening already starts there, the number says exactly what plays (the reader may not show page marks), no new screen | the sheet gets two rows more (it scrolls on small phones) |
| one row "Listen" that opens its four choices | fewer rows | one more tap for the common "from this ayah" |
| a play button on every row of the juz and page lists | listen without opening the reader | a second place to build and keep, wiring through the entries |
| a mix: the two rows first, the lists later, if the owner wants them | the span is the same for both | none |

**7. Voices in one file per surah** (one voice today): a page or a juz needs partial surahs. The bounded-playback implementation below extends this path using the recording's supplied ayah starts and ends. Recordings whose timings were rejected remain whole-only and never substitute whole playback for a requested selection.

## Whole-surah recordings (A8, 2026-10-25)

The owner selected A8 and asked to keep the existing design. Three approaches were considered: a UI timer that stops at a boundary, physically splitting audio files, and explicit native playback clips. **Native clips are chosen:** the limit belongs to the engine and continues to apply with the screen off, while the source file and its timing JSON stay unchanged.

- `AyahTimesParser` retains the source's `end_time` as well as `start_time`. A bounded selection ends at the supplied last end, never an inferred next start. Invalid, overlapping or missing timing data stops the request with its reason. The previously rejected Raad Al-Kurdi timings for surahs 23 and 100 stay rejected.
- A normal whole-surah recording with “Play each ayah: Once” stays continuous, including its opening and natural tail. A range is one continuous clip per range round. Repeating each ayah makes one source-timed clip per ayah, repeated by the engine inside each range or span round. Samples always play once, independent of repeat preferences.
- All engine positions and seeks use **original-file milliseconds**. Android converts those to and from Media3's clip-relative timeline; desktop trims decoded PCM at the requested bounds; iOS uses an exact initial seek and `AVPlayerItem.forwardPlaybackEndTime`, with native item-end notifications for advancing and repeating. iOS remains uncompiled until a Mac is available.
- Switching between continuous playback and repeated ayah slices starts the current ayah afresh. The selected range, completed range/span rounds and paused state remain. A change between two non-Once repeat counts updates the current loop count without rebuilding its queue. A changed range-repeat preference applies to the next selection, as before.
- A reciter change keeps the current ayah, selected range/span, completed rounds and pause across both recording shapes. The full new span is checked before starting any part. Preparing a paused queue uses `playWhenReady = false`; it never briefly plays and then pauses.
- Android headset/notification steps go through the same controller bounds as the app. They refresh the source position before stepping even while the reader's follow-along timer is inactive. Sleep-at-end stops after the current span part; finishing a partial range/span retains its existing stop behavior. An explicitly selected range covering an entire surah keeps the existing after-surah behavior, which the earlier contract test already specifies.
- The player sheet reuses its existing repeat controls for recordings with valid timings. Its existing whole-only explanation applies to the current untimed surah, rather than all recordings stored per surah. No colors, typography, layout or motion were redesigned.

Source ownership: `core/audio/PlaybackController.kt` orchestrates; `core/audio/queue/` holds the request, ready/failed preparation and file/timing composition; `core/audio/engine/AudioClip.kt` owns validated source bounds. Existing files were not moved. The three platform adapters enforce those bounds, and the silent/fake adapters remain simulation tools, not evidence of audible clipping.

API references checked on 2026-10-25: [Media3 clipping configuration](https://developer.android.com/reference/androidx/media3/common/MediaItem.ClippingConfiguration.Builder) for native start/end bounds; [AVPlayerItem](https://developer.apple.com/documentation/avfoundation/avplayeritem?language=objc) for forward-playback limits, exact seeks and item-end notifications. No new library or recording was added.

Regression coverage is justified at 9/10 because an incorrect boundary or lost round silently plays the wrong selection: `BoundedRecordingTest`, the adapted range/span cases, timing-end retention and the existing player-option availability case. The test sources compile; execution stays paused under the owner's standing instruction.

### Still owed

Hearing the cuts and gaps stays in [To hear](../../Live_Working/Owner_Checks/to_Hear.md): the emulator plays no sound, so only the media-session timeline was observed ([how](../Setup/App_Skills/Device_Checks/recitation_Outlives_App.md#bounded-playback-diagnostics-2026-10-25)). Media3's end callback can report a few milliseconds more than the clip's native duration (3,482 and 3,487 ms against 3,460 ms). iOS still needs its first Mac compile and device pass.

## What stays open

- The gap between parts is not measured on a phone yet.
- A player-sheet action to continue with the next page or juz remains a later option. Playback from the Quran lists is already built: [Listening from the lists](listen_From_The_Lists.md).
