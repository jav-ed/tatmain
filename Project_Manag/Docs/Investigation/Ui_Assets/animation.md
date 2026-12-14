# Animation: Lucide animated, Motion JS and what we use instead

*Checked 2026-10-09 with `gh`, the Compottie and Rive repositories, and the Compose 1.12.1 jars (`javap` and `unzip -l`). The owner asked about animated Lucide icons, whether Motion JS has something comparable in our world, and whether JavaScript can be used directly. This page lists every option, compares them and ends in the choice.*

## The short answer

- **JavaScript directly: no.** Our screens are Compose, not a web page. The only way to run Motion JS would be a WebView per animation, which is heavy, cannot be drawn into a Compose layout cleanly, and is hard to make accessible. Dropped.
- **Something comparable to Motion JS: yes, it is built in.** Compose's animation library covers the same ground with a spring, keyframe and transition model, and it is shared across Android, iOS and desktop. No dependency.
- **Lucide animated: we can recreate the few moments we want.** The project behind it only exists as React and Motion code, but its animations are small sets of numbers that we can write down in Compose.

**Phone comparison (2026-12-14).** [Tatmain Motion](motion_Lab.md) compares Compose, Compottie and Rive with the same illustration and timeline, plus an interactive Blender model in Filament. It covers the device measurements, limits, source and how to repeat the comparison. The production choice stays unchanged.

## The options side by side

