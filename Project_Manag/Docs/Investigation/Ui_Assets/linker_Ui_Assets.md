# UI assets and helpers: investigation

*Evidence and verdicts for the things that make a screen look and feel polished: icons, SVG, animation and effects. Asked by the owner on 2026-10-09: can we use Lucide and other helpers, what do the options cost, and what is the state of each on GitHub. Every page lists all the options we found, compares them, and ends in the choice with its reasons. The rule that comes out of it, for every later UI update, is in [UI helpers](../../Decisions/ui_Helpers.md).*

## The answer in one table

| Question | Answer | Page |
|---|---|---|
| Can we use Lucide icons? | **Yes.** Each icon we use is turned into a small Kotlin file by our own script from Lucide's SVG. No icon library is added. | [Icons](icons.md) |
| Are SVG files really that simple? | **For Lucide, yes.** Only path, circle, rect, line, ellipse, polyline and polygon, no transforms. The catch: Compose cannot draw an SVG resource on Android, so the SVG becomes code once. | [SVG handling](svg_Handling.md) |
| What if an SVG is not Lucide-shaped? | Use Valkyrie or `s2c` (CLI or Gradle plugin) after the owner agrees to the download. | [Icons](icons.md) |
| Are there really no icon libraries? How do other developers do it? | **There are**, and we looked twice (second look 2026-10-09): icon packs such as `compose-icons`, Material Symbols as fonts, and two converters. None is clearly better for us, and the page says what would change our mind. | [Icons](icons.md) |
| Lucide animated? | Recreate the few moments we want with Compose. The original is React and Motion code. | [Animation](Animation/linker_Animation.md) |
| Motion JS or JavaScript directly? | **No.** Compose's own animation library is the equivalent, with no dependency. | [Animation](Animation/linker_Animation.md) |
| Lottie? | Compottie is approved by the owner (2026-10-10, Android first) but not added until a moment needs it. | [Animation](Animation/linker_Animation.md) |
| Which players work on the phone? | Compose, Compottie and Rive play the same landscape. Filament plays the Blender journal. See the measured costs and limits. | [Tatmain Motion](Animation/motion_Lab.md) |
| Which Rive workflow creates a splash? | The official export plan matters. Preview and publishing are separate. | [Rive CLI](Animation/Rive/official_CLI.md) |
| Blur and glass? | One small blur of our own for the player bar over the home; Haze is not taken. | [Effects and helpers](effects_And_Helpers.md) |
| Should a library supply our controls? | Reuse Tatmain controls. [Evaluate Compose Unstyled first](../../Decisions/ui_Helpers.md#choosing-an-interactive-control) for new interactions. Keep working Foundation controls until a change earns its place. | [Control libraries](control_Libraries.md) |

## Pages

- [App icon choice](app_Icon_Choice.md) covers the optional Classic star, launcher behavior and the effect on playback and shortcuts.
- [Icons](icons.md): twelve ways to get an icon on screen compared (Material Icons, Material Symbols XML, the `compose-icons` library with Lucide, SVG resources, runtime SVG, XML vectors, Valkyrie, our own script, hand drawing, icon fonts), the choice of icon set with the licence duty, and the GitHub state and open issues of each tool.
- [SVG handling](svg_Handling.md): what Compose Multiplatform can draw on each platform, the counted shape of all 1,877 Lucide files, what Compose already gives us (`PathParser`, `ImageVector.Builder.addPath`, trim path), what the conversion script has to do, the converters compared, and the risks.
- [Animation](Animation/linker_Animation.md) covers Compose, Lottie, Rive, Blender, Filament and the two sets of Android measurements.
- [Control libraries](control_Libraries.md) compares Compose Unstyled, Composables UI and Material 3 with the controls we own.
- [Effects and helpers](effects_And_Helpers.md) covers Haze, compose-cupertino, Material 3, shimmer and the platform and licence limits of HypnoticCanvas.

## How this investigation was done

`gh` for repo health (stars, licence, last release, open issues) and for reading issues; the local clones in `Repos/` for the official Compose docs and for Lucide (a sparse clone of `icons/` and the licence only, see [External reference repos](../../Setup/repos_List.md)); `javap` and `unzip -l` on the Compose Multiplatform 1.12.1 jars to confirm that an API exists in our version. The initial investigation read Valkyrie and Compottie. The separate [phone prototype](Animation/motion_Lab.md) later ran Compottie, Rive and Filament with owner approval.
