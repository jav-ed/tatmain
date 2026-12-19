# Design: Tatmain

This file states the intent and points to the files that own each decision. It defines no values: read the owner, never copy a value from here. How it is kept: the `design-md` skill.

## Intent

Ar-Rahman is beautiful. As Muslims, we have a natural love of beauty. We want that love to show in everything we make, including the [public README](README.md). Someone opening the repository on a phone deserves the same care as someone opening Tatmain for the first time.

Tatmain should be beautiful at first sight and a pleasure to use every day. Give the same care to a single button, a full page and the moments when something is loading, empty, offline or has gone wrong. Explore genuinely different options with the `think-in-options` skill and choose the strongest one.

Judge the result in this order (owner, 2026-12-14).

1. **Visual craftsmanship.** Look closely at the lettering, proportions, spacing, shapes, textures and smallest details. Even a familiar control deserves an exceptional finish.
2. **Intuitive use.** At a glance, the reader knows what is selected, what can be touched and what happens next. The action feels effortless.
3. **Personality.** A component should feel unmistakably part of Tatmain, even without the app name. Let the character of each theme come through in its details.
4. **Motion and feedback.** Each gesture gets an immediate response. A transition can explain what changed or bring a moment of delight. See [Polish](Project_Manag/Docs/Design/Polish/linker_Polish.md).
5. **Accessibility and performance.** Keep the experience legible, responsive and complete with larger type, right-to-left layouts, assistive technology and reduced motion.
6. **Maintainability and reuse.** Give shared behavior a clear home. Choose tools for the quality they help us achieve and the work they save.

Honor the words of Ar-Rahman and treat the reader with dignity throughout. Protect concentration during reading and listening, with comfortable Arabic typography and clear recitation follow-along. Home, exploration, reciter pages and moments of progress have room for warmth, surprise, drawn art and ornament. Give the reader a choice where tastes differ.

Every screen meets the `mobile-app-quality` skill, with [our own rules on top](Project_Manag/Docs/Decisions/Mobile_App_Quality/linker_Mobile_App_Quality.md), which win where they differ. Check every visual change by looking, not assuming: light and dark themes, a narrow phone, a wide window, large text and right-to-left, with [offscreen pictures](Project_Manag/Docs/Setup/desktop_Setup.md); measure contrast. Use sentence case for English text.

**Every picture of a screen is a design review** (owner, 2026-12-02). Whenever a screenshot is taken, for any reason, judge it against this bar as well as for what it was taken for. A screen that does not yet look beautiful is improved along the way, with options weighed; a screen that already looks incredible is left alone.

## Rules the owner has set

