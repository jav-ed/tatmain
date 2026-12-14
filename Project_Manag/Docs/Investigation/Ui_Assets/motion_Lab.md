# Tatmain Motion on Android

**2026-12-14 · Galaxy S24+ (SM-S926B), Android API 37, 1080 × 2340, dark appearance.** All four players rendered on the physical phone. The [demo](../../../../Code/Development/Design/MotionLab/) is a standalone arm64 debug application, `com.javedab.motionlab`. It shares the Gradle wrapper and version catalogue with Tatmain. It has no Internet permission, accounts, remote assets or access to Tatmain's data. It adds no dependencies to the product.

## What to look for

Tap a small landscape to see it enlarged. Play or pause all scenes, then drag the timeline to compare the sun, its reflection and the stars. Reset returns to the closed journal and low sun. Halfway through, the journal is open and the sun is high. Drag the journal horizontally to change the camera angle independently of time.

The three 2D views use the same [original artwork](../../../../Code/Development/Design/Rive/dawn.py), the same sampled keyframes and one six-second clock. The [generator](../../../../Code/Development/Design/MotionLab/art/dawn_formats.py) writes all three files. The views agreed on the main shapes and motion at the start and near the midpoint. This is a visual comparison. Different rasterizers and display queues can produce small edge and timing differences.

| Player | What we exercised | What matters for adoption |
|---|---|---|
| Compose Canvas | Kotlin caches paths and gradients, interpolates the samples and draws through Android's native canvas in a Compose drawing pass. | No extra player. This particular drawing adapter is Android-specific. |
| Compottie 2.3.3 | Kotlin extracts the named animation JSON from our dotLottie archive and hands it to Compottie's painter. | The archive has a single self-contained vector illustration. This checks timeline playback, without testing dotLottie state machines, expressions or external assets. |
| Rive Android 11.17.2 | The [independent writer](../../../../Code/Development/Design/Rive/writer.py) produced exactly the same bytes as the offline web check. The unmodified Android runtime played them without a visible logo. | The demo uses the deprecated linear animation API for direct seeking. On this version a zero time step left the sun at its original position. A one-microsecond advance after each seek made the new pose visible. Evaluate the current state machine API before shipping. |
| Blender 5.2.1 and Filament 1.81.2 | An original [journal](../../../../Code/Development/Design/MotionLab/art/book.py) with a rigid hinged cover. Filament samples the GLB action and Kotlin controls the camera. | Set the Principled BSDF inputs directly. Viewport colors alone exported six identical gray materials. Check the exported base colors and the model on the phone. This exercise covers rigid motion, leaving cloth, skeletal animation and texture cost open. |

## Device measurements

One warm sample per player, four seconds to settle followed by twelve seconds of playback. The [probe](../../../../Code/Development/Device_Checks/MotionLab/measure.py) starts each in a fresh process, with only the selected scene on screen. Every process still loads the common artwork, including the parsed Lottie composition. The three dawn views have identical dimensions. Filament draws a different scene and is included for context.

| View | Window frames | Janky frames | Median / p95 (ms) | Process CPU (% of one core) | Process PSS (MiB) | Asset in APK (bytes) |
|---|---:|---:|---:|---:|---:|---:|
| Compose | 734 | 0 | 13 / 15 | 80.8 | 118.8 | 90,887 |
| Compottie | 731 | 0 | 21 / 24 | 146.7 | 127.6 | 136,600 |
| Rive | 734 | 1 | 6 / 12 | 104.6 | 181.2 | 54,880 |
| Filament | 425 | 1 | 8 / 10 | 82.9 | 203.5 | 582,216 |

- **Timing.** Android `dumpsys gfxinfo` reports the app window. Rive and Filament render into textures on separate native paths. The window counts and percentiles cannot establish their actual presentation rates or total GPU times. Do not rank the four engines by this column.
- **Cost.** CPU is process user and system time from `/proc` divided by elapsed time. Multiple threads can exceed 100%. Proportional set size (PSS) is a snapshot from `dumpsys meminfo`, including a share of shared pages. Neither measures battery drain. Pause freezes the timeline but Rive's view can still render the same pose.
- **Package.** The installed, hash-verified arm64 debug APK was 27,171,306 bytes. The last column is the compressed size of the artwork alone. Rive's native library adds 6,522,176 bytes in this APK. The three Filament libraries occupy 6,479,512 bytes. These counts exclude shared native dependencies and DEX. A production APK size delta requires separate shrunk builds.
- **Scope.** This is a feasibility check on one phone. Release builds, sustained thermal and battery cost, low-end hardware, accessibility services, large type, light appearance, RTL, independent iOS playback and production integration remain unverified.

## Recommendation

Keep Compose for motion that belongs to a control or can be drawn directly. It had the lowest CPU and PSS here. For an illustration supplied as Lottie, Compottie makes sense when the authoring benefit justifies the extra work per frame. Profile an optimized asset first. Rive is feasible for original interactive artwork, with the cost of the native library, maintaining our own binary writer and replacing the deprecated playback adapter. Reserve Filament for objects whose viewpoint or pose the reader can actually change. A fixed animation can be rendered ahead of time.

## Run it again

From the repository root, with the Android SDK, Blender, uv and the Gradle dependencies available, use the [physical phone guard](../../../../.agents/skills/app-skills/Operations/phone_Stays_Awake.md) and select the intended device with `ANDROID_SERIAL` if several are attached. The first command generates all artwork under the demo's ignored build directory. Repeat it after a clean or any art change.

```sh
lab=Code/Development/Design/MotionLab
checks=Code/Development/Device_Checks/MotionLab
bash "$lab/generate.sh"
bash "$lab/build.sh" --offline assembleDebug
uv run "$checks/phone.py" --install --open
uv run "$checks/measure.py"
```

The [phone helper](../../../../Code/Development/Device_Checks/MotionLab/phone.py) installs only the demo for Android user 0 and checks the installed APK hash. The optional measurement switches screens for about a minute and reopens the comparison. Raw measurements go to `Scratch/Investigation/Motion/`. Check the foreground before taking over a phone in use. Download approval for the initial dependencies was specific to this experiment. [UI helper rules](../../Decisions/ui_Helpers.md) apply to new dependencies.
