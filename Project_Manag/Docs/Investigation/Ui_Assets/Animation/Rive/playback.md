# Rive playback on Android and the web

The same original 120,997-byte Dawn file played offline on both targets with no visible Rive splash. This result applies to [our writer](authoring.md) and a single script-free looping animation. The [phone instructions](../motion_Lab.md#run-it-again) cover both Android modes.

## Android state machine

**2026-12-14 · Rive Android 11.17.2.** The [Compose test mode](../../../../../../Code/Development/Design/MotionLab/src/main/kotlin/RivePlayback.kt) loads the same bytes via `rememberRiveWorker` and `rememberRiveFile`. It selects the Dawn artboard and Sky state machine through the result-returning APIs, then passes `playing` to [Rive](https://github.com/rive-app/rive-android/blob/11.17.2/kotlin/src/main/kotlin/app/rive/Rive.kt). On the Galaxy S24+ the sun moved, two paused captures of the illustration had identical pixels, resetting the artboard restored the low sun and Play moved it again. The runtime displayed no visible branding.

The original comparison still uses the legacy adapter because its slider assigns an absolute timeline position, including backwards. The public [StateMachine.advance](https://github.com/rive-app/rive-android/blob/11.17.2/kotlin/src/main/kotlin/app/rive/StateMachine.kt) takes a delta. It does not expose a general seek to an arbitrary point in a state machine's history. Use the modern API for autonomous playback. For a live slider consider authoring a numeric [data binding](https://rive.app/docs/runtimes/android/data-binding) for the desired pose, or draw from progress in Compose. We have not implemented that binding in our writer.

In the [legacy player](../../../../../../Code/Development/Design/MotionLab/src/main/kotlin/Dawn.kt), advancing by zero after a seek left the sun at its original position. A one-microsecond advance on Rive's render thread committed the pose in 11.17.2. Keep this workaround local to the comparison. See the [paired measurements](../performance.md#two-rive-playback-paths).

## Offline web check

On 2026-12-14 the unmodified Canvas Advanced 2.59.0 runtime in Chromium 156.0.8078.79 advanced Sky through 181 frames including the loop boundary. The five sampled captures differed. The check recorded zero network requests and zero rendering errors. The generated file's SHA-256 was `9cd32f48ce3f1bb381531088942879c28eb3f81ba492b8c8eb04eb4ea187a4b4`.

[playback.cjs](../../../../../../Code/Development/Design/Rive/playback.cjs) verifies the two runtime files by SHA-256, loads the animation in offline Chromium, advances the state machine and checks the moving sun and a fixed patch of shore from the first frame through the loop boundary. The browser only supplies the clock and reads back the canvas. A network request, rendering error or missing artwork fails the check.

Run from the repository root. Generation uses the Python standard library. Playback needs Chromium, Playwright Core and the two files `canvas_advanced.mjs` and `rive.wasm` from [the pinned runtime](https://cdn.jsdelivr.net/npm/@rive-app/canvas-advanced@2.59.0/) under `Scratch/Investigation/Rive_Independent/runtime/`. The tools download nothing. The second command uses the local Playwright CLI installation on javPc. Add `--frames` to capture every frame.

```bash
uv run python -m Code.Development.Design.Rive.dawn
NODE_PATH=/usr/local/share/mise/installs/npm-playwright-cli/global/node_modules/.mise/node_modules node Code/Development/Design/Rive/playback.cjs
```

## Other platforms

[Rive-CMP 0.6.0](https://github.com/muazkadan/Rive-CMP/blob/v0.6.0/README.md#platform-support) is an experimental third-party wrapper around the Android and Apple players. Its desktop build covers Apple Silicon Macs only. The [development branch](https://github.com/muazkadan/Rive-CMP#platform-support) lists Linux. Verify the published desktop binaries before depending on it for our Linux preview.

The Android demo uses the official Android runtime directly. Apple playback, accessibility services and reduced motion require target checks before product use.