- **The Quran is never restyled in meaning or changed.** The text is shown exactly as imported; design works around it, never on it ([Quran text boundary](Project_Manag/Docs/Decisions/quran_Text_Boundary.md)).
- **Use Lucide for interface icons.** The [Tatmain drop](shared/src/commonMain/kotlin/com/example/quran/core/design/marks/tatmain/TatmainDrop.kt) and [the gilded book](Project_Manag/Docs/Design/quran_Mark.md) are Tatmain’s own marks. The [prayer portrait](Project_Manag/Docs/Prayer_Figure/linker_Prayer_Figure.md) is the illustration chosen for the Prayer times row in [All features](Project_Manag/Docs/Design/Navigation/linker_Navigation.md).
- **No single eye.** A single eye recalls the Dajjal, so no eye or crossed eye is drawn anywhere; a hidden password says "Show" and "Hide" in words (the owner's rule in the Rishta Yaqeen apps, taken over 2026-12-02).
- **The eight-pointed star is overused** (2026-10-11): look for other forms for new marks and placeholders ([Marks drawn by us](Project_Manag/Docs/Architecture/design_System.md#marks-drawn-by-us-2026-10-11)).
- **Clear navigation** (2026-10-12): the home, the all-features menu and Settings keep their distinct roles ([Navigation](Project_Manag/Docs/Design/Navigation/linker_Navigation.md)).
- **Open decision, the Islamic touch** (ornament, patterns, geometry): wanted for the high-end look; whether it is fixed, a setting or a theme of its own is not decided yet, so nothing makes it fixed without the owner's word.

## Reuse and theme changes

Start with the [shared components](shared/src/commonMain/kotlin/com/example/quran/core/design/components) and use the smallest set of values that expresses the design. Change a base color once in its palette. Screens read roles from the active theme, including the ink on a button and the quieter line under a title. Keep contrast calculations with the palette.

Before adding a number, check whether a shared size, shape or text style already serves that purpose. Before copying a layout, check whether the interaction belongs in one component. Keep a measurement local when only one drawing or format needs it. Comments at the point of use should explain the relationship or exception. The [source audit](Project_Manag/Docs/Architecture/design_System.md#checking-feature-code) helps find repeated decisions.

## Where things live

- [Public README design](Project_Manag/Docs/Design/public_Readme.md) covers the welcome, the two main links, the artwork and the review in both themes. Apply this design standard to the whole page, down to the last line of the credits.
- [Colors](shared/src/commonMain/kotlin/com/example/quran/core/design/theme/ThemePalette.kt): the palettes, with [`QuranColors.kt`](shared/src/commonMain/kotlin/com/example/quran/core/design/theme/QuranColors.kt) and [`AppTheme.kt`](shared/src/commonMain/kotlin/com/example/quran/core/design/theme/AppTheme.kt). A screen never picks its own color.
- [Typography](shared/src/commonMain/kotlin/com/example/quran/core/design/typography/QuranTypography.kt) and the files beside it. Arabic leads; the faces for Latin text and why: [The two voices](Project_Manag/Docs/Architecture/design_System.md#the-two-voices-for-latin-text).
- [Spacing](shared/src/commonMain/kotlin/com/example/quran/core/design/layout/Spacing.kt) owns the spacing scale, page widths, control heights and touch targets. [ControlStyle](shared/src/commonMain/kotlin/com/example/quran/core/design/layout/ControlStyle.kt) owns shared shapes and emphasis strokes. Give a repeated value one name when it serves the same purpose. If layout, interaction or accessibility behavior repeats, share a component. Keep the values in code so the catalogue and screens read the same source.
- [App icon](Project_Manag/Docs/Brand/app_Name.md#the-icon) covers Water drop, Classic and the check for launcher and startup artwork.
- [Icon sizes](shared/src/commonMain/kotlin/com/example/quran/core/design/icons/IconSize.kt) set the size of the visible mark independently of its tap target.
- [Components](shared/src/commonMain/kotlin/com/example/quran/core/design/components): reuse before building. Tatmain owns the appearance. For a new interaction, [evaluate Compose Unstyled first](Project_Manag/Docs/Decisions/ui_Helpers.md#choosing-an-interactive-control). Change a working control only for a clear benefit. [Icons](shared/src/commonMain/kotlin/com/example/quran/core/design/icons/LucideIcons.kt) are generated from [`icons_Used.txt`](Code/Development/Icons/icons_Used.txt).
- Use the `compose-motion` skill to review opportunities and verify transitions. [Motion](shared/src/commonMain/kotlin/com/example/quran/core/design/motion/Motion.kt): the budget and the helpers. Inventory and plan: [Animations](Project_Manag/Docs/Design/Polish/Animations/linker_Animations.md). A scene whose light is computed per pixel runs its shader on OpenGL ES behind Compose: [Web scenes](Project_Manag/Docs/Investigation/Ui_Assets/Animation/Web_Scenes/linker_Web_Scenes.md).
- [Design system](Project_Manag/Docs/Architecture/design_System.md): how the pieces fit, the marks we draw, contrast as a test, the rules that came from real screens and the one list of the rules of the design pass.
- [Polish](Project_Manag/Docs/Design/Polish/linker_Polish.md) and [Navigation](Project_Manag/Docs/Design/Navigation/linker_Navigation.md): the finishing rules, and the reference images every screen is built against.
- [Design and quality](Project_Manag/Docs/Descr/Features/design_And_Quality.md): the standards each feature is checked against.
- [Voice](Project_Manag/Docs/Brand/natural_Voice.md): our own words. Thanks and du'a: [Thanks and du'a](Project_Manag/Docs/Brand/thanks_And_Dua.md).
- [Product](PRODUCT.md): users, purpose, principles and accessibility.
