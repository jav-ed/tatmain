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
