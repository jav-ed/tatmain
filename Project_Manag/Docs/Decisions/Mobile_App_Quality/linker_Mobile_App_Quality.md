# Mobile app quality: the repository's own rules

The general bar for a phone app, and the proof owed before UI work is called done, is the `mobile-app-quality` skill. This page is its override map for the Tatmain Quran app: it says where this app's own decisions sit, and each entry says whether the document overrides the skill or adds to it. A document named here wins for its topic; where this page is silent, the skill applies. The map links to the owner of each rule and copies nothing, so every fact keeps one home. How the map works: the skill's page on the repository's rules.

The app is one shared Compose Multiplatform interface (Android first, iOS when a Mac exists, a desktop host for fast UI work). The skill is written for Android, and its other-platforms page lists the iOS counterparts.

## Readers

- [Product](../../../../PRODUCT.md): who the app is for (Muslims who read, hear and study the Quran on a phone every day), high-end quality in every state, satisfying interaction, enjoyable exploration, focused reading and the accessibility expectations. Adds to the skill: the glancing-reader lens stays, and "the reader chooses" means a setting beats a fixed taste.
- [Voice](../../Brand/voice.md): how all of our own words sound (titles, messages, notices, docs): who speaks, the qualities, what we never claim. Overrides the skill's voice page for wording; it never covers the Quran or its translations. It routes to the [natural words](../../Brand/natural_Voice.md) and to [honoring the words of Ar-Rahman](../../Brand/honoring_The_Quran.md).
- [Thanks and du'a](../../Brand/thanks_And_Dua.md): the du'a goes only to Islamic institutions, everyone else gets a plain thank you. Adds to the skill's voice rules for any credits or thanks text.

## Patterns

- [Navigation](../../Design/Navigation/linker_Navigation.md): overrides the skill's bottom-bar assumption. The app is a main menu of quiet lines, feature pages that open from it, and Settings behind the gear; the reference images every screen is built against are there.
- [Design system](../../Architecture/design_System.md): the theme roles, the contrast test (stricter than the skill: 7:1 for reading text, 4.5:1 for secondary text and active controls, 3:1 for ornaments), the screen-width rule (wide from 600 dp, reading column 640 dp and 960 dp wide), the marks we draw and the rules that came from real screens. Overrides the skill's numbers where they differ and adds the specifics for themes and adaptive layouts.
- [Design and quality](../../Descr/Features/design_And_Quality.md): the standards each feature is checked against: Q4 adaptive layouts, Q5 accessibility, Q6 offline first, Q10 edge to edge and system theme, Q14 touch feedback. Adds to the skill's patterns.
- [DESIGN.md](../../../../DESIGN.md): the owner's current direction and where colors, type, spacing, components and motion live. Overrides a blanket restrained or quiet interpretation of app design: dignity, joy and engagement coexist, with energy suited to the activity.
- [Rules for our code](../../../../AGENTS.md): hard errors with descriptive messages, no soft fallbacks. Adds to the skill's states and errors: a failure in code is loud, and a failure shown to the reader is worded as the skill says.
- Not decided: how a shown failure is reported. The app has no telemetry/support destination ([Product](../../../../PRODUCT.md)); permitted static asset hosting does not establish one. Decide with the owner before building an error screen that promises a report.

## Platform

- [Location and privacy](../../Azan/Prayer_Times/location_And_Privacy.md): one reading of the approximate place, only when the reader taps, never in the background, never kept beyond the rounded point. Adds to the skill's permission page.
- [Notifications and alarms](../../Azan/Adhan/notifications_And_Alarms.md): what the call to prayer does on Android (exact alarms, two channels, the list of calls kept for a restart, the permission steps seen on an emulator) and its known limits. Adds to the skill's notification and permission pages. **One deliberate difference from the skill's confirmations page:** a prayer's switch stays on as the reader's choice while the phone still lacks a permission, and the page says below it, in words, what is missing with the button that asks or opens the phone's own page (`CallScreen`), instead of turning the switch off. The reader's choice is kept, the real state is shown beside it, and the calls start by themselves when the permission comes (the page follows the reader back from the settings). Not decided: whether the app qualifies for the automatically granted exact-alarm permission under the store's policy, until then the reader turns it on in the phone's page.
- [Design and quality](../../Descr/Features/design_And_Quality.md): Q3 performance, Q6 offline first, Q7 app size, Q11 privacy and security (with the test that keeps the privacy page true), Q13 motion budget. Adds to the skill's speed and battery page. No launch or frame budget is measured yet; the skill's defaults apply until one is recorded here.
- [Downloads](../../Architecture/downloads.md): heavy content is a download from the provider, held against the manifest hash. Adds to the skill's size and offline rules.

## Motion

- [Polish](../../Design/Polish/linker_Polish.md) and [Animations](../../Design/Polish/Animations/linker_Animations.md): responsive feedback, expressive motion suited to the activity, the inventory and the verification plan. Overrides a functional-only reading of motion: pleasure and personality are valid purposes alongside explanation and progress. Reduced motion, attention and performance remain requirements. Overrides the skill's line that live scenes pause in battery saver: ours keep moving there, and only the system setting that removes animations or the reader's own Still choice stills a picture (owner, 2026-11-04).
- [UI helpers](../ui_Helpers.md): our own converter for Lucide icons, our own marks for what no set has, Compose's own animation instead of a Lottie player or a web view. Overrides the skill's open choice of an animated icon set.
- [Prayer figure](../../Prayer_Figure/linker_Prayer_Figure.md): the faceless praying figure, the one picture beside Lucide icons, and the parked animation with what was tried. Adds to the skill's drawn-art page.

## Language

- [Quran text boundary](../quran_Text_Boundary.md): the Quran and its translations are never edited, normalized, generated or retyped. Overrides the skill's translating page wherever it says to fix an obvious wording error: that never applies to the Quran or its translations. Our own words and the app's interface strings are separate, and follow the natural voice.
- [Place names](../place_Names.md): how places are named in lists (Palestine, Al-Quds). Adds to the skill's translating page.
- Fonts (Quran_Assets, `Project_Manag/Docs/Categories/Fonts/latin_Faces.md`) and Translations (Quran_Assets, `Project_Manag/Docs/Categories/translations.md`): which faces carry which scripts, which letters each face has, and the translation list. Adds to the skill's right-to-left page.
- [Design system](../../Architecture/design_System.md): Arabic is always right to left, a translation takes the direction of its own language. Adds to the skill's right-to-left page.
- [Calendar screens](../../Calendar/screens.md): the Hijri date leads and the Gregorian date stays beside it, built with the date-line helper. Adds to the skill's translating page for dates.

## Proof

For launch changes, pair the `mobile-app-quality` page “Launch and app identity” with our [launcher icon check](../../Setup/App_Skills/Device_Checks/linker_Device_Checks.md).

- [Run the desktop app](../../Setup/desktop_Setup.md): the offscreen driver looks at and tries the UI with no window and no focus; it is the default for a UI check. It shows neither the real system bars, nor the keyboard, nor a phone's fonts, so a phone or emulator check is still owed for those. Adds to the skill's captures page.
- The `app-skills` skill, page "Drive an Android device": the scripts that build, install, tap, type, scroll and take annotated pictures on the emulator or the phone, and its page "Notices, alarms and permissions" (with [our device checks](../../Setup/App_Skills/Device_Checks/linker_Device_Checks.md)) for what the phone decides on its own (notices, alarms, permissions, restarts), read with `Code/Device/app_state.py`. Adds to the skill's device conditions page.
- Machine rules that bind every check: never drive the owner's desktop with real clicks or keys while they work, and keep the tools an agent starts within the 15 GB the owner allowed (2026-11-06, `Code/machine.py` of the app-skills skill), stopping the emulator and the Gradle daemons when a stretch of work ends. Do not change settings on the owner's phone without asking, and use the emulator for conditions such as large text or no network.
- [Owner checks](../../../Live_Working/Owner_Checks/linker_Owner_Checks.md): what only the owner can look at, hear or decide. Everything a check finds that needs them goes there, and leaves when answered.
- Not decided: how deep the accessibility work goes (the owner asked on 2026-10-21 whether it matters for apps). Q5 holds what is built; the skill's optional steps (largest text, one screen-reader walk, the platform scanner) are open for whenever it is chosen.
