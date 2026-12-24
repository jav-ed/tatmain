# Decision: UI helpers (icons, SVG, animation, effects)

**Status (2026-10-09):** settled as a working rule, owner may overrule. The owner asked whether Lucide icons, animated icons, Motion JS and similar helpers can be used while the interface keeps being updated. This page is the standing answer, so nobody has to repeat the research. The evidence, all the options and their GitHub state are in [UI assets investigation](../Investigation/Ui_Assets/linker_Ui_Assets.md).

## What we use

| Need | We use | We do not use |
|---|---|---|
| Ordinary icons (close, chevron, play, search, menu) | **Lucide**, converted to Kotlin `ImageVector` code by our own script, only the icons the app uses | an icon library (`compose-icons` and the other packs, `compose-material-symbols`), Material Icons Extended, SVG files as resources. The second look on 2026-10-09 found no better option, see the investigation |
| Marks that only a Quran app has (ayah end ornament, juz and hizb signs, the rosette) | our own drawings, like the ayah marker (`StarBadge`) and the rosette | any set, none has them |
| Animation | Our current preference is Compose for interface motion and reusable Canvas drawings for original 2D scenes. Compottie is approved for a suitable Lottie asset. | Rive and Filament remain experimental. [When to reconsider](#choosing-an-animation-tool) |
| Blur and glass | one small backdrop blur of our own, for the glass of the player bar over the home (`core/design/glass`) | Haze or any blur library, until a second surface or a scrolling one needs blur |
| Control behavior | Reuse a Tatmain component. For new behavior, [evaluate Compose Unstyled first](#choosing-an-interactive-control). | A project-wide rewrite of working Foundation controls |
| Widget kits | our own design system | Material 3, compose-cupertino |
| SVG that is not Lucide-shaped | Valkyrie CLI or `s2c` (maintained svg-to-compose), after the owner agrees to the download | the old `DevSrSouza/svg-to-compose`, runtime SVG libraries |

## Choosing an interactive control

**Owner decision, 2026-12-14.** Tatmain owns how each component looks, moves and responds. Start with the [shared components](../../../shared/src/commonMain/kotlin/com/example/quran/core/design/components). If one already serves the task, reuse or extend it.

For a **new interaction**, evaluate Compose Unstyled first. Prefer a suitable primitive when it handles important behavior such as keyboard navigation, focus containment or editing state. Use Compose Foundation directly when it is simpler or gives better control over the interaction. A new dependency still goes through the [helper checklist](#the-checklist-for-any-new-helper).

For an **existing control**, first name the problem a reader encounters or the behavior we could stop maintaining. Compare both implementations on the same task with the same styling. Migrate one shared component when the improvement is clear and the behavior people rely on still works. A visual refinement alone can stay in the current implementation.

Check the finished control in its screen. Verify the accessible name, role and state, touch targets, focus order and relevant keys. For a dialog, check that focus stays inside, the safe action comes first, and Back, Escape and tapping outside leave the item intact. Include large text, mirrored layouts and reduced motion. A library can supply part of this behavior. The [mobile quality checks](Mobile_App_Quality/linker_Mobile_App_Quality.md#proof) still apply.

See [control choices and migration candidates](../Investigation/Ui_Assets/control_Libraries.md#existing-foundation-controls) for the decisions by component.

## Choosing an animation tool

**Current understanding, 2026-12-14.** These choices can change with the artwork and the evidence. Compose already connects gestures, reading progress, themes and reduced motion. Our [Dawn comparison](../Investigation/Ui_Assets/Animation/performance.md) showed a close visual match with relatively low CPU and memory use on one phone. That makes shared Canvas components a good first investment.

Revisit [Rive](../Investigation/Ui_Assets/Animation/Rive/linker_Rive.md) if a real illustration needs rigging, deformation, coordinated states or a handoff across runtimes that costs more to maintain in Kotlin. Verify the required features, branding and resource use with that scene. Consider [Blender and Filament](../Investigation/Ui_Assets/Animation/blender_And_Filament.md) when changing a 3D viewpoint or lighting is part of the experience. The [engineering comparison](../Investigation/Ui_Assets/Animation/animation_Options.md) describes the trade-offs and limits of the evidence.

## Why, in a few lines

- Compose cannot draw an SVG file as a resource on Android, so every SVG becomes code once. For Lucide this is trivial: seven element kinds, no transforms, one stroke style in all 1,877 files, and Compose already parses path text.
- Icons as our own small files mean no library lagging behind Lucide, no extra dependency, a stroke width we choose, and every update visible in git. An icon pack as a dependency is the other common way and stays the way back (the investigation says what would make us switch).
- **The app carries only what it uses.** The owner's rule (2026-10-09): a big icon library for three icons is waste. The converter reads a short list of icon names and writes only those icons, and a check fails when the list holds an icon that no screen refers to. Today that means about 30 icons in one small file, not 1,877 and not a library.
- Compose's animation library is the Motion JS equivalent, works the same on both platforms, and needs nothing added. Lottie via Compottie has open iOS hang and jank reports. The owner decided on 2026-10-10 that the app is Android-first and iOS follows, so that is no longer a blocker, and the reason it is not in yet is only that no moment needs it (see the investigation).

## The checklist for any new helper

Start with the [design priorities](../../../DESIGN.md#intent). Compare the same task with the same content and styling to see what the helper changes about interaction. Then judge a distinct design on its own merits. A visual idea we can draw with either implementation belongs to Tatmain. Keep the helper only if its behavior or the work it saves justifies the dependency.

A library, a tool, a font, an asset pack or an effect is admitted only if all of these hold. Check them with `gh` and the sources, never from memory ([rule 6 of the app-skills override map](../Setup/App_Skills/linker_App_Skills.md#the-rules-that-apply-here)).

1. **Both platforms.** It runs on Android and iOS from our shared code (and on desktop, which our tests use). Android-only or iOS-only is out.
2. **Judgeable here.** iOS cannot be built on this machine. If a library's iOS behaviour rests on things we cannot watch, it needs an iOS check item in Deferred in [Open issues](../../Live_Working/open_Issues.md) and a way to switch it off.
3. **Alive.** A release or push within a year, and the open issues read with `gh issue list`, looking for our targets (Android, iOS) and for our version of Compose.
4. **Licence.** Permissive (MIT, ISC, Apache-2.0, BSD). The notice goes on the Sources and licences page. Repo-wide "no licence" or non-commercial files are out.
5. **Cost and need.** Binary size, number of generated files, build time. The app carries only what a screen uses, so a whole library for a few items is refused. If we can own it in a few small files, we own it.
6. **No second widget set.** Nothing that pulls in Material 3 or an own look for buttons and sheets.
7. **Motion budget.** It respects the reduce motion setting, and the frame times on the real phone were measured (Q13) before it goes into a scrolling screen.
8. **Testable.** A flow test or a gallery page in the offscreen driver shows it working.
9. **Downloads need a yes.** A tool or file that must be downloaded needs the owner's permission with file, source and size named. A shallow clone for reading goes into `Repos/` with a line in [External reference repos](../Setup/repos_List.md).

## How we keep this alive

- A UI update that wants a helper first looks at the table above and the verdict in the investigation. If it is listed, the verdict stands.
- If it is new, add a short entry to the investigation with all the options found, pros and cons, GitHub state and issues, and the decision with its reason. Then add the row here.
- When the reason in a verdict changes (a library fixes the iOS issue, a Mac arrives, the phone's frame times are known), update the verdict and the date on the page that holds it.

## How to add an icon

The pipeline exists since 2026-10-09. The icons it carries are the ones listed in `Code/Development/Icons/icons_Used.txt`, nothing else.

1. Look the name up in `Repos/lucide/icons/` (the sparse clone, its command is in [External reference repos](../Setup/repos_List.md)). Never trust a name from memory: `text-select` did not exist.
2. Add the name to `Code/Development/Icons/icons_Used.txt`. A name with `:filled` also fills the shapes, which suits solid symbols like play.
3. Run `uv run Code/Development/Icons/lucide_to_imagevector.py`. It writes `core/design/icons/LucideIcons.kt` (the icons) and `LucideLicense.kt` (the two notices, copied from Lucide's LICENSE file, and which of our icons come from Feather). `--check` says whether the written files are current. The script stops on any shape it does not know instead of guessing.
4. Use it with `LucideIcon(LucideIcons.Name, tint)` or `IconSymbolButton(LucideIcons.Name, "Description", onClick)`. The button carries the description for screen readers and tests.
5. Look at it: `./gradlew :shared:jvmTest --tests '*LucideIconsTest' -Pquran.icons.png=/some/path.png` writes a contact sheet of all icons. The same test fails when an icon draws nothing or when a listed icon is used by no screen.
6. The credits page shows both notices and the Feather icons automatically.

The stroke width of all icons is one constant, `LUCIDE_STROKE_WIDTH` in `LucideIcon.kt`.

## A picture of our own that is not an icon

The Quran mark and the large book are the book of the Rishta Web landing page, drawn from that site's own generator. `uv run Code/Development/Icons/quran_book_to_kotlin.py` runs the generator with bun and writes `core/design/marks/quran/book/QuranBookPaths.kt` (the layers of the whole book and the cover of the mark); `--check` says whether the written file is current. `QuranMark.kt` and the files beside `QuranBook.kt` paint the paths. This took the small converter route (path text parsed by Compose's own `PathParser`, as for Lucide), so no library was needed for this picture. What the mark is and where it stands: [the Quran mark](../Design/quran_Mark.md).

## What is open

- **More icons** come with the polish pass in [Feature queue](../../Live_Working/feature_Queue.md): a listen speaker, search, settings and the rest, each added only when a screen uses it.
- **Stroke width.** Lucide's default is 2 on 24 units. Whether we use 2 or lighter on larger sizes is a look decision made on a real screen.
- **Valkyrie** was read, not run. A trial needs the owner's yes for the download.