| # | Option | Android + iOS | Dependency | State | Verdict |
|---|---|---|---|---|---|
| A | Compose animation APIs | yes | none, ships with Compose | part of Compose 1.12.1 | **Chosen** |
| B | Animated vector icons by hand (trim path, rotate) | yes | none | in the 1.12.1 jars | **Chosen for icon moments** |
| C | Lottie with Compottie | yes | one library | v2.3.3, 2026-10-05; iOS issues open | **Shelve** |
| D | dotLottie for Android (asked again 2026-10-10) | **Android only** | library plus native `.so` | v0.16.0, 2026-08-13; no KMP module | Drop |
| E | Airbnb Lottie | **Android library** | library | v6.7.1, 2025-10 | Drop |
| F | Rive | native players or experimental Rive-CMP wrapper | MIT runtimes | [Independent file playback](#f-independent-rive-files) verified on web and [Android](motion_Lab.md) | Research only |
| G | Animated vector drawables | **Android only** | none | listed in KMP docs as Android-only | Drop |
| H | WebView with Motion JS | yes, clumsily | a JS runtime page | n/a | Drop |

## What Motion JS gives and what carries it over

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

Compose also tests animation without waiting: the test clock moves time by hand, so a motion can be checked in `jvmTest` with the offscreen driver.

## Each option with its evidence

### A and B. Compose itself and animated vectors: chosen

- Nothing to install, nothing to update, one behaviour on all targets. The app already animates the player sheet and the reader backgrounds this way.
- The icon pipeline in [SVG handling](svg_Handling.md) produces vector code. A vector painter can be built from composable code (`rememberVectorPainter` with a content lambda, and `Path` and `Group` composables) so one small animation per icon is a few lines, for example the draw-on of a check mark, a bookmark that fills, a play arrow that nudges forward.
- Cost to keep in mind: each animated icon is hand-made. We do this for a handful of moments, not for the whole set.

### What "Lucide animated" really is

The project is `pqoqubbw/icons` (MIT, 8,171 stars, pushed 2026-10-07, no releases, 6 open issues, 471 icon files). Each icon is a React component that wraps the Lucide SVG in `motion` elements. As one example, its `play` icon moves the shape by `x: [0, -1, 2, 0]` and turns it by `rotate: [0, -10, 0, 0]` over half a second. These are numbers, so the effect can be rebuilt in Compose without taking any of their code. Their licence allows reuse, and a thank-you line on the credits page is only courtesy.

### C. Compottie (Lottie): shelved

- Repo `alexzhirkevich/compottie`: MIT, 696 stars, v2.3.3 on 2026-10-05, 3 open issues, a pure Kotlin rendering engine for Android, iOS, desktop, macOS and web. It lists Compose 1.12 as supported.
- Pros: designers' animations (illustrations, onboarding) can be played without code, and the engine is Compose-native.
- Cons we found in the issues:
  - [#15](https://github.com/alexzhirkevich/compottie/issues/15), open since 2024-08 with 35 comments: an iOS app that hangs often while scrolling lists with Lottie animations in them. The maintainer asked for a reproducer on 2025-09-26, no fix is recorded.
  - [#44](https://github.com/alexzhirkevich/compottie/issues/44): animations are not smooth on the first seconds on an iPhone. The maintainer's answer is that Skia shader start-up causes it in any Compose app and nothing can be done in the library.
  - [#87](https://github.com/alexzhirkevich/compottie/issues/87), 2026-09-17: broken edges on multi-contour paths on Android.
  - iOS is half our audience and cannot be built or watched on this machine.
  - Every animation file carries its own licence that must be checked per file, and the files weigh more than the code they replace.
- When to look again: a design that truly needs an illustration animation, and a Mac to test it.

### D and E. dotLottie for Android and Airbnb Lottie: dropped

The owner asked again on 2026-10-10 whether LottieFiles' animations (there are a great many) could be used, and pointed at `LottieFiles/dotlottie-android`. Read live with `gh` the same day:

- `LottieFiles/dotlottie-android`: MIT, 156 stars, 0.16.0 on 2026-08-13, 11 open issues. It is the official LottieFiles player for **Android only** (Views and Jetpack Compose), a thin Kotlin layer over the Rust core `dotlottie-rs` through JNI, which ships native `.so` files for every Android ABI. There is no Kotlin Multiplatform or Compose Multiplatform module in it. The same company keeps separate players for iOS (`dotlottie-ios`, Swift, 162 stars), the web, Flutter and React Native, all on the one Rust core, so the engine is shared but there is no shared Kotlin API. Open issues worth knowing: `UnsatisfiedLinkError` for the native library (#127), missing stack protection in the native libraries (#142, #52) and `.lottie` files that do not render from assets (#81).
- Using it for us would mean two players behind an `expect`/`actual` (this one on Android, `dotlottie-ios` wrapped in a UIKit view on iOS), the native libraries in the APK, and iOS code that cannot be built or watched on this machine. Compottie (C above) is the one player that is pure Kotlin on both platforms, and it is shelved for its iOS issues.
- The animations on LottieFiles carry their own licence file by file (not read for this note: the page did not load). Most of them are generic illustrations, drawn in a style that is not ours, and some show people or faces, which the app avoids.
- `airbnb/lottie-android` (35.7k stars, v6.7.1) is an Android library whose Compose API is Android-only.

**Verdict (2026-10-10, after the owner's second message the same day):** the owner said we may use Compottie if it helps, and that iOS can wait because the app is Android-first (a solution for iOS comes once Android is done, inshallah). That lifts the iOS blocker, so the question is only whether a Lottie file adds value. Read from Compottie's own pages that day:

- **Good:** MIT, 695 stars, 2.3.3 on 2026-10-05, pure Kotlin on Android, iOS, desktop and web, a `compottie-lite` build without expressions, and dynamic properties that recolour a layer by name at runtime, so a file can be painted in our theme colours (this needs the layer and shape names of each file). Weight: the engine `compottie-core` is a 1.76 MB library before shrinking (`compottie-lite` and `compottie-dot` add 8 KB and 169 KB), so the cost in the app is some hundred kilobytes after R8, which we have not measured because nothing uses it yet.
- **What it cannot do:** luma mattes, a few layer effects (stroke, tint, tritone), text paths and some blend modes are not supported, so some animations from the web will not play right. Each file must be tried.
- **Value for us today: none.** Every moment on the [animation plan](../../Design/Polish/Animations/gaps_And_Plan.md) is either ours to draw (the download star, the Bismillah banner, the celebration, the muezzin, whose brief is a head and a nose turning and nothing else) or small enough for a Lucide icon with our own motion. A library the app carries without using it is what the owner's rule says not to do ([UI helpers](../../Decisions/ui_Helpers.md)).
- **So:** Compottie is approved to use, and it goes in the first time a moment really wants an illustration (a welcome picture, an empty state, a prayer time scene) and a file exists that fits our calm, dignified look. Before it goes in: read the licence of that one file (LottieFiles licences file by file, and downloads there may need an account, which only the owner creates), recolour it with dynamic properties to our theme tokens, make it stop at once with less motion, measure the size after R8, and read the open iOS issues again when iOS work starts. Until then Lottie files are a source of ideas, nothing more. If the owner finds a file they like, the first step is to render it in the offscreen driver next to our screens and judge it there.

**Interactive illustrations (2026-12-14).** The [dotLottie format](https://dotlottie.io/spec/2.0/) packages animation and interaction rules in a ZIP file with JSON. We can generate both ourselves. [Compottie 2.3.3](https://github.com/alexzhirkevich/compottie/blob/2.3.3/README.md#state-machines) documents state machines through the `Lottie` composable with `LottieAnimatable` and `rememberLottieStateMachine`. Try this first when an illustration needs to respond to input across shared screens. Check the actual transitions and gesture handling on each target before adoption.

### F. Independent Rive files

**2026-12-14.** We can produce our own vector animation and play it locally without an account, the Rive Editor, CLI, publishing service or a visible Rive splash. This result covers the unmodified web Canvas runtime 2.59.0 and the subset of [the binary format](https://rive.app/docs/runtimes/advanced-topic/format) used below. The [runtime's own test](https://github.com/rive-app/rive-runtime/blob/main/tests/unit_tests/runtime/watermark_playback_test.cpp) covers files without a watermark. This workflow starts from original geometry. It never edits an existing export.

- [writer.py](../../../../Code/Development/Design/Rive/writer.py) writes a Rive 7.6 object stream. The [runtime declarations](https://github.com/rive-app/rive-runtime/tree/fd487ddfc9a9c4d4a520fee43719a8cc40d6239b/include/rive/generated) identify the object and property numbers. Draw overlapping siblings front to back. Painting the sky first in the stream obscures the landscape.
- [dawn.py](../../../../Code/Development/Design/Rive/dawn.py) creates the shapes, gradients and keyframes. A state machine starts a looping timeline. There is no embedded code. Rive's [script signing requirement](https://rive.app/agents) matters for embedded scripts.
- [playback.cjs](../../../../Code/Development/Design/Rive/playback.cjs) verifies the two runtime files by SHA-256, loads the animation in offline Chromium, advances the state machine and checks the moving sun and a fixed patch of shore from the first frame through the loop boundary. The browser only supplies the clock and reads back the canvas. A network request, rendering error or missing artwork fails the check.

Run from the repository root. Generation uses the Python standard library. Playback needs Chromium, Playwright Core and the two files `canvas_advanced.mjs` and `rive.wasm` from [the pinned runtime](https://cdn.jsdelivr.net/npm/@rive-app/canvas-advanced@2.59.0/) under `Scratch/Investigation/Rive_Independent/runtime/`. The tools download nothing. The second command uses the local Playwright CLI installation on javPc. Add `--frames` to capture every frame.

```bash
uv run python -m Code.Development.Design.Rive.dawn
NODE_PATH=/usr/local/share/mise/installs/npm-playwright-cli/global/node_modules/.mise/node_modules node Code/Development/Design/Rive/playback.cjs
```

The [MIT licence](https://github.com/rive-app/rive-wasm/blob/2.59.0/LICENSE) requires the copyright and permission notices when distributing the runtime. [Rive's pricing](https://rive.app/pricing) distinguishes the runtime from branded free exports through its service. Keep the generator and runtime versions together. The [current Android state machine check](motion_Lab.md#current-rive-playback-on-android) covers autonomous playback. Before deciding on use in Tatmain, check Apple playback, reduced motion, accessibility, size, frame cost and the ongoing cost of maintaining the writer against [our UI helper criteria](../../Decisions/ui_Helpers.md).

**Where the splash comes from (2026-12-14).** The [Free plan](https://rive.app/docs/account-admin/pricing) brands runtime exports. The [CLI](https://rive.app/docs/cli/reference/commands) can preview, verify and test RML locally. For delivery, `--publish` signs through Rive and the publishing workspace decides the watermark, including for a file written to local disk. The runtime displays the splash when the export carries it. Our own file never passed through that export path. We did not install the CLI or publish a file. The [Android runtime licence](https://github.com/rive-app/rive-android/blob/11.17.2/LICENSE) grants modification rights to that runtime. We found no equivalent grant covering the Editor or CLI. Keep the notices when redistributing the runtime and check the [service terms](https://rive.app/docs/legal/terms-of-service) separately.

**Shared playback (2026-12-14).** [Rive-CMP 0.6.0](https://github.com/muazkadan/Rive-CMP/blob/v0.6.0/README.md#platform-support) is an experimental third-party wrapper around the Android and Apple players. Its desktop build covers Apple Silicon Macs only. The [development branch](https://github.com/muazkadan/Rive-CMP#platform-support) lists Linux. Verify the published desktop binaries before depending on it for our Linux preview.

### Blender and Android playback

**2026-12-14.** Choose the export by what the person can change.

- **A fixed sequence.** Render in Blender and play a local video with [Media3 on Android](https://developer.android.com/media/media3/exoplayer/hello-world). This keeps the appearance of simulated cloth and lighting. Playback controls can change the time, but the camera and lighting are fixed.
- **A movable object.** Export a [binary glTF file](https://docs.blender.org/manual/en/latest/addons/scene_gltf2.html) with named clips. Object transforms, bone animation and shape keys travel well. A live Blender cloth simulation needs conversion or a pre-render. Map gesture progress to clip time in Kotlin with [Filament's Android Animator](https://github.com/google/filament/blob/main/android/gltfio-android/src/main/java/com/google/android/filament/gltfio/Animator.java). The app owns the interaction and needs a renderer integration on each platform.
- **A whole scene with live physics.** [Godot embeds in Android](https://docs.godotengine.org/en/stable/tutorials/platform/android/android_library.html). Its extra engine and lifecycle are hard to justify for a single control. A local Blender 5.2.1 to Godot 4.7.2 check confirmed that a rigid hinge clip can be sampled forwards and backwards at arbitrary times. See the [Filament phone comparison](motion_Lab.md) for the separate Android implementation.

## Decision

**A and B.** Compose's own animation is the Motion JS equivalent, with the same ideas and no dependency. Animated icon moments are few and made by hand. C (Compottie) is approved by the owner but not added until a moment needs it, see the verdict above. The rule and the checklist for new animation helpers are in [UI helpers](../../Decisions/ui_Helpers.md).

## What is not known yet

- Frame times of the animations on the owner's phone (see Q13 in [Feature queue](../../../Live_Working/feature_Queue.md)).
- `SharedTransitionLayout` is marked experimental in this version. A screen transition that depends on it needs a check on iOS before we ship it.
- Compottie on iOS: not tried, and the open issue asks for a reproducer.
