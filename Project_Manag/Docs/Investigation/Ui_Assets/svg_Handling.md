# SVG handling: how a vector file becomes pixels in the app

*Checked 2026-10-09. The owner asked: these are just SVG files, so is there really something complicated here? Short answer: no, for Lucide there is not. This page shows why, what Compose gives us, and what the small conversion step has to do. The choice of icon source is in [Icons](icons.md).*

## What Compose Multiplatform can draw

| Format | Android | iOS and desktop | Source |
|---|---|---|---|
| PNG, JPG, BMP, WebP | yes | yes | resources page |
| Android XML vector drawable | yes | yes (no references to Android resources) | resources page |
| SVG as a resource | **no** | yes | resources page: "SVG images are supported on all platforms except Android" |
| `ImageVector` built in Kotlin | yes | yes | JetBrains' own examples do this |
| Animated vector drawable (`animatedVectorResource`) | yes | **no** | listed under Android-only components in the KMP docs |

So for one code base on Android and iOS the portable formats are the XML vector and the `ImageVector` in code. Code wins for us because it can be animated and tinted from the theme without any resource loading.

## What Lucide's files look like

Counted in a sparse clone of `lucide-icons/lucide` (folder `icons/`, 1,877 SVG files, about 760 KB together, `Repos/lucide`):

| Fact | Number |
|---|---|
| Drawing elements used | `path` 6,561, `circle` 571, `rect` 409, `line` 134, `ellipse` 16, `polyline` 3, `polygon` 2 |
| Files with a `transform` | **0** |
| Root attributes | every file: `viewBox="0 0 24 24"`, `fill="none"`, `stroke="currentColor"`, `stroke-width="2"`, round caps, round joins |
| Elements with their own colour | 20 small dot circles with `fill="currentColor"` |
| Files whose paths use arc commands | about 1,300 |
| Typical file size | 250 to 600 bytes |

That is the whole vocabulary. There is no gradient, no mask, no clip, no style sheet and no nesting.

## What Compose gives us for free

Read from the Compose Multiplatform 1.12.1 jars on this machine with `javap`:

- `androidx.compose.ui.graphics.vector.PathParser` is public: `PathParser().parsePathString(d).toNodes()` turns SVG path text (including arcs) into path nodes. We do not have to convert path commands ourselves.
- `ImageVector.Builder.addPath(pathData, fillType, name, fill, fillAlpha, stroke, strokeAlpha, strokeLineWidth, cap, join, miter, trimPathStart, trimPathEnd, trimPathOffset)` takes those nodes. Stroke width, caps, joins and **trim path** (the draw-on effect) are all there.
- `rememberVectorPainter(defaultWidth, defaultHeight, viewportWidth, viewportHeight, ...) { w, h -> ... }` and the `Path` and `Group` composables draw a vector from composable code, so trim path, rotation and translation can be driven by animation state, see [Animation](Animation/linker_Animation.md).

## What the conversion has to do

1. Read one SVG. Check that it is Lucide-shaped (the table above); stop with an error on anything else, no guessing.
2. Turn `circle`, `rect` (also with `rx`), `line`, `ellipse`, `polyline` and `polygon` into path text. Circles and ellipses are two arcs, a rounded rect is four lines and four arcs.
3. Write a Kotlin file with a lazily built `ImageVector`: 24 by 24, stroke from a parameter (default 2), round cap and join, no fill, and the 20 dots with fill and no stroke.
4. Keep the Lucide name, so `play.svg` becomes `LucideIcons.Play`.

That is `Code/Development/Icons/lucide_to_imagevector.py`, about 220 lines with its comments (built 2026-10-09). A test renders every icon and fails on an empty one, and a contact sheet of all icons can be written to look at them, see [UI helpers](../../Decisions/ui_Helpers.md). A pixel comparison with a reference raster of the SVG is not done: it needs a rasteriser we do not have, so the check is looking at the contact sheet next to the Lucide website drawing.

## The converters compared

| Tool | Handles any SVG | Stroke width choice | Kept up | Needs install | Verdict |
|---|---|---|---|---|---|
| Our script | only Lucide shape, by design | yes, a parameter | by us | no | **Chosen** |
| Valkyrie (CLI, Gradle plugin, IDE plugin) | yes | no, [#279](https://github.com/ComposeGears/Valkyrie/issues/279) | yes, push 2026-10-08 | yes, JVM tool | Fallback |
| `s2c` (svg-to-compose by rafaeltonholo, the maintained one) | yes, with optional SVGO optimisation | not known, not run | yes, release 2.2.1 on 2026-05-07 | yes, a 4.4 MB binary or a Gradle plugin | Second fallback |
| svg-to-compose by DevSrSouza (the old repo) | mostly | no | no, last release 2024-09 | yes | Drop |
| Android Studio Vector Asset | mostly | no | yes | the IDE, not scriptable | Shelve |
| `compose-icons` (ready-made) | not a converter | no, [#2](https://github.com/composablehorizons/compose-icons/issues/2) | little, last release 2025-12 | a library | Runner-up |

## Risks and how we cover them

- **A converter bug draws an icon wrong.** The offscreen driver renders every generated icon in a gallery test page, and we look at it. Path text is not rewritten by us, it goes through Compose's own parser.
- **Lucide changes an icon in a new release.** The generated files record the Lucide version they came from. Updating is re-running the script and looking at the gallery.
- **iOS looks different.** The same Compose vector code runs there. The first Mac run must still look at the gallery page.
- **Method size.** One path per call keeps every generated function small. Lucide icons are small, so the method-size problem that hit the old svg-to-compose ([#16](https://github.com/DevSrSouza/svg-to-compose/issues/16)) does not apply.

## Decision

Lucide SVG goes through our own script to `ImageVector` code. The decision and its limits are in [UI helpers](../../Decisions/ui_Helpers.md).
