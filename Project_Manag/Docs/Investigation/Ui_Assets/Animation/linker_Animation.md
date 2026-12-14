# Choosing animation tools for Tatmain

**Recommendation, 2026-12-14.** Use Compose for controls, icons and original 2D scenes we can draw directly. On the Galaxy S24+ three players produced a very similar Dawn from the same shapes and keyframes. Compose had the lowest process CPU and memory in that comparison. Choose a specialist player when it saves authoring work or enables an interaction worth its cost. The [production decision](../../../Decisions/ui_Helpers.md) stays in force. The extra engines live only in a separate demo.

## Which tool fits the work?

| Need | First choice | When to reconsider |
|---|---|---|
| A gesture, screen transition, Lucide icon or custom illustration | [Compose and icons](compose_And_Icons.md) | Revisit when maintaining the drawing or choreography becomes expensive. Includes the Motion JS equivalents. |
| A finished Lottie illustration | [Lottie and Compottie](lottie.md) | Approved when a suitable file adds value. Check its licence, unsupported effects and frame cost first. |
| An interactive drawing with reusable states or rigging | [Rive authoring](rive_Authoring.md) | Compare the Editor, CLI and our small writer. The writer covers only a subset. |
| Local CLI preview or a signed export | [Rive CLI check](rive_CLI.md) | The preview stayed in memory. See the separate findings for RML and script-only projects. |
| A Rive file on Android or the web | [Rive playback](rive_Playback.md) | Use the current state machine API for autonomous playback. Direct timeline seeking needs separate design. |
| A movable 3D object, simulated cloth or a whole interactive scene | [Blender and Filament](blender_And_Filament.md) | Choose among a pre-render, a GLB with Kotlin controls and an embedded engine such as Godot. |

## What worked on the phone?

- [Tatmain Motion](motion_Lab.md) explains the scenes, source, controls, build, install and repeat commands.
- [Device measurements](performance.md) contains both comparisons, timings, memory, CPU, APK sizes and limitations. The data covers one debug device.

The [product animation plan](../../../Design/Polish/Animations/gaps_And_Plan.md) owns which moments in the app deserve motion.
