# Choosing animation tools for Tatmain

**Current understanding, 2026-12-14.** We favor Compose for controls, icons and original 2D scenes we can draw directly. On the Galaxy S24+ three players produced a very similar Dawn from the same shapes and keyframes. Compose had the lowest process CPU and memory in that comparison. Choose a specialist player when it saves authoring work or enables an interaction worth its cost. The [current preference](../../../Decisions/ui_Helpers.md#choosing-an-animation-tool) can change when a different scene needs it. The extra engines live only in a separate demo.

- [Engineering estimates](animation_Options.md) compare a small Compose library, manual recreation, OpenRive and a restricted compiler. The ranges are provisional.
- [Using Rive](Rive/linker_Rive.md) collects practical instructions, release-specific behavior and offline checks.

## Which tool fits the work?

| Need | First choice | When to reconsider |
|---|---|---|
| A gesture, screen transition, Lucide icon or custom illustration | [Compose and icons](compose_And_Icons.md) | Revisit when maintaining the drawing or choreography becomes expensive. Includes the Motion JS equivalents. |
| A finished Lottie illustration | [Lottie and Compottie](lottie.md) | Approved when a suitable file adds value. Check its licence, unsupported effects and frame cost first. |
| An interactive drawing with reusable states or rigging | [Rive authoring](Rive/authoring.md) | Check which features travel through the intended workflow before committing to the art. |
| Local CLI preview or a signed export | [Rive CLI check](Rive/official_CLI.md) | Preview stayed in memory. The signed script-only export showed a splash on the web. |
| A Rive file on Android or the web | [Rive playback](Rive/playback.md) | Use the current state machine API for autonomous playback. Direct timeline seeking needs separate design. |
| A shader scene from Tatmain_Web (the adhan landscapes) | [Web scenes on the phone](Web_Scenes/linker_Web_Scenes.md) | A GL surface with the web's own GLSL: same picture, proven in a prototype on the phone. |
| A movable 3D object, simulated cloth or a whole interactive scene | [Blender and Filament](blender_And_Filament.md) | Choose among a pre-render, a GLB with Kotlin controls and an embedded engine such as Godot. |

## What worked on the phone?

- [Stillwater](motion_Lab.md#stillwater) demonstrates the first [shared Canvas components](compose_And_Icons.md#reusable-canvas-motion). The [background brief](../../../Design/Home/background_Upgrades.md) explains where Tatmain uses them and what still needs device evidence.

- [Tatmain Motion](motion_Lab.md) explains the scenes, source, controls, build, install and repeat commands.
- [Device measurements](performance.md) contains both comparisons, timings, memory, CPU, APK sizes and limitations. The data covers one debug device.

The [product animation plan](../../../Design/Polish/Animations/gaps_And_Plan.md) owns which moments in the app deserve motion.
