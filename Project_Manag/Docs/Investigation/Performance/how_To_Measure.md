# How to measure the speed of the app

*Three tools, one question each. All of them only read or time; none changes the app. Run the one that answers your question before a change and again after it, and keep both outputs: a number without the one before it says little.*

| The question | The tool | The command |
| --- | --- | --- |
| What does one move of a finger on the seek bar of the player cost the main thread, and where does the time go? | the `scrubbench:` step of the offscreen driver, wrapped by `scrub_bench.py` | `uv run Code/Development/Performance/scrub_bench.py --density 1` |
| Which composables can skip a recomposition, and which classes stop the others? | the reports of the Compose compiler, on a throwaway copy of the tree | `uv run Code/Development/Performance/compose_reports.py` (`--overlay FILE...` lays files that are not committed yet over the copy) |
| How does the app run on the phone: the frames since the counters were reset, the memory, how the code was compiled? | `dumpsys` through one read-only script | `uv run Code/Development/Device_Checks/Performance/phone_frames.py` (`--reset` first when one gesture is the question) |

## The seek bar timing

`scrub_bench.py` opens the player sheet on Al-Baqara in the offscreen run and drags the bar to and fro, two ways: **coarse** (a finger on the bar, about three ayat a move) and **fine** (a finger 64 dp above it, one ayah a move). It prints, for the cold sweep and the warm ones, the time of a move, the memory allocated for each, the collections of the garbage collector, and a sample of where the thread was. Read these lines first:

- **"a move without the drawing into Skia".** The test host draws the whole window on the CPU, which is 77 to 95 % of a move there and is the GPU's work on another thread on a phone. What is left (composing, measuring, shaping text, our own code) is the work the main thread of a phone has too; it is the number to compare.
- **`--density 1`** takes most of the drawing out (a window of 360 by 780 pixels instead of 720 by 1560, a quarter of the pixels), so the work that matters is a larger part of what is timed and a change shows plainly. The default density is the one of the pictures.
- **"allocated per move"** and **the collections** show garbage: a move that allocates a lot makes a phone collect often.
- **Run it three times when the question is time (2026-11-07).** The garbage of a move is the same to 0.3 KB from run to run, so it is the firm number. The times are not: the warm sweeps of one run differed by up to 20 ms and the means of three runs of the same code by up to 9 ms, because the processor is shared with the other sessions' builds. Quote the middle run with the lowest and the highest, and do not call a difference of a few milliseconds between two single runs a finding.
- **The moves of the test come every 30 to 40 ms of real time,** and a finger every 8 to 16, so a finger asks for more of everything a move drives than the test does. A change that saves work for each move saves at least what it shows here.
- The numbers are those of this machine's JVM, warm and with a fast processor. They compare one version with another; they promise nothing for a phone. The page behind the bar changes with the ayah, so a sweep over long ayat costs more than one over short ones: compare runs of the same sweep.

What was found, and what it led to: [the cost of a move](scrubber_Cost.md).

## The Compose reports

A composable that can skip is not run again when its inputs are equal; one that cannot is run at every recomposition of its parent. `compose_reports.py` compiles the JVM target of the shared module in `Scratch/Perf/Worktree` (a git worktree of HEAD, so the build folders of the other sessions are untouched: the compiler options would otherwise change for everyone) and prints how many composables are skippable and which classes the compiler counts as unstable. The full lists are in `Scratch/Perf/compose_summary.json`.

Three things found the hard way (2026-11-06): the compile must really run (`--rerun --no-build-cache`; from the build cache or as up to date it writes no reports and the script stops), the copy needs the assets and the provider copies pointed at (the build looks for them beside the repository folder, and beside the copy there are none), and a copy of HEAD does not hold what is not committed (`--overlay`).

## The phone

`phone_frames.py` reads `dumpsys gfxinfo` (the frames: how many were janky, the 50th, 90th, 95th and 99th percentile of the time of a frame, the causes the system names, and the same for the GPU), `meminfo` and `package` (a debug build compiled `run-from-apk` is interpreted until the code has run hot).

- The counters are those of the whole life of the process. To judge one gesture: `--reset`, do the gesture, snapshot.
- **Which build is on the phone (read-only, 2026-11-07).** `adb shell dumpsys package <package>` names `lastUpdateTime`, the install of the build, and `adb shell ps -A -o PID,STIME,ETIME,NAME` the start of the process; compare them with the time of your last edit (`stat -c %y FILE`). A build installed before the edit is the old code, whatever the screen shows, so a test by the owner on it says nothing yet about the edit.
- A debug build is slower than a release one. For a promise measure a `releaseCheck` build (`assembleReleaseCheck`, the shrunk build signed with the debug key) after `adb shell cmd package compile -m speed-profile -f <package>`; it replaces the debug build on the phone, so ask the owner first.
- **The phone is used by other sessions too.** Read the screen with `device.py texts` before a tap or a swipe, and never install over a build without asking ([AGENTS.md](../../../../AGENTS.md), rule 10, and the [override map](../../Setup/App_Skills/linker_App_Skills.md)).

[The review](linker_Performance.md) holds what these tools showed.
