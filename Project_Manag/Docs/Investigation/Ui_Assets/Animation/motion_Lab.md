# Tatmain Motion on Android

**2026-12-14 · Galaxy S24+ (SM-S926B), Android API 37, 1080 × 2340, dark appearance.** All four players rendered on the physical phone. The [demo](../../../../../Code/Development/Design/MotionLab/) is a standalone arm64 debug application, `com.javedab.motionlab`. It shares the Gradle wrapper and version catalogue with Tatmain. It has no Internet permission, accounts, remote assets or access to Tatmain's data. It adds no dependencies to the product.

## Stillwater

The launcher opens the [interactive landscape](../../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/scene/stillwater/LandscapeScreen.kt). Its first screen uses the [shared Canvas primitives](compose_And_Icons.md#reusable-canvas-motion) and initializes the comparison engines only when needed. The standalone APK still contains the other engines. The gesture study stays in the lab. [Tatmain](../../../Design/Home/background_Upgrades.md) previews the selected scene with its own time and motion controls.

| Action | Result |
|---|---|
| Tap the sun or moon, or choose Day, Sunset or Night | Change the light, reflection, flowers and sky together. |
| Tap the lake | Spread rings from the point of contact. |
| Tap the sky away from the sun or moon, or choose Add rain | Change the weather. Stop rain clears it. |
| Drag | Clouds, ridges and the shore travel different distances. |
| Hold the sky | Reveal more stars and two shooting stars. |
| Pause | Stop the ambient clock. Direct choices still work. With reduced motion the ambient layer stays still and light changes snap. |
| Compare | Open the previous four-player comparison. Stillwater or Android Back returns to the landscape. |

## Comparing the players

Tap a small landscape to see it enlarged. Play or pause all scenes, then drag the timeline to compare the sun, its reflection and the stars. Reset returns to the closed journal and low sun. Halfway through, the journal is open and the sun is high. Drag the journal horizontally to change the camera angle independently of time.

The three 2D views use the same [original artwork](../../../../../Code/Development/Design/Rive/dawn.py), the same sampled keyframes and one six-second clock. The [generator](../../../../../Code/Development/Design/MotionLab/art/dawn_formats.py) writes all three files. The views agreed on the main shapes and motion at the start and near the midpoint. This is a visual comparison. Different rasterizers and display queues can produce small edge and timing differences.

## Implementations

| Scene | Playback | Evidence |
|---|---|---|
| Dawn | [Compose Canvas](compose_And_Icons.md) | Draws the sampled paths and gradients in Kotlin. |
| Dawn | [Compottie](lottie.md) | Reads one JSON animation extracted from the generated archive. |
| Dawn | [Rive](Rive/playback.md) | The comparison seeks directly. A separate mode plays the authored state machine. See [how the file is made](Rive/authoring.md). |
| Journal | [Blender and Filament](blender_And_Filament.md) | Samples a hinged cover while the camera responds to touch. |

A second launcher icon, Tatmain Scenes, holds the [web scenes prototype](Web_Scenes/prototype.md): the adhan scenes of Tatmain_Web drawn three ways, with its own run and compare commands.

[Device measurements](performance.md) include CPU, memory, window timing, asset and native library sizes, and the limits of the comparison.

## Run it again

From the repository root, with the Android SDK, Blender, uv and the Gradle dependencies available, use the [physical phone guard](../../../../../.agents/skills/app-skills/Operations/phone_Stays_Awake.md) and select the intended device with `ANDROID_SERIAL` if several are attached. The first command generates all artwork under the demo's ignored build directory. Repeat it after a clean or any art change.

```sh
lab=Code/Development/Design/MotionLab
checks=Code/Development/Device_Checks/MotionLab
bash "$lab/generate.sh"
bash "$lab/build.sh" --offline assembleDebug
uv run "$checks/phone.py" --install --open
uv run "$checks/measure.py"
```

To open only the current Rive player, run `uv run "$checks/phone.py" --modern` after installing the demo. To compare the two playback paths run `uv run "$checks/measure.py" --rive-only`. The latter returns to the four-player screen. To sample the standalone sunset, use `uv run "$checks/measure.py" --landscape`. That starts Stillwater afresh and leaves it in front. Keep the scene untouched during a sample.

The [phone helper](../../../../../Code/Development/Device_Checks/MotionLab/phone.py) installs only the demo for Android user 0 and checks the installed APK hash. The optional measurement switches screens for about a minute and reopens the comparison. Raw measurements go to `Scratch/Investigation/Motion/`. Check the foreground before taking over a phone in use. Download approval for the initial dependencies was specific to this experiment. [UI helper rules](../../../Decisions/ui_Helpers.md) apply to new dependencies.
