# Icons: where do they come from?

*Checked 2026-10-09 with `gh`, the local clones in `Repos/` and the Compose 1.12.1 jars on this machine, and looked at a second time the same day with web search, klibs.io and Maven Central after the owner asked again. The owner asked whether Lucide icons are usable, and whether "just taking the SVG files" is really complicated. This page lists every way we found to get an icon on screen, compares them, and ends in the choice.*

## The short answer

Yes, Lucide is usable, and the owner's idea is right in spirit: the icons are plain SVG files. The one catch is that Compose Multiplatform cannot draw an SVG file as a resource on Android (the Compose resources page in `Repos/kotlin-multiplatform-dev-docs/topics/compose/compose-multiplatform-resources-usage.md` says: "SVG images are supported on all platforms except Android"). So each icon is turned into Kotlin code once, and for Lucide that step is small, see [SVG handling](svg_Handling.md). The icon library on top of it is not needed.

## Second look (2026-10-09, the owner asked again)

The owner asked again: are we sure no library gives us icons or SVGs, and how do Android and iOS developers get theirs? We searched again with web search, klibs.io, `gh`, the file listings on Maven Central and the live Compose docs page. **Libraries do exist. The first pass missed some of them and read two of them too harshly.** What changed is in the table below, the corrections after it, and the rows K and L in the options table.

