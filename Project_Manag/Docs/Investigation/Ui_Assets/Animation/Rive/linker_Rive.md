# Using Rive in an experiment

**Research only · 2026-12-14.** For a script-free RML scene, one workflow worth testing is to validate and preview with Rive's CLI, compile the original source with OpenRive, and play the resulting file in the official runtime. This worked offline for our two examples. Tatmain has no production dependency on either tool.

| Task | Start here |
|---|---|
| Understand the source formats, our Python writer and runtime licences | [Authoring](authoring.md) |
| Preview a scene, check a project or understand signing and the splash | [Official CLI](official_CLI.md) |
| Generate a playable file from our own RML without the publishing service | [OpenRive walkthrough](openRive.md) |
| Assess a compiler of our own and avoid silent rendering errors | [Compiler notes](compiler_Notes.md) |
| Load, play and check a file on Android or the web | [Playback](playback.md) |

## Pick the right reference

- **Harbour** is a two-second moving sun. [Markup](../../../../../../Code/Development/Design/Rive/CLI/Markup/scene.rml) and [Luau](../../../../../../Code/Development/Design/Rive/CLI/Script/Harbour.luau) are separate implementations. Only the Luau example was sent for official signing. Its web playback showed a splash.
- **Dawn** is the detailed six-second landscape. The independent Python writer and OpenRive produced different files that drew identical frames in the same web player. The [four-player phone demo](../motion_Lab.md) used the Python file. An Android check of the OpenRive file is still outstanding.

Return to the [engineering comparison](../animation_Options.md) for estimates and the [animation overview](../linker_Animation.md) for alternatives.
