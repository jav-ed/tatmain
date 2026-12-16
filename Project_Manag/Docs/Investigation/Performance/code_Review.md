# Is the code written in a performant way, and what about Rust?

*The owner's question (2026-11-06), asked once the ayah scrubber was done and felt good: is our code written in a performant way, should we use Rust instead, and can the Kotlin itself be made faster? What the first look found, what it led to and what nobody has measured yet.*

## The answer in short

- **Nothing found points at the language.** The costs seen were repeated work (the bar and the lens composed again at every move of a finger, the leaving page kept and laid out beside the new one, the same numbers laid out again and again) and garbage (a new object and a new text layout for every move). Both are fixed in Kotlin, by doing the work once: [the cost of a move](scrubber_Cost.md). Text is shaped and laid out in native code already, on the desktop in Skia and on the phone in the text engine of Android, so a Rust version of the app's own code would have had nothing to speed up there.
- **The shipped app has no Rust.** No source file of the app loads a native library (`loadLibrary`, `external fun` and `jniLibs` do not occur in `shared`, `androidApp` or `desktopApp`). Rust is in this repository only as two prototypes of an optional search pack (`Code/Development/Milli_Prototype`, `Code/Development/Milli_Delivery`). The owner's decision stands: Kotlin is the default, and if a crate is ever adopted the binding is handwritten JNI ([Rust interoperability](../../Decisions/rust_Interop.md), [Rust integration](../../Architecture/Rust_Integration/linker_Rust_Integration.md)).
- **The precedent for "fix it in Kotlin first".** Translation search was slow because every query reloaded and re-folded its sources. A cache of fixed size and a folding that stops creating temporary strings took a repeated query over the four bundled sources from 242 ms to 4.9 ms on the desktop (1,512 ms to 8 ms on the emulator) with identical results, without another engine ([translation search fix](../../Research/translation_Search_Optimization.md), the profile before it: [search profiling](../../Research/search_Profiling.md)). The Rust engine was a trial for much larger indexes, not a repair of that: [milli prototype](../Search/milli_Prototype.md).
- **What would make Rust the right answer** is a loop of our own code that a measurement shows hot and that cannot be made cheaper by doing less of it. Nothing measured so far is such a loop. The order stays: measure ([how to measure](how_To_Measure.md)), remove repeated work and allocation in Kotlin, and only then weigh a native module against what it costs to ship, to keep and to prove on iOS.

## What was looked at

| Place | Tool | What it showed |
| --- | --- | --- |
| The seek bar and the lens of the ayah scrubber, and the page of the player sheet behind them | the `scrubbench:` step of the offscreen driver | the cost and the changes: [the cost of a move](scrubber_Cost.md) |
| Every composable of the shared module | the reports of the Compose compiler (`compose_reports.py`) | Of 543 composables, 491 are restartable and every one of them can skip a recomposition; none is restartable and not skippable. All 1,546 lambdas are remembered, none is created anew at each recomposition. 53 classes are counted unstable (the playback controller, the states of the player, the queue and streaming types); with strong skipping, the default of this compiler, an unstable value is compared by identity, so none of them stops a composable from skipping, and a new instance of one only means that the screen reading it is composed again when it really changed. No gap to fix. |
| What playback costs a sheet that stays open | reading `PlayerState` | `PlayerState.Playing` has no position in it: it changes with the ayah, play and pause and buffering, so an open sheet is composed once per ayah and not at every tick of the clock. Read, not measured. |
| The phone as it was (2026-11-06) | `phone_frames.py` | See below. |

### The phone, as a first reading

The owner's phone (Samsung SM_S926B), a debug build with its code interpreted (`run-from-apk`), the counters of the whole life of the process: 19,260 frames, 24.47 % of them janky; a frame took 9 ms at the median, 22 ms at the 90th percentile, 25 ms at the 95th and 53 ms at the 99th; the GPU needed 2 ms at the median and 6 ms at the 99th; the system counted 7,986 frames with high input latency and 2,803 with a slow UI thread. So the main thread and not the graphics chip is where frames are lost. This is a baseline for the next reading and no verdict: a debug build is slower than the one people install, and the counters include everything the phone did since the process began. The reading to compare with is one gesture on a `releaseCheck` build after `speed-profile` compilation ([how to measure](how_To_Measure.md#the-phone)).

## Keeping repeated work out of screens

When a page slows down during a download, check **who reads the changing value** and **how much each read repeats**. A transfer on a worker can still make an entire page run on the UI thread for every progress update. These are the places to reuse (2026-12-14).

- **Catalogue and storage.** Use `DownloadCenter.packsByKind` for categories and `RecitationIndex` for a voice's surahs, unique bytes and juz. These change at registration. `DownloadStates` tracks active requests. Storage and cleanup use `DownloadCenter.installed` from the worker's verified inventory. A pack available through shared files need not own a receipt. Keep receipt reads out of composition.
- **Reading.** Call `rememberSavedAyahs` once above the rows. The reader, player and dua cards all use the same lookup. A pinch previews `ReadingSizes` inside the list. Keep the gesture detector on a stable parent outside `TypographyPreview`. A redraw under the fingers can otherwise end the gesture after its first move. Commit on the last finger’s lift and discard a canceled preview.
- **Search.** Use `searchArabicAsync` for keyboard input. Check cancellation between surahs and clear the previous result as soon as the query changes. The selected translation affects the displayed lines only.
- **Moving a picture during navigation.** [SceneCamera.following](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/scene/SceneCamera.kt) reads the physical swipe in the graphics layer. [panWithinFrame](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/motion/LayerPan.kt) keeps the edges covered in both Home and the Settings preview. Changing the landscape camera on every swipe would redraw the lake’s detailed trees and shoreline. Reserve that work for the interactive viewer, where the reader explores the scene. Check both directions, a reversed drag and the settled frame.
- **Live controls.** Read changing values in the smallest visible control. Download bytes belong to the progress row, preview position to `VoicePlayerBar` and seconds to `SleepTimerChoice`. Collecting any of them in the page makes unrelated rows follow the same clock.

Compare the same gesture, data and build conditions using [how to measure](how_To_Measure.md#the-phone). Timing an index lookup alone cannot show whether a frame arrived on time.

## Remaining candidates

These are tracked in [open issues](../../../Live_Working/open_Issues.md) under Deferred, "Speed candidates".

- **The reader list.** `ShownTranslations.linesOf` builds a list per visible item. Measure a flick over Al-Baqara before deciding whether caching those lists is worth the memory.
- **A baseline profile of our own.** The project has no profile file and no module that makes one (the libraries it uses may bring theirs; that was not looked at). It would let an installed build start and run its hot paths as compiled code from the first minute. The gain is only visible on a release-like build, so the first step is the before-reading on `releaseCheck`; adding the module without that reading would be a guess.
- **The marks of the ruler** (`Ruler.marks`) still make a list per move. It is small next to what was removed and was left alone on purpose; it comes back only if a later reading shows the garbage collector at work during a sweep.