| Found | What it is | State on 2026-10-09 | Our reading |
|---|---|---|---|
| [`rafaeltonholo/svg-to-compose`](https://github.com/rafaeltonholo/svg-to-compose), tool `s2c` | converter from SVG and Android XML to `ImageVector` code, as a CLI (binaries for Linux, macOS, Windows), a Gradle plugin (`dev.tonholo.s2c`) and a web playground | MIT, 222 stars, release 2.2.1 on 2026-05-07, push 2026-09-01, 35 open issues, the Linux x64 download is 4.4 MB | The kept-up tool of the kind we thought was stale. A second fallback beside Valkyrie. We did not run it, so how it writes Lucide's strokes is not known |
| [`ClementVicart/compose-material-symbols`](https://github.com/ClementVicart/compose-material-symbols) (`dev.vicart:compose-material-symbols`) | all Material Symbols as variable fonts, called by name: `MaterialSymbol.Outlined(icon = "close")`, with weight, grade and size | Apache-2.0, 9 stars, 1.1.6 on 2026-09-04, Android AAR 15.6 MB | Any symbol by name and a choice of weight is nice. The cost is all the fonts in the app, the generic Material look, and a font glyph cannot be drawn stroke by stroke. Drop |
| `thelacspace/lucide-compose` | a Lucide pack | Apache-2.0, 1 star, created 2026-05-10 | Too young to lean on |
| `timoseyfarth/tabler-icons-kmp` | a Tabler pack | MIT, 6 stars, last push 2026-01-10 | Not our set |
| `walter-juan/compose-icon-collections` | several packs in one | archived | Drop |
| `loshine/multiplatform-resources-svg` | draws SVG resources through one API on every platform, parsing at run time | Apache-2.0, 0 stars, one push on 2025-12-19 | Too young, and run time parsing is the thing option E gave up on |
| `io.github.fuyuz.svgicon` | SVG icons at run time for Compose Multiplatform, release 2026-01-10 on klibs.io | found by the search, its GitHub page was not found under that name, not examined | Run time SVG, same verdict as E |
| the live Compose docs page on resources | still says "SVG images are supported on all platforms except Android"; for icons it describes Material Symbols as Android XML in the `drawable` folder | read on 2026-10-09 | Confirms the catch we built the script around |

**Two corrections to the first pass.**

1. **svg-to-compose is not stale.** The first pass only looked at `DevSrSouza/svg-to-compose` (last release 2024-09). Its maintained successor is `rafaeltonholo/svg-to-compose` above. The converter row in [SVG handling](svg_Handling.md) says so now.
2. **The `compose-icons` README warning is about Material, not Lucide.** The README says the five Material styles add about 10,000 Kotlin files to a build. Its author writes that the Lucide pack alone (1.6k icons) caused no slowdown in their apps. The Lucide pack is a binary dependency (Android AAR 5.5 MB, JVM jar 5.8 MB, iOS klib 3.4 MB), and a release build normally drops what nothing refers to (R8 on Android, dead code removal in the Kotlin/Native linker). So "it would inflate the app" is weaker than option C's text said. We did **not** measure the release size. What still counts against C is below.

## How other developers get their icons

| Who | The usual way | How sure we are |
|---|---|---|
| Android apps in Kotlin | Material Symbols or Material Icons: the Vector Asset tool of Android Studio writes XML vector drawables, or the `material-icons-extended` artifact is used and the release build keeps only the icons that are used. Other sets come in as SVG converted to XML or to `ImageVector` code (Valkyrie, s2c) | The Compose docs page above and the Valkyrie README. The shrinking is how R8 works, not measured by us |
| iOS apps in Swift | SF Symbols, Apple's own icon set built into the system (Apple platforms only), or vector files (SVG or PDF) in the asset catalog | General knowledge, not checked here: there is no Mac |
| Compose Multiplatform apps | Three ways: an icon pack as a dependency (`compose-icons` and the others above), icons turned into `ImageVector` code once and kept in the repo, or XML vector drawables in the resources folder as the official docs describe | The repos above. JetBrains' own `imageviewer` example copies the icons it needs into Kotlin files |

So we are on the common path: our route is the second of the three, with a script of our own. The first one (a pack as a dependency) is what people choose when they want many icons at once. SF Symbols is not an option for a shared screen, because Android has nothing like it and the app must look the same on both.

## The options side by side

| # | Way to get an icon | Android + iOS | Extra dependency | Can we animate it | Verdict |
|---|---|---|---|---|---|
| A | Material Icons Extended (`material-icons-extended`) | yes, but see below | pinned library | by painter | **Drop** |
| B | Material Symbols as Android XML in the resources folder | yes | none | hard | Shelve |
| C | `compose-icons` library with Lucide (`icons-lucide-cmp`) | yes | one library | by painter | **Runner-up** |
| D | SVG files as resources | **no on Android** | none | no | Blocked |
| E | Decode SVG at runtime (Coil SVG, `decodeToSvgPainter`) | partly | library | no | Drop |
| F | SVG converted to Android XML vector (Android Studio, Valkyrie) | yes | tool once | hard | Shelve |
| G | SVG converted to `ImageVector` code with Valkyrie | yes | tool at build time only | yes, it is code | **Fallback tool** |
| H | SVG converted to `ImageVector` code with our own script | yes | none | yes, it is code | **Chosen for Lucide** |
| I | Drawn by hand (what the app does today) | yes | none | yes | **Keep for our own marks** |
| J | Icon font | not tested | font file | glyph only | Drop |
| K | Material Symbols as variable fonts (`compose-material-symbols`) | yes | one library, 15.6 MB AAR on Android | no, a glyph | **Drop** |
| L | The other converter, `s2c` (svg-to-compose, maintained) | yes | tool at conversion time only | yes, it is code | **Second fallback** |

## Each option with its evidence

### A. Material Icons Extended: drop

- `ComposePlugin.kt` in the Compose Gradle plugin marks `compose.materialIconsExtended` deprecated and pins it to `1.7.3`, with the advice to move to Material Symbols as vector resources (`Repos/compose-multiplatform/gradle-plugins/compose/src/main/kotlin/org/jetbrains/compose/ComposePlugin.kt`). Valkyrie's README quotes Google: Material Icons is no longer maintained.
- JetBrains' own `imageviewer` example copies the icons it needs into Kotlin files, with the comment that the artifact did not work on iOS (`Repos/compose-multiplatform/examples/imageviewer/shared/src/commonMain/kotlin/example/imageviewer/icon/IconMenu.kt`). That is exactly the "icons as our own code" route, from the people who make the framework.
- We would also carry a Material look in an app that has its own design system and no Material 3.

### B. Material Symbols as XML in the resources folder: shelve

- This is the route the official docs describe (icon from the Google Fonts gallery, Android tab, download, put in `drawable`, set `fillColor`). It works on every platform because XML vector drawables are supported everywhere.
- Cons: one manual download per icon from a web page (no script), the Material look, and an XML resource cannot animate its paths without converting it to code anyway. A related report in compose-icons ([#25](https://github.com/composablehorizons/compose-icons/issues/25), open, 4 comments) shows some Material Symbols XML icons drawing wrongly on Android 12L and 16, which we cannot rule out here.

### C. `compose-icons` with Lucide: runner-up

- Repo `composablehorizons/compose-icons`: MIT, 320 stars, last release 2.2.1 on 2025-12-18, last push 2026-01-04, 5 open issues. Ten icon sets, Lucide is `com.composables:icons-lucide-cmp:2.2.1`. Icons are exposed as `ImageVector`s under `Lucide.<Name>`.
- Pros: nothing to write, every Lucide icon available, works on Compose Multiplatform.
- Cons we found:
  - Size of what is carried: a binary of 3.4 to 5.8 MB per platform for all 1.6k icons. A release build probably drops the icons nothing uses (see the second look above), but we did not measure it. The README's warning about thousands of files is about the Material styles, not about Lucide. We need about 30 icons.
  - It follows Lucide with a delay: Lucide's latest release is `1.54.0` from today, the library's last release is from December 2025.
  - Stroke weight cannot be chosen ([#2](https://github.com/composablehorizons/compose-icons/issues/2), open since 2024-08). Lucide's own look changes a lot with the stroke width, and we want a lighter one on large sizes.
  - Rendering reports exist for other sets in it ([#27](https://github.com/composablehorizons/compose-icons/issues/27): solid icons with holes drawn filled, no `EvenOdd`; [#25](https://github.com/composablehorizons/compose-icons/issues/25)), so every update is a visual check we cannot do for iOS here.
  - One more third party in the update chain for something we can own in 30 small files.
- It stays the easy way back if our script ever becomes a burden.

### D and E. SVG files at runtime: blocked or dropped

- D is the owner's first idea. The docs table for `painterResource` lists PNG, JPG, BMP, WebP and Android XML vector. SVG is supported "on all platforms except Android".
- E: `decodeToSvgPainter()` is in the same family (the desktop images page lists it for SVG), and Coil has an SVG decoder for Android. Both give a `Painter` that is parsed at run time and drawn as a picture, so tinting with the theme colours and animating the strokes are poor, and a library is added. Not worth it for a few dozen icons.

### F. SVG to Android XML vector: shelve

Android Studio's Vector Asset tool and Valkyrie ("SVG to XML") both make these. The result is a resource file, which works everywhere, but an agent cannot run the Studio tool from a script, and the XML is not easier to animate than code. Valkyrie can do the same job straight to code, see G.

### G. Valkyrie: the fallback tool

- Repo `ComposeGears/Valkyrie`: Apache-2.0, 901 stars, last push 2026-10-08, IDE plugin 1.7.1 released 2026-09-23, 40 open issues that are almost all ideas. Three forms: IntelliJ and Android Studio plugin, CLI (`valkyrie svgxml2imagevector --input-path ... --output-path ... --package-name ...`), Gradle plugin.
- Pros: actively kept, writes clean `ImageVector` code (backing property or lazy), takes any ordinary SVG (Figma exports, other sets), has an option `--use-path-data-string` that keeps the path text as a string. A Lucide import for the IDE plugin was asked for and the issue closed on 2026-02-10 ([#766](https://github.com/ComposeGears/Valkyrie/issues/766)), so Lucide is a normal input for it.
- Cons: a tool to install (Homebrew, or a release zip that needs a JVM; neither is on this machine yet), output style is theirs, and the stroke weight cannot be chosen at conversion ([#279](https://github.com/ComposeGears/Valkyrie/issues/279), open). We did not run it yet.
- Role: the tool we reach for when an SVG is not Lucide-shaped (a designer's artwork, gradients, transforms). It needs the owner's yes before any download, with file, source and size named.
- `DevSrSouza/svg-to-compose` (MIT, 472 stars) is the older tool of the same kind. Its last release is 0.11.0 from 2024-09-15, 14 open issues, among them [#33](https://github.com/DevSrSouza/svg-to-compose/issues/33) "Stopped working with Android Studio Otter", [#16](https://github.com/DevSrSouza/svg-to-compose/issues/16) big SVG breaks the method size, [#29](https://github.com/DevSrSouza/svg-to-compose/issues/29) short hex colours become black. **Drop this old repo.** Its maintained successor `s2c` is described in the second look above and is the second fallback.

### H. Our own script: chosen for Lucide

- Why it is small: Lucide's files are extremely regular, see the numbers in [SVG handling](svg_Handling.md). Compose already has the hard part, a public `PathParser` that turns SVG path text into path nodes, and `ImageVector.Builder.addPath` that takes them (both read from the 1.12.1 jars with `javap`).
- Pros: no download, no install, no new dependency, output in our house style, the stroke width becomes a parameter, only the icons we use are in the repo, a failure on an unexpected shape is loud (our no-fallbacks rule), and it matches the owner's habit: a boring script in `Code/`.
- Cons: we own it, and it only understands Lucide-shaped files on purpose. A new set means checking its shape first.

### I. Drawn by hand: keep for our own marks

The app draws a few shapes itself today (the ayah rosette, glyphs in the player). No icon set has the marks a Quran app needs, such as the end-of-ayah ornament or juz and hizb signs. Those stay our own drawings. For ordinary icons (close, chevron, play, search) a drawn glyph is not worth it.

### J. Icon font: drop

A font glyph is one colour and cannot be drawn on stroke by stroke. The same `ImageVector` route works on all targets with the same engine. Not tested further.

## Which set: the style choice

All candidates are stroke or fill SVG on a 24 grid, so the pipeline in H takes any of them after a shape check.

| Set | Licence | Size | Current state | Note |
|---|---|---|---|---|
| **Lucide** | ISC, MIT for the Feather-derived ones | 1,877 icons | release 1.54.0 on 2026-10-09, 24.9k stars, 445 open issues | consistent 2 px round stroke; has `mosque`, `moon-star`, `book-heart`, `headphones`, `timer`, `repeat-1` |
| Tabler | MIT | about 6,200 | release 3.49.0 on 2026-10-05, 22.1k stars | more choice, a busier look |
| Phosphor | MIT | six weights per icon | core release 2.0.8 on 2024-02-01, push 2026-01-06 | the only one with duotone, the Kotlin wrappers we found are tiny and old (last push 2023) |
| Material Symbols | Apache-2.0 (Google, not re-checked here) | huge | maintained by Google | the generic Android look we want to leave |
| Feather | MIT | small set | Lucide is its living fork | no reason to pick the parent |

Lucide wins on look (quiet, round, refined), size of the stroke-based set, and because the owner asked for it. I checked 40 icon names we would likely need: 39 exist, only `text-select` does not (a name I took from memory, so look names up in `Repos/lucide/icons/` first).

**Licence duty:** Lucide asks that the ISC notice travels with copies, and the Feather-derived icons (including `x`, `check`, `search`, `chevron-*`, `download`, `info`, `moon`, `headphones`, `music`, `share`, `type`, `plus`, `minus`) carry the MIT notice. Both texts go on the Sources and credits page, as with the fonts.

## Decision

**H for Lucide, I for our own marks, G (Valkyrie) or L (s2c) as the tool for odd SVGs, C as the way back.** The second look (2026-10-09) did not turn up a better option, so the choice stands. Reasons in one place: the owner's instinct was right, the SVGs are simple; the only thing in the way is Android not drawing SVG resources, which a tiny script removes; and we get no extra dependency, no delay behind Lucide, only the icons we use in the repo, and a stroke width we control. The standing rule is in [UI helpers](../../Decisions/ui_Helpers.md).

**To be revised later (owner, 2026-10-09):** the owner wants to look at this choice again, so it stands for now and is not final. The two trials under "What is not known yet" are the way to put numbers behind the next look, and each needs the owner's yes first.

## What would change our mind

- A measured release build with `icons-lucide-cmp` that shows no size cost for the icons we do not use, together with a way to choose the stroke width ([#2](https://github.com/composablehorizons/compose-icons/issues/2)). Then C is the simpler choice and the script can go.
- The script breaking on a Lucide update more than twice, or the need for many icons outside a Lucide-shaped set. Then a maintained converter (G or L) replaces it.
- A converter that writes Lucide's strokes as cleanly as our script does, tested with `s2c` and Valkyrie on the same SVG files.

## What is not known yet

- Two trials would settle the open points, and each needs the owner's yes because something is downloaded (file, source and size named): (a) the `s2c` Linux x64 binary, `s2c-linuxX64-binaries.zip` from the 2.2.1 release of `rafaeltonholo/svg-to-compose` on GitHub, 4.4 MB, to convert five of our Lucide icons and compare the output with our script's; (b) the Maven Central artifact `com.composables:icons-lucide-cmp:2.2.1` (Android AAR 5.5 MB, iOS klib 3.4 MB) in a scratch branch, to measure what a release APK grows by with the 27 icons we use.

- Valkyrie was not run. If a Lucide icon looks wrong from our script, convert the same SVG with Valkyrie and compare; that needs the owner's yes for the download.
- Nothing was rendered yet on a real iOS device (no Mac). Vector painting uses the same Compose code on both, so the risk is low, but the first Mac run must look at the icons.
