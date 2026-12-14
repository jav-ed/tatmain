# Animation performance on the Galaxy S24+

**2026-12-14 · SM-S926B, API 37, 1080 × 2340, dark appearance, arm64 debug.** Compose had the lowest process CPU and PSS for Dawn in this run. Compottie took the most CPU. Rive had the smallest packaged illustration and the largest process PSS among the three 2D players. The 3D journal has a different workload.

## Four players

One warm sample per player, four seconds to settle followed by twelve seconds of playback. The [probe](../../../../../Code/Development/Device_Checks/MotionLab/measure.py) starts each in a fresh process, with only the selected scene on screen. Every process still loads the common artwork, including the parsed Lottie composition. The three dawn views have identical dimensions. Filament draws a different scene and is included for context.

| View | Window frames | Janky frames | Median / p95 (ms) | Process CPU (% of one core) | Process PSS (MiB) | Asset in APK (bytes) |
|---|---:|---:|---:|---:|---:|---:|
| Compose | 734 | 0 | 13 / 15 | 80.8 | 118.8 | 90,887 |
| Compottie | 731 | 0 | 21 / 24 | 146.7 | 127.6 | 136,600 |
| Rive | 734 | 1 | 6 / 12 | 104.6 | 181.2 | 54,880 |
| Filament | 425 | 1 | 8 / 10 | 82.9 | 203.5 | 582,216 |

- **Timing.** Android `dumpsys gfxinfo` reports the app window. Rive and Filament render into textures on separate native paths. The window counts and percentiles cannot establish their actual presentation rates or total GPU times. Do not rank the four engines by this column.
- **Cost.** CPU is process user and system time from `/proc` divided by elapsed time. Multiple threads can exceed 100%. Proportional set size (PSS) is a snapshot from `dumpsys meminfo`, including a share of shared pages. Neither measures battery drain. Pause freezes the timeline but the legacy Rive view can still render the same pose.
- **Package.** The original four-player arm64 debug APK (commit `80636ff`) was 27,171,306 bytes. The last column is the compressed size of the artwork alone. Rive's native library adds 6,522,176 bytes in this APK. The three Filament libraries occupy 6,479,512 bytes. These counts exclude shared native dependencies and DEX. A production APK size delta requires separate shrunk builds.
- **Scope.** This is a feasibility check on one phone. Release builds, sustained thermal and battery cost, low-end hardware, accessibility services, large type, light appearance, RTL, independent iOS playback and production integration remain unverified.

## Two Rive playback paths

