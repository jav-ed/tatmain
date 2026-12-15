# Animations

*What moves in the app, the dated evidence for it, and the remaining polish. The first code review was on 2026-10-10; later rows record subsequent changes. New proposals follow the owner's 2026-10-24 direction in [DESIGN.md](../../../../../DESIGN.md) and the [polish rules](../linker_Polish.md). Library choices are owned by [UI helpers](../../../Decisions/ui_Helpers.md); this folder records what we build and how it feels.*

Use the `compose-motion` skill for an audit, an implementation or a comparison. The [design guide](../../../../../DESIGN.md) and [motion tokens](../../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/motion/Motion.kt) set the local direction. Reuse [shared motion](../../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/motion/) and its Canvas tools in the existing shared module. Feature-specific gestures and artwork stay with their owners. Revisit a separate library if another application needs to consume it independently.

The [animation investigation](../../../Investigation/Ui_Assets/Animation/linker_Animation.md) covers the phone comparisons, authoring workflows and when to consider another runtime.

- [Current animations](current_Animations.md): the full inventory in one table (the moment, what moves, how long, what happens with less motion, which file), then what the app does not animate at all and the two places that ignore the reduce motion setting. Read it to know what exists before adding anything.
- [Gaps and plan](gaps_And_Plan.md): the remaining motion work, its value, cost and risk, the historical bounce decision and how new expressive options are compared and verified. Read it to choose the next polish task.
