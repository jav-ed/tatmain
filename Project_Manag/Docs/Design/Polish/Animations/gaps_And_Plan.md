# Gaps and plan

*The honest rating of what [exists](current_Animations.md), what is missing, and the order we suggest. The 2026-10-10 review found consistent but bare-bones motion, mostly short fades and colour glides. The owner's 2026-10-24 direction in [DESIGN.md](../../../../../DESIGN.md) now guides new proposals, and [Polish](../linker_Polish.md) owns the motion rules. The earlier restrictions on bounce and staggered arrivals are superseded; each proposal is judged in its actual setting.*

## How we rate

Value is what the reader feels (low, medium, high). Cost is the work, with the tests and the look on the emulator. Risk is what can go wrong: frame time, the motion budget of Q13, a platform we cannot run (iOS), or an API that is still experimental.

## The gaps, in the order we suggest

| # | Gap | What it gives the reader | Value | Cost | Risk | Notes |
| --- | --- | --- | --- | --- | --- | --- |
| 10 | The surah number travelling into its header | The star badge of a row grows into the star of the reader's header | high (the one "wow" of navigation) | high | `SharedTransitionLayout` is still experimental, iOS cannot be run here | Later, with the first Mac build. |
| 12 | The muezzin of the adhan | A head and a nose that turn to the right and to the left, no eyes, no eyebrows, no mouth | high | high | the drawing must be dignified | Its own task in the [feature queue](../../../../Live_Working/feature_Queue.md) with the prayer times, built after them. |

The current tool choices are owned by [UI helpers](../../../Decisions/ui_Helpers.md); the dated evidence is in the [animation investigation](../../../Investigation/Ui_Assets/Animation/linker_Animation.md). Choose the tool for the selected moment through that decision, rather than treating this older plan as a library prohibition.

Springs, brief overshoot and staggered arrivals can be compared with the current motion when a screen is selected for polish. Keep controls immediately usable, protect concentration during reading, and judge pace and personality from the moving result. The current loading treatment stays the reference until a replacement is designed and verified. Movement of the Quran text itself remains outside the design boundary.

## Where motion could help

These are candidates to compare, in order of everyday usefulness.

1. **Reordering translations.** Compare an instant swap with the two names moving into place. Keep their controls steady and keyboard focus on the same edition. Test two long names at large text sizes before adopting it.
2. **Choosing a font in Aa.** Compare the existing immediate change with the directional cue in the language picker. Only the list would move. Keep the sample legible and the selected tab steady.
3. **Opening a surah.** For the travelling badge above, try the transition only when both the selected row and the destination header are visible. A return to a saved place should keep its position without a flourish.

The existing play ring already signals waiting and playback. Search results need to respond immediately. Keep those quiet unless a specific missed cue appears.

## Recorded choices and open settings

1. **The earlier bounce removal** is historical: on 2026-10-10 an agent replaced it with a breath without overshoot under the former motion restriction. The 2026-10-24 direction allows a new comparison; this documentation change does not restore or accept a particular animation.
2. **Haptics** were built on by default with a switch (the agent's choice, because a phone's own keys do the same and the platform setting still applies). The owner may flip the default.

## How each item is finished

Each change uses a shared motion specification, a picture strip from the offscreen driver and a look on the emulator with the shrunk build. Check its full and reduced-motion behavior, responsiveness and frame cost. Tests follow the benefit and authorization rules in the [working agreements](../../../Setup/App_Skills/working_Agreements.md); the [pending verification](../../../Descr/Features/Open/Platform_And_Quality/linker_Platform_And_Quality.md) records the current pause. When a change is done its row moves from this page into [Current animations](current_Animations.md).
