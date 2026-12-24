# Home: a minimal home you slide from

The app opens on a quiet home: a picture that follows the day by the prayer times, the date and the next prayer in a ring that stands on the arrows of the slide up. Four slides bring a view each over it (by default the prayer times, all surahs, the calendar and all features, and the reader chooses in the settings what each way brings), and the page of all features, the old main menu, stands behind the home. This page holds the idea, what our own rules say about it, what is still open and the way to the pages below. Nothing here is decided except what a page marks as decided.

[Backgrounds](background_Upgrades.md) explains what Home, the adhan screen, the player and the reader share, and how to review each family.

## The idea (owner, 2026-10-21)

- **The home is extremely clear and minimal.** A beautiful background and almost nothing else. The picture follows the day, and the reader chooses it in the settings.
- **A swipe opens the page.** See [Home swipes](home_Swipe_Views.md) for the defaults, compact exceptions and return behavior.
- **A separate page shows every feature.** Four directions are a limit, so the page of all features is one clear control away. **The home is the main menu now:** the app starts on it and the old main menu is the page behind it. This supersedes N1 of [Navigation](../Navigation/linker_Navigation.md).
- The background is the feature of [Backgrounds and living scenes](../../Architecture/design_System.md#backgrounds-r16-r17) (R16, R17) reaching a new screen.

## What our own rules say about it

- **The edges of the screen belong to the system.** In gesture navigation a swipe from the left or right edge is Back, so the slides start away from the edges and both navigation modes are tried.
- **A gesture is a shortcut, never the only way.** The page of all features is the visible way, each direction shows that something is there, and a screen reader gets named actions for the same moves.
- **Right to left.** What the finger does is physical (the sides of the panels, "Slide right"), so the directions are not mirrored; the open question is which side holds all surahs for Arabic and Urdu, decided with the second interface language.
- **Nothing is lost.** The open view survives a page and a turn of the phone. Back from a view returns to the home, and Back at the home leaves the app.
- **Composition and motion.** The home has a clear focal point and breathing room ([Navigation](../Navigation/linker_Navigation.md)); with reduced motion a slide is a plain change, and ongoing scenes respect the budget (Q13).
- **Wide windows.** A tablet needs its own answer, not a stretched phone. Phones [stay upright](../../Decisions/upright_Only.md).
- **The Quran is never composed by us.** If an ayah ever shows on the home, it is an ayah of the imported text, byte for byte ([Quran text boundary](../../Decisions/quran_Text_Boundary.md)). None is planned.

## The pages

- [Home arrows](home_Arrows.md): why the marks at the edges are a trail of chevrons and a hand that teaches the slides, the options weighed (rings, bars, names, a drawn finger), what never fights the reader and the switch in the settings.
- [Home settings page](home_Settings_Page.md): why the Home page of the settings is the home in small with the four slides standing round it where they come from, the options weighed (the list, a bigger picture row, tabs, a pinned copy, names on the copy), what the copy and the map are built of, and the list that stands in for the chips at large text.
- [Home swipes](home_Swipe_Views.md) covers the gesture, the destination pages and the compact prayer glance.
- [Settings and the start](built_Settings_And_Start.md): what the reader meets: the app opening on the home, the page of all features, the Home page of the settings, the marks and the hint, and how to see each offscreen.
- [Contents and pictures](brainstorm_Directions_And_Scenes.md): the owner's decisions of the first pass, what a slide can hold and the starting pictures, with the verdict on each.
- [Options drawn](options_Drawn.md): the looks, overviews, readings of the slide, hints and controls weighed for the home, what was dropped and why, and the mixture that was chosen.
- [Home redrawn](home_Redrawn.md): the N11 redraw: the versions weighed, the mix chosen, and what a name over a photograph needs.
- [Backdrop layers](backdrop_Layers.md): the picture, the light that follows the hour and the movement chosen apart (what the reader chooses, the rules each layer keeps, the options weighed for building it, the mix the owner approved and the blocks it is built in).
- [Painted landscapes](painted_Landscapes.md): the painter's scenes drawn by their own shaders, where their masters, hosted files, shaders and pins live, and the steps to add, replace or remove one when a new package comes.

## Open

- **H6 The rest of the slides.** The mirrored order for right to left (the sides stay physical, what sits where is open), wide windows, TalkBack tried by a person.
- **H8 Tests and pictures:** light and dark, small and large text, right to left, both navigation modes on the emulator.
- **H9 The painted backdrop.** The [thirteen pictures and seven looks](backdrop_Layers.md) are paintings under their shaders and the quiet page. Check frame times and contrast on target phones as the artwork changes (Q13).
- What only a phone can say (how an edge arrow answers the thumb, how the hand reads at arm's length, how the swipe back feels after scrolling and whether the prayer glance expands too easily) is in [On the phone](../../../Live_Working/Owner_Checks/on_The_Phone.md).
