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

- **Home swipes (2026-12-16).** From Home on a portrait test phone, run `uv run Code/Development/Device_Checks/Performance/background_frames.py --device SERIAL --package com.javedab.tatmain --home-swipe left`. Check the destination, return to Home, then repeat with `right`. Compare identical backgrounds, motion settings and build types. The first opening includes destination setup. Measure repeat visits separately.
- **A hitch on entry or a slow background (2026-12-16).** Add `--detail` to the Home swipe command for the longest individual frames. Repeat with `--seconds 12 --detail` instead of the swipe and leave the phone untouched. Keep the same picture, power mode, build type and player visibility. Compare first entry, later visits and the time just after returning.
  - Android retains only recent frames in `framestats`. Inspect the longest frame even when the 95th percentile looks good. A long delay before input on the next frame can come from the preceding frame. Animation and drawing intervals can include Compose composition and measurement. The last interval includes rendering, queueing and waiting for completion.
  - CPU is the app process’s user and kernel time as a percentage of one core over the sampling interval. Use longer untouched samples for this. CPU and frame time are proxies for work. Measuring energy needs a separate power trace. This option needs readable process counters on the device.
- **Emulator comparisons (2026-12-16).** Check the animator duration scale and let the virtual device finish setup before testing. With the same launcher state, compare repeated samples on the same renderer. A host-rendered emulator can report even steady 16.8 ms frames as late. Use the individual frame stages for diagnosis and confirm actual missed deadlines on the target phone.
- **Downloads and frame delays (2026-12-13).** Run `uv run Code/Development/Device_Checks/Performance/download_load.py --samples 5` on a running debug build with a saved queue. The script compares counts over each interval without touching the screen. A falling queue and sustained process writes together suggest active downloads. Paused and failed requests can also be in the queue, and writes include other disk activity. Compare the same gesture during and after a download. Use the same build and screen, as the lifetime frame counts alone cannot isolate a change.
- The counters are those of the whole life of the process. To judge one gesture: `--reset`, do the gesture, snapshot.
- **Which build is on the phone (read-only, 2026-11-07).** `adb shell dumpsys package <package>` names `lastUpdateTime`, the install of the build, and `adb shell ps -A -o PID,STIME,ETIME,NAME` the start of the process; compare them with the time of your last edit (`stat -c %y FILE`). A build installed before the edit is the old code, whatever the screen shows, so a test by the owner on it says nothing yet about the edit.
- A debug build is slower than a release one. For a promise measure a `releaseCheck` build (`assembleReleaseCheck`, the shrunk build signed with the debug key) after `adb shell cmd package compile -m speed-profile -f <package>`; it replaces the debug build on the phone, so ask the owner first.
- **The phone is used by other sessions too.** Read the screen with `device.py texts` before a tap or a swipe, and never install over a build without asking ([AGENTS.md](../../../../AGENTS.md), rule 10, and the [override map](../../Setup/App_Skills/linker_App_Skills.md)).

## Dragging the text size ruler

The [ruler check](../../../../Code/Development/Device_Checks/Performance/text_size_drag.py) uses a disposable debug install. In a separate source export under `Scratch/`, set `tatmain.applicationId` and the matching `android.package` in `app_skills.toml` to `com.javedab.tatmain.inkpreview`. Build the debug APK there. Leave the Kotlin namespace unchanged.

After warning the owner and checking the phone is awake, install the preview on the primary profile. **Start it once before placing verified reading files in its storage** (2026-12-14). If adb creates `Downloads/` first, the shell owns the directory and saving the queue can fail with `EACCES`. Let the app create the directories and copy only the contents of the verified installation into them. Restart the preview on `settings:textsize` and confirm that the sample and both size controls appear.

Run `uv run Code/Development/Device_Checks/Performance/text_size_drag.py --device SERIAL --apk APK`. It verifies the installed bytes, locates the ruler between its named buttons, warms up once and measures two drags. Keep the device, sample and build type the same on both passes. Avoid capturing the screen during measurement. Remove only the disposable package afterward.

## Scrolling during a transfer

The isolated Android check in `Code/Development/Device_Checks/Performance/Scroll/` compares All surahs at rest and under load. It uses the real pack queue, progress, file writes and publication. A local USB socket supplies synthetic bytes instead of contacting an audio provider. It does not measure internet latency or TLS. It uses a fresh test library, so compare like builds with the same list, phone and display settings.

1. With the owner's agreement, use a fresh source export under `Scratch/` without a Git index. Run `uv run Code/Development/Device_Checks/Performance/Scroll/prepare.py <export>` from the repository root. Build only the disposable debug APK there, with the shared build lock, SDK and absolute asset paths. Verify its package is `com.javedab.tatmain.scrollbench` and that no such installation already exists. The normal app carries no test server or trigger.
2. Warn the owner before driving the screen. Check the phone is awake and unlocked. Install the disposable APK on the primary profile and launch `com.javedab.tatmain.scrollbench/com.example.quran.MainActivity` with `--es start_route list`. Allow ordinary first start to finish. Stop if a system prompt appears.
3. Run `uv run Code/Development/Device_Checks/Performance/Scroll/run.py --device SERIAL --apk APK --out Scratch/scroll.json`. The script verifies the installed APK, warms up the list, checks the foreground before each swipe and measures four windows in idle, transfer, transfer, idle order. Each transfer sends six 16 MiB files at 5 MiB/s over a temporary adb reverse mapping. The test removes its own packs between runs. Leave 512 MiB free on the test device. A nearly full emulator may refuse writes while `df` still reports free blocks (2026-12-13). The script resets only the test app's frame counters. Compare the 95th percentile, late frames and main-thread CPU over the same gestures.
4. Remove only the temporary package after the check. Each run needs a fresh test installation. Preserve both the original and current Tatmain apps.

[The review](linker_Performance.md) holds what these tools showed.
