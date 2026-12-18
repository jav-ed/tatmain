# Compose motion and Lucide icons

Use the shared Compose animation APIs for controls, gestures and small drawings. They let us keep the app's themes, interaction state, reduced motion and accessibility behavior together. See the [product motion plan](../../../Design/Polish/Animations/gaps_And_Plan.md) and [UI helper decision](../../../Decisions/ui_Helpers.md).

## Motion JS equivalents

Checked against the Compose 1.12.1 jars with `javap` and `unzip` on 2026-10-09. A WebView for each animation would add another rendering surface and accessibility boundary. Android animated vector drawables also leave the other targets without a common implementation.

| Motion JS idea | Compose equivalent (all present in the 1.12.1 jars) |
|---|---|
| animate a value to a target with a spring | `animateFloatAsState`, `Animatable` with `spring(dampingRatio, stiffness)` |
| keyframes `x: [0, -1, 2, 0]` with `times` | `keyframes { }` spec |
| variants and states (normal, animate) | `updateTransition` with an enum state |
| repeat forever | `rememberInfiniteTransition` |
| `AnimatePresence` (enter and exit) | `AnimatedVisibility`, `AnimatedContent`, `Crossfade` |
| shared layout between two screens | `SharedTransitionLayout` and `SharedTransitionScope` (marked experimental) |
| path draws itself (`pathLength`) | `trimPathEnd` on a vector `Path` |
| rotate or move one part of an icon | `Group` with `rotate` and `translationX` in a vector painter |
| press and hover feedback (`whileTap`) | the pressed state of the interaction source, plus `graphicsLayer` scale |

The offscreen test clock can advance an animation explicitly in `jvmTest`. Check shared transitions on Apple platforms before depending on the experimental API.

## Small icon movements

Use the [existing SVG pipeline](../svg_Handling.md) and animate only the few marks that benefit from feedback. A composable `rememberVectorPainter` can trim a check mark, fill a bookmark or rotate a group. Building an animated variant of every icon would add ongoing maintenance.

The [animated Lucide project](https://github.com/pqoqubbw/icons) uses React and Motion. Its play icon, for instance, moves horizontally through `[0, -1, 2, 0]` and rotates through `[0, -10, 0, 0]` over half a second. Compose can express the same choreography with keyframes. Follow the [icon rules](../icons.md) and keep applicable notices for reused material.

## A complete illustration

[The phone comparison](motion_Lab.md) draws Dawn with cached paths, gradients and interpolated samples. The Android prototype calls `nativeCanvas` inside a Compose draw pass. Port the drawing operations to common Compose APIs before relying on them in shared screens. The [measurements](performance.md) favor drawing this particular scene directly. They do not predict the cost of a new scene.


## Reusable Canvas motion

**First version, 2026-12-14.** The [shared code](../../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/motion/canvas/) is common Kotlin. The [Stillwater illustration](../../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/scene/stillwater/) and its controls live beside the scene layers. The separate demo supplies its colors and the Compare action. Its [build](../../../../../Code/Development/Design/MotionLab/build.gradle.kts) syncs the shared sources into the generated build folder. Edit the common files, never that copy.

| Component | How to use it |
|---|---|
| `rememberCanvasSeconds` | Read `floatValue` during drawing. A paused scene retains its phase. The reduced motion setting stops the ambient clock. The previous [background clock](../../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/backdrop/SceneClock.kt) shares the timing loop while retaining its restart behavior. |
| `Atmosphere` | Keep one field per seed and particle count. Draw a star field or a shower with rain rings. The caller supplies colors and the height of the sky or water. |
| `WaterRipples` and `drawRipple` | Record touches in fractions of the water area and use the same scene time for drawing. The field keeps the last eight by default. Keep reader gestures and content clearance in the host. |
| [RipplePlayback](../../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/motion/canvas/RipplePlayback.kt) | Use for taps on a surface with no continuous clock. It advances overlapping rings only until the last finishes, preserves a paused ripple and provides a stationary response for reduced motion. |
| [panWithinFrame](../../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/motion/LayerPan.kt) | Move an existing centered graphics layer by a share of its width or height. Uniform extra scale covers the edges. Read the gesture or animation progress inside the layer. Give it the largest share the pan reaches as a fixed `margin`: an extra scale that grows with the pan zooms with the finger and reads as a stretch. |
| `LakeSurface` | Set the waterline and horizontal light position in pixels. Supply reflection and surface colors from the current palette. |
| `cacheStrip` | Record a fixed layer from its top edge downwards inside `drawWithCache`. The pixel budget scales with the height of the strip. Use the live vector draw for camera gestures and changing light. |
| `Parallax` | Normalize a drag against the viewport, then vary travel by depth. Leave vertical input to a scrolling parent unless the scene owns the whole gesture. |
| `fir` and `breeze` | Add a seeded silhouette to a path. Sample a gust across the drawing with a small phase offset per plant. |
| `shootingStar` | Supply endpoints and progress for one streak. A fixed progress gives a static pose. |

The full viewer reuses the same two highlight layers once the light and camera settle. Each cloud keeps a small image of its silhouette. The two sides of the meadow turn around their roots, with the rain, ripples, fireflies and flock drawn independently.

The clock caps ambient updates. It cannot guarantee that a frame meets its deadline. [Measure the complete surface](performance.md#stillwater-prototype) before choosing a production effect.
