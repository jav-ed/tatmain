# How much animation tooling should we build?

**Current assessment, 2026-12-14. Revisit as the artwork evolves.** We are starting with shared Compose drawing code. For a real need to deliver a portable `.riv`, evaluate the [RML to OpenRive workflow](Rive/openRive.md) before writing a compiler. Keep a single editable source per scene.

## Costs on the same brief

Planning ranges for one engineer familiar with this repository, in focused working days. They include the existing prototypes as a starting point. The target is two reusable, script-free scenes of Harbour and Dawn complexity, one with progress controlled by the app. Include reliable playback on Android, automated frame checks, theme inputs where required, a static reduced motion pose, error handling and short maintenance instructions. The artwork already exists. New illustration work, iOS device testing, an editor, scripting, rigging and complete RML compatibility are excluded. These are engineering estimates, not measured development times.

| Route | Estimated effort | What the time buys | Recurring cost |
|---|---:|---|---|
| Extend common Compose Canvas | 4–8 days | 1–2 for shared progress, scaling and caching, 1–3 for adapting the two scenes, 2–3 for controls, reduced motion and checks | Maintain only the drawing primitives reused by actual screens. |
| Draw first in RML and manually recreate in Python | 5–10 days | 1–2 for preview, 2–4 for matching and revising the two scenes in the existing writer, 2–4 for Android integration and comparison | Later edits need two implementations unless the preview is discarded. Our existing Dawn code already does most of the work for that exact scene. |
| Official validation and OpenRive compilation | 5–10 days | 1–2 to pin the toolchain and reject invalid input, 1–3 for source and integration, 3–5 for gesture control, Android checks and regressions | Track two authoring tools, the runtime and supported RML features. One artwork source. |
| Use official inspection JSON with our writer | 9–18 days | 2–4 for the inspection schema, 3–7 for geometry, transforms, tracks and validation, 4–7 for integration and regression fixtures | Own both the CLI compatibility layer and binary writer. |
| Own a restricted RML compiler | 12–25 days | 3–6 for grammar, IDs, defaults and errors, 5–10 for transforms, paths, gradients and tracks, 4–9 for runtime integration and regression coverage | Track RML and binary changes ourselves. Unsupported input must stop the build. |

The ranges overlap. The biggest uncertainty for Rive is controlling progress with the current API. The [modern player](Rive/playback.md) played and paused an autonomous loop. It has no general absolute seek for a state machine. Driving a pose with a binding needs a separate proof. If that requires an unsupported feature, re-estimate before expanding the compiler. Full editor compatibility would be a separate, multi-month project with no defensible upper bound from these tests.

## Why Compose starts ahead here

The app already has [motion durations and transition specs](../../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/motion/Motion.kt), a [reduced motion signal](../../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/motion/ReduceMotion.kt), a [30 Hz background clock](../../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/backdrop/SceneClock.kt), [scene layers](../../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/scene/SceneBackdrop.kt) and [cached paths](../../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/scene/pictures/drawn/DrawnShapes.kt). Reuse those. A slider can supply progress directly. An ambient scene can use the clock. A static illustration needs no clock at all.

A useful first boundary is a drawing function taking progress from 0 to 1, a palette and the available size. Cache paths and brushes when the art or palette changes. Keep gestures, accessibility descriptions, pause and visibility in the host. Share a helper only after two scenes need it. Keep the existing clock for ambient motion, since it restarts when animation resumes and cannot preserve a scrubber position on its own.

## Evidence and limits

- A desktop Kotlin prototype using common Compose `DrawScope` operations rendered all 121 frames of each of three Harbour variants. A 22-line drawing function handled the simple scene. Another 92-line adapter replayed Dawn from the demo's sampled JSON. It uses Dawn's fixed dimensions, channels and sample count. Neither sketch is a general library.
- The [compiler study](Rive/compiler_Notes.md) compared a direct parser, CLI inspection output, manual recreation and OpenRive. The [repeatable Dawn check](Rive/openRive.md) covered the two independent binary encodings in the same web player. The Compose render was visually close. Across 181 frames, the worst frame had 111 of 453,600 pixels differing by at least 20 levels in any RGB channel. This measures a pixel difference, not perceived quality.
- The [phone measurements](performance.md) used the earlier Android-specific Canvas adapter and the Python-written Rive asset. They give useful context on runtime cost. They do not benchmark the new shared drawing sketch, OpenRive output or compiler speed. None of these build-time paths establishes release performance.

## What would change the choice?

For a bespoke background or control that follows touch, use Compose first. For an animation handed between a designer, Android and the web, keep RML as the source if the same file works on each player. Use the official CLI for quick previews and validation. Recreate a preview by hand only when it is disposable. Build our own compiler only after identifying a repeated requirement that OpenRive cannot meet. A custom compiler cannot provide Rive's signing service for embedded scripts.