A separate paired check used the same phone, warm-up and sampling window with both modes in a single 27,240,062-byte APK (commit `25781cc`). The [legacy player and the Compose state machine](Rive/playback.md#android-state-machine) perform different work.

| Android 11.17.2 mode | Window frames | Janky frames | Median / p95 (ms) | Process CPU (% of one core) | Process PSS (MiB) |
|---|---:|---:|---:|---:|---:|
| Legacy, seek every frame | 732 | 0 | 6 / 12 | 96.3 | 180.3 |
| Compose, autonomous state machine | 720 | 0 | 6 / 8 | 89.9 | 175.1 |

The difference is too small to attribute to the API from one short sample. Use the [repeat commands](motion_Lab.md#run-it-again) for a new build. Before a production decision, repeat on release builds and slower hardware, measure power and presentation latency directly, and compare APKs with one dependency changed at a time. The demo leaves the [production frame budget](../../../../Live_Working/feature_Queue.md) open.


## Stillwater prototype

**2026-12-14 · Galaxy S24+ debug builds.** The animated full-screen landscape missed window deadlines. Two 12-second sunset probes reported 102 of 535 and 290 of 348 janky window frames on different revisions. The later terrain-cache build also showed missed deadlines in a live window sample. The cache alone did not establish smooth playback. The differing frame counts and debug overhead make these observations unsuitable as a release benchmark or a ranking of the individual changes.

The [landscape probe](motion_Lab.md#run-it-again) is separate from the Dawn comparison. Stillwater fills a larger canvas and has more moving elements. A paused interactive landscape kept the same artwork pixels across two phone captures. The reduced-motion layout check also held its pose at one second in narrow, wide, enlarged and right-to-left layouts.

## Tatmain backgrounds on Android

### Illustrated Home

**2026-12-14 · Galaxy S24+, Battery Saver on.** The installed release-check APK `25174f4ed8af` uses Stillwater with a breeze and a painted sunset before a place is chosen. It adds the flock, wisps and lights over the water. In two 12-second samples of this Home window, Android counted 123/327 and 26/334 frames past deadline. Median time was 13 ms in both, p95 was 22 and 20 ms. The slow draw command counts were 83 and 8. Both runs had zero slow bitmap uploads. A third sample lost focus and was discarded.

The new scene missed more deadlines than the earlier preview in the short samples below. Profile draw commands with individual animated layers disabled in turn before attributing the difference to any particular layer. Use the same place, device power mode and foreground window throughout.

### Optimized Android check

**2026-12-14 · Galaxy S24+, Battery Saver on.** The shrunk `releaseCheck` build ran under the separate preview ID, with the debug signing key. The first measured APK’s SHA-256 starts with `27b947a54051`. Each Home run lasted 12 seconds. The reader runs started at the same position, each with four 512 ms upward drags and one second to settle. Android counts window frames, including those between gestures.

| Surface | Late frames in runs A and B | Median (ms) | 95th percentile (ms) |
|---|---|---|---|
| Stillwater Home, breeze, no location | 2/311 and 2/316 | 11 and 12 | 14 and 14 |
| Reader, Plain | 6/206 and 5/207 | 8 and 8 | 16 and 18 |
| Reader, moving Stillwater | 7/267 and 6/268 | 8 and 7 | 15 and 15 |

The two reading choices had similar timings here. Stillwater submits more frames. The samples do not establish which uses less power. The release-check build is a local performance probe, separate from a signed release for distribution.

### Interactive preview and Home check

On the revised release-check APK (`9c096c4e23a0`), Home with Stillwater selected had 5 late frames out of 317 in 12 seconds, with a median of 12 ms and p95 of 15 ms. This measurement predates the new illustrated Home. A hidden preview process added no frames in the seven-second check on the preceding build.

Explore Stillwater at sunset is heavier. Caching the clouds, meadow, steady sky, trees and highlights lowered the median from 31 ms to 17–18 ms and p95 from 36 ms to 22 ms. Android still flagged 222/317 and 194/319 frames late. Pause produced zero new window frames in three seconds and Play resumed the scene.

The installed Tatmain release-check build (`49e6573996da`, 2026-12-14) shows Explore in the same window and restores the picker state on return. It crops the illustrated layers, limits the gradient draws and batches firefly light. Two 12-second sunset samples on the Galaxy with Battery Saver on had medians of **9 and 13 ms**, p95 of **19 and 21 ms**, and **66/330 and 105/325** frames late. The full viewer still misses deadlines, so keep its effects opt-in. The second sample had 86 slow drawing command submissions. Investigate render-thread work before adding more detail.

### Following a recitation

On the Galaxy with Battery Saver on, the preview build `9c096c4e23a0` used the local recording and timing file for surah 30 from the default reciter. Android reported an active media session throughout. The selected row advanced and the reader followed it. Four manual swipes moved away from the playing position and the return control appeared. The player kept advancing. No volume or power setting changed.

| Moving Stillwater | Late frames | Median / p95 |
|---|---|---|
| Automatic follow-along, 12 seconds | 6/352 | 10 / 15 ms |
| Four manual drags during playback | 5/267 | 8 / 16 ms |

These are window timings. They do not measure audio underruns, power consumption or extended playback.

### Debug measurements

**2026-12-14 · Galaxy S24+, Battery Saver on, debug APK in a separate app sandbox.** These are short whole-window samples with a 16.7 ms frame interval. The ambient clock updates at most 30 times per second. Its slower cadence does not extend an Android frame deadline.

| Surface | Window sample | Median / p95 | Observation |
|---|---|---|---|
| Home, Stillwater with breeze, no location | 8 seconds, 218 frames | 13 / 17 ms | 33 late frames with cached strips, compared with 203 of 220 at 23 / 26 ms when replaying the recorded vector layers. |
| Same Home, warm repeat | 12 seconds, 320 frames | 15 / 17 ms | 92 late frames. The improvement is useful, but the result varies. |
| Reader, Plain | Four upward drags, 192 frames | 11 / 36 ms | 15 late frames. |
| Reader, Stillwater | Same starting position and four drags, 250 frames | 10 / 32 ms | 16 late frames. A moving background also draws between drags. This does not establish a speed advantage. |

The interactive viewer keeps the full meadow. Home draws fewer plants at the edges, with separate strips for terrain, highlights and trees. Recording the paths once helped the UI thread, but the render thread still had to replay them. Caching the illustrated pixels brought its median sync-to-swap interval down from about 11 to 2 ms in the sampled windows. With Tatmain Motion in front, the hidden preview process added no window frames over seven seconds.

[ReaderBackgroundContrastTest](../../../../../shared/src/jvmTest/kotlin/com/example/quran/core/design/backdrop/ReaderBackgroundContrastTest.kt) renders all four page treatments with the reader veil. The lowest contrast sampled for primary ink across 11 themes at 360 × 780 was 12.4 for Plain, 10.6 for Pattern, 9.6 for Olive grove and 10.1 for Stillwater. This checks primary ink on the page, excluding highlights and secondary controls.

For a repeat, select the same scene and let the first-use hints finish. The [background probe](../../../../../Code/Development/Device_Checks/Performance/background_frames.py) checks the focused package and process, resets [phone frame counters](../../../../../Code/Development/Device_Checks/Performance/phone_frames.py) and reports the power state, timings and memory. Run `uv run Code/Development/Device_Checks/Performance/background_frames.py --package <application-id> --seconds 12`. On the 1080 × 2340 test phone, replace `--seconds 12` with `--scroll` only with the intended reader page open. This moves the reading position. Use the same power state, location, gesture timing and APK for comparisons. The [device budget](../../../Descr/Features/Open/Platform_And_Quality/device_Proof.md) still needs sustained runs across devices. These samples do not cover iOS.

## Welcome illustrations

The [signature scenes](../../../Design/Navigation/welcome_Page.md#the-greeting-and-the-name-tatmain) use common Kotlin and the existing fonts and drawing engine. Keep review clips outside the app. Measure two builds of the same Android variant with the same resources, compiler and shrinker. The cost of the scene selector and playback controls is shared. A count of Kotlin source bytes is useful for source maintenance, but it does not measure the installed program.

Run [package_sizes.py](../../../../../Code/Development/Package_Size/package_sizes.py) with `uv run`. Give the first APK and `--json before.json`, then the second APK and `--compare before.json`. In the comparison, negative savings indicate an increase. `dex.bytes` and `dex.zip_bytes` describe the compiled code before and after archive compression. The APK delta also includes alignment, profiles and signing data. Use the same build configuration for both files.

**2026-12-14 · Android release-check.** In the earlier single-page welcome build, with the same resources and release shrinker, the three illustrations, selection and replay increased the APK from 8,709,044 to 8,741,812 bytes (+32 KiB, 0.38%). All DEX files together grew by 44,072 bytes before compression and 28,817 bytes in the archive. This measurement predates the separate reading preferences step and the revised loading screen. The figure does not predict the exact size of a fourth illustration or its frame time.
