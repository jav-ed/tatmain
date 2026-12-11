# Design: Tatmain

This file states the intent and points to the files that own each decision. It defines no values: read the owner, never copy a value from here. How it is kept: the `design-md` skill.

## Intent

**The bar is an extremely high standard of beauty and craft** (owner, 2026-10-24, restated 2026-12-02). Every screen should look as if a very large amount of effort and attention to detail went into it, beautiful at first sight and finished in the small things, in every state (loading, empty, offline, error), with nothing left rough. Feeling impressive and luxurious is welcome as a result of that craft, never as a goal of its own. Finding the way is the designer's task: come up with real options that meet this bar (the `think-in-options` skill) and take the best direction.

**The character: beautiful, expertly crafted, joyful and engaging, with a dignified character.** Tatmain should be a pleasure to open every day. Dignity is never traded: it is how the words of Ar-Rahman and the reader are treated on every screen. Joy is shaped by the activity. Reading and listening protect concentration, with comfortable Arabic typography and clear recitation follow-along; the home, exploration, reciter pages and moments of progress have room for warmth, energy, surprise and visual expression. Each surface earns its own visual character. The reader chooses where taste differs: a setting beats a fixed look.

Interactions feel immediate and satisfying. Motion, drawn art, ornament and our own marks can bring personality and pleasure as well as explain a change. Springs, brief overshoot, staggered arrivals and loops are options to judge in the rendered experience. Practical controls respond promptly, ongoing motion respects attention and the performance budget, and reduced motion gives a complete experience. The [polish guidance](Project_Manag/Docs/Design/Polish/linker_Polish.md) owns how motion is built and verified.

Every screen meets the `mobile-app-quality` skill, with [our own rules on top](Project_Manag/Docs/Decisions/Mobile_App_Quality/linker_Mobile_App_Quality.md), which win where they differ. Check every visual change by looking, not assuming: light and dark themes, a narrow phone, a wide window, large text and right-to-left, with [offscreen pictures](Project_Manag/Docs/Setup/desktop_Setup.md); measure contrast. Use sentence case for English text.

**Every picture of a screen is a design review** (owner, 2026-12-02). Whenever a screenshot is taken, for any reason, judge it against this bar as well as for what it was taken for. A screen that does not yet look beautiful is improved along the way, with options weighed; a screen that already looks incredible is left alone.

## Rules the owner has set

- **The Quran is never restyled in meaning or changed.** The text is shown exactly as imported; design works around it, never on it ([Quran text boundary](Project_Manag/Docs/Decisions/quran_Text_Boundary.md)).
- **Icons are Lucide only.** Two exceptions, pictures of our own that the owner chose: the faceless praying figure on the "Prayer times" line (2026-10-12, [Prayer figure](Project_Manag/Docs/Prayer_Figure/linker_Prayer_Figure.md)) and the Quran mark with the book that opens (2026-11-02, [the Quran mark](Project_Manag/Docs/Design/quran_Mark.md)).
- **No single eye.** A single eye recalls the Dajjal, so no eye or crossed eye is drawn anywhere; a hidden password says "Show" and "Hide" in words (the owner's rule in the Rishta Yaqeen apps, taken over 2026-12-02).
- **The eight-pointed star is overused** (2026-10-11): look for other forms for new marks and placeholders ([Marks drawn by us](Project_Manag/Docs/Architecture/design_System.md#marks-drawn-by-us-2026-10-11)).
- **Clear navigation** (2026-10-12): the home, the all-features menu and Settings keep their distinct roles ([Navigation](Project_Manag/Docs/Design/Navigation/linker_Navigation.md)).
- **Open decision, the Islamic touch** (ornament, patterns, geometry): wanted for the high-end look; whether it is fixed, a setting or a theme of its own is not decided yet, so nothing makes it fixed without the owner's word.

## Where things live

- [Colors](shared/src/commonMain/kotlin/com/example/quran/core/design/theme/ThemePalette.kt): the palettes, with [`QuranColors.kt`](shared/src/commonMain/kotlin/com/example/quran/core/design/theme/QuranColors.kt) and [`AppTheme.kt`](shared/src/commonMain/kotlin/com/example/quran/core/design/theme/AppTheme.kt). A screen never picks its own color.
- [Typography](shared/src/commonMain/kotlin/com/example/quran/core/design/typography/QuranTypography.kt) and the files beside it. Arabic leads; the faces for Latin text and why: [The two voices](Project_Manag/Docs/Architecture/design_System.md#the-two-voices-for-latin-text).
- [Spacing](shared/src/commonMain/kotlin/com/example/quran/core/design/layout/Spacing.kt): the scale and widths.
- [Components](shared/src/commonMain/kotlin/com/example/quran/core/design/components): reuse before building. [Icons](shared/src/commonMain/kotlin/com/example/quran/core/design/icons/LucideIcons.kt) are generated from [`icons_Used.txt`](Code/Development/Icons/icons_Used.txt).
- [Motion](shared/src/commonMain/kotlin/com/example/quran/core/design/motion/Motion.kt): the budget and the helpers. Inventory and plan: [Animations](Project_Manag/Docs/Design/Polish/Animations/linker_Animations.md).
- [Design system](Project_Manag/Docs/Architecture/design_System.md): how the pieces fit, the marks we draw, contrast as a test, the rules that came from real screens and the one list of the rules of the design pass.
- [Polish](Project_Manag/Docs/Design/Polish/linker_Polish.md) and [Navigation](Project_Manag/Docs/Design/Navigation/linker_Navigation.md): the finishing rules, and the reference images every screen is built against.
- [Design and quality](Project_Manag/Docs/Descr/Features/design_And_Quality.md): the standards each feature is checked against.
- [Voice](Project_Manag/Docs/Brand/natural_Voice.md): our own words. Thanks and du'a: [Thanks and du'a](Project_Manag/Docs/Brand/thanks_And_Dua.md).
- [Product](PRODUCT.md): users, purpose, principles and accessibility.
