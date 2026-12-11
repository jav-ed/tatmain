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

## Not measured, so not changed

Each is a candidate with a reason, none is a finding. They are tracked in [open issues](../../../Live_Working/open_Issues.md) under Deferred, "Speed candidates".

- **The reader list.** Each item of `ReaderList.kt` builds its translation lines (`linesOf`, a new list) and asks `favorites.containsAyah(ref)`, which walks every saved passage (`any { ref in it }`), each time the item is composed. With a few saved passages that is nothing; with hundreds it is a walk per ayah while a long surah scrolls in. The question is what one flick over Al-Baqara costs on the phone: `phone_frames.py --reset`, the flick and a second reading answer it.
- **A baseline profile of our own.** The project has no profile file and no module that makes one (the libraries it uses may bring theirs; that was not looked at). It would let an installed build start and run its hot paths as compiled code from the first minute. The gain is only visible on a release-like build, so the first step is the before-reading on `releaseCheck`; adding the module without that reading would be a guess.
- **The marks of the ruler** (`Ruler.marks`) still make a list per move. It is small next to what was removed and was left alone on purpose; it comes back only if a later reading shows the garbage collector at work during a sweep.
