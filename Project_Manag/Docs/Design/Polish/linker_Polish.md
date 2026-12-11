# Polish

*The owner's words, 2026-10-10: the polish comes through animation, again and again, until the app feels very finished. The direction was revised on 2026-10-24: [DESIGN.md](../../../../DESIGN.md) owns the high-end, joyful, engaging and dignified character. This folder owns how that character is expressed through motion, what is built, what is missing and how each result is verified. Reading, practical controls, exploration and celebration have different needs.*

## Rules that hold for every kind of polish

0. **Read [PRODUCT.md](../../../../PRODUCT.md) and [DESIGN.md](../../../../DESIGN.md) first.** They say where each part of the design lives. This folder only adds the polish.
1. **Everything that moves can be stilled.** The system's reduce motion setting (the one that removes animations) reaches every movement through `LocalSystemReducesMotion`. The battery saver does not: it does not remove the app's animations (owner, 2026-11-04). A new animation takes its spec from `motionSpec` or asks the local itself, never from a default `fadeIn()` or `expandVertically()`.
2. **A coherent motion vocabulary.** Durations and easing come from shared motion helpers. The existing quick and standard tokens serve immediate feedback; an expressive moment gets a named specification suited to it. Judge the pace in a film strip and in use.
3. **Choose the energy for the activity.** Controls respond promptly and remain usable while a transition settles. Exploration and completion may use expressive motion; the reading surface protects concentration. Springs, brief overshoot and staggered arrivals are valid candidates when their rendered result improves the experience.
4. **Pleasure and personality are valid purposes.** Motion can explain state, answer a touch, welcome, show progress or create a beautiful and enjoyable moment. A loop has a clear role and a bounded attention cost, runs only while visible, and respects the background budget. Judge loops beside real reading content and give reduced motion a complete still result.
5. **Our words stay ours.** Movement never touches the Quran text: the text is not animated letter by letter, scaled or faded, only the things around it.
6. **Seen before shipped.** Every animation is looked at in the offscreen driver (`wait:` and `shot:` show a moment exactly) and, once, on the emulator. Looking at a still cannot show timing, so the film strip tool in [Gaps and plan](Animations/gaps_And_Plan.md) is part of the plan. Compare the expressive version with the simpler one and check clarity, responsiveness, joy, reduced motion and performance.

## What is here

- [Animations](Animations/linker_Animations.md): every animation the app has today with its length and how it behaves with less motion, the honest rating of it, and the ordered list of what to add. Read it before adding or changing a movement.
