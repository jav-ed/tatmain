# Effects and other UI helpers

*Checked 2026-10-09 with `gh` (repo health and open issues) and the library READMEs. The owner asked about "other fancy stuff" beyond icons and animation. This page covers what we found, what we did not look at on purpose, and the trigger that would make us look.*

## What we looked at

| # | Helper | What it is | Android + iOS | State | Verdict |
|---|---|---|---|---|---|
| A | Haze (`chrisbanes/haze`) | blur and glass effects behind a surface (frosted bars and sheets) | yes, plus desktop, macOS, web | 2.0.1 on 2026-09-29, 2,590 stars, Apache-2.0 | **Shelve** |
| B | compose-cupertino (`alexzhirkevich/compose-cupertino`) | iOS-looking widgets | iOS look on all targets | last release `0.1.0-alpha04` from 2024-04, 49 open issues | **Drop** |
| C | Compose Material 3 | the stock widget set | yes | not in this project on purpose | **Not used** |
| D | Shimmer and skeleton placeholders | grey blocks that shimmer while text loads | by hand | an infinite transition and a gradient brush | **Write ourselves when needed** |
| E | Compose shaders (AGSL on Android, Skia effects elsewhere) | custom pixel effects | split by platform | not looked at | **Not investigated** |
| F | Icon libraries and animation libraries | see [Icons](icons.md) and [Animation](animation.md) | | | see those pages |

## Haze: shelved with a clear trigger

- Pros: one API for blur and an experimental refraction "glass" on every target we ship, and active maintenance.
- Cons we found:
  - The 2.0 line is young. 2.0.0 went stable on 2026-09-22 and 2.0.1 followed a week later, after release candidates earlier in the month. The README still says "beta" in places, so the docs lag the releases.
  - Open issues that touch our targets: [#1376](https://github.com/chrisbanes/haze/issues/1376) repeated Android shader compilation in an animated blur, [#1339](https://github.com/chrisbanes/haze/issues/1339) glass edges in low-quality modes, [#1405](https://github.com/chrisbanes/haze/issues/1405) glass can show stale pixels. A Windows freeze ([#1260](https://github.com/chrisbanes/haze/issues/1260)) only touches our desktop test target.
  - Blur is the most expensive thing a phone does in a scrolling list. The README itself says to measure a release-like build on real devices. We have not measured our own frame times on the phone yet (Q13), and the reader has a moving background already.
  - The repository is about 4 GB (history and media), so we did not clone it; `gh` was enough.
- Trigger to look again: a design that wants frosted bars or sheets, **after** the frame times on the owner's phone are measured and the reader still has headroom. Then try it behind a setting that can be switched off, like the moving backgrounds.

## compose-cupertino: dropped

It is a widget kit in iOS style. We have our own design system with the same look on both platforms and no Material, so a second widget kit would split the style. Its last release is an alpha from April 2024 and 49 issues are open.

## Material 3: not used

The project deliberately has no Material 3. Libraries that pull it in (some Haze helpers have `-material3` variants, for example) must not be added just for convenience, see the criteria in [UI helpers](../../Decisions/ui_Helpers.md).

## Shimmer and skeletons: ours, when needed

The app opens from local files, so there are few loading moments. When one comes (the downloads, the first load of a big translation), a shimmer is an infinite transition moving a gradient brush across a grey shape, about thirty lines, and it must respect the reduce-motion setting like the backgrounds do.

## Shaders and other fancy things: not investigated

Nobody asked for a design that needs them, and each is platform specific (Android's AGSL needs Android 13, other platforms use Skia's own effect language). Writing them as research now would be guessing. The trigger is a concrete design. The investigation then has to answer: does it work on iOS, what does it cost per frame on the phone, and how does it fall back with reduce motion on.

## Decision

Nothing from this page enters the app now. Haze is the one candidate with a real future, behind the trigger above. Everything else is dropped or ours. The standing rule is in [UI helpers](../../Decisions/ui_Helpers.md).
