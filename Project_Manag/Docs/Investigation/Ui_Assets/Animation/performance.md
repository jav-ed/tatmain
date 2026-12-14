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

A separate paired check used the same phone, warm-up and sampling window with both modes in a single 27,240,062-byte APK (commit `25781cc`). The [legacy player and the Compose state machine](rive_Playback.md#android-state-machine) perform different work.

| Android 11.17.2 mode | Window frames | Janky frames | Median / p95 (ms) | Process CPU (% of one core) | Process PSS (MiB) |
|---|---:|---:|---:|---:|---:|
| Legacy, seek every frame | 732 | 0 | 6 / 12 | 96.3 | 180.3 |
| Compose, autonomous state machine | 720 | 0 | 6 / 8 | 89.9 | 175.1 |

The difference is too small to attribute to the API from one short sample. Use the [repeat commands](motion_Lab.md#run-it-again) for a new build. Before a production decision, repeat on release builds and slower hardware, measure power and presentation latency directly, and compare APKs with one dependency changed at a time. The demo leaves the [production frame budget](../../../../Live_Working/feature_Queue.md) open.
