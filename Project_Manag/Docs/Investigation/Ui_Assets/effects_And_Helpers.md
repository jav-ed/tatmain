# Effects and other UI helpers

*Checked 2026-10-09 with `gh` (repo health and open issues) and the library READMEs. The owner asked about "other fancy stuff" beyond icons and animation. This page covers what we found, what we did not look at on purpose, and the trigger that would make us look.*

## What we looked at

| # | Helper | What it is | Android + iOS | State | Verdict |
|---|---|---|---|---|---|
| A | Haze (`chrisbanes/haze`) | blur and glass effects behind a surface (frosted bars and sheets) | yes, plus desktop, macOS, web | 2.2.0 on 2026-12-02, 2,736 stars, Apache-2.0 | **Not taken: ours is one file** |
| B | compose-cupertino (`alexzhirkevich/compose-cupertino`) | iOS-looking widgets | iOS look on all targets | last release `0.1.0-alpha04` from 2024-04, 49 open issues | **Drop** |
| C | Compose Material 3 | the stock widget set | yes | not in this project on purpose | **Not used** |
| D | Shimmer and skeleton placeholders | grey blocks that shimmer while text loads | by hand | an infinite transition and a gradient brush | **Write ourselves when needed** |
| E | HypnoticCanvas | animated shader backgrounds | [Android, iOS and JVM](https://klibs.io/project/mikepenz/HypnoticCanvas) | source review 2026-12-13 | Defer |
| F | Icon libraries and animation libraries | see [Icons](icons.md) and [Animation](Animation/linker_Animation.md) | | | see those pages |

## Haze: not taken, we blur one surface ourselves

**2026-12-11.** The player bar became glass over the home's picture (owner's design pass). Compose already records a drawing into a layer and blurs a layer, so the one surface needs about forty lines of our own (`core/design/glass`), and the rule is that what we can own in a few small files we own. What speaks against Haze for this: about 600 KB of Android archives before shrinking (2.2.0), a third minor release in ten weeks, and open issues on older Android ([#2074](https://github.com/chrisbanes/haze/issues/2074) a 2.2.0 regression of its path for them, [#2065](https://github.com/chrisbanes/haze/issues/2065) first-draw stalls on low-end Android 12, [#1762](https://github.com/chrisbanes/haze/issues/1762) Android 12). Android below 12 gets the glass as a stronger tint with no blur. Look again when a second surface, or one over a scrolling list, wants blur.

- Pros: one API for blur and an experimental refraction "glass" on every target we ship, and active maintenance.
- Cons we found:
  - The 2.0 line is young. 2.0.0 went stable on 2026-09-22 and 2.0.1 followed a week later, after release candidates earlier in the month. The README still says "beta" in places, so the docs lag the releases.
  - Open issues that touch our targets: [#1376](https://github.com/chrisbanes/haze/issues/1376) repeated Android shader compilation in an animated blur, [#1339](https://github.com/chrisbanes/haze/issues/1339) glass edges in low-quality modes, [#1405](https://github.com/chrisbanes/haze/issues/1405) glass can show stale pixels. A Windows freeze ([#1260](https://github.com/chrisbanes/haze/issues/1260)) only touches our desktop test target.
  - Blur is the most expensive thing a phone does in a scrolling list. The README itself says to measure a release-like build on real devices. We have not measured our own frame times on the phone yet (Q13), and the reader has a moving background already.
  - The repository is about 4 GB (history and media), so we did not clone it; `gh` was enough.

## compose-cupertino: dropped

It is a widget kit in iOS style. We have our own design system with the same look on both platforms and no Material, so a second widget kit would split the style. Its last release is an alpha from April 2024 and 49 issues are open.

## Material 3: not used

The project deliberately has no Material 3. Libraries that pull it in (some Haze helpers have `-material3` variants, for example) must not be added just for convenience, see the criteria in [UI helpers](../../Decisions/ui_Helpers.md).

## Shimmer and skeletons: ours, when needed

The app opens from local files, so there are few loading moments. When one comes (the downloads, the first load of a big translation), a shimmer is an infinite transition moving a gradient brush across a grey shape, about thirty lines, and it must respect the reduce-motion setting like the backgrounds do.

## HypnoticCanvas

**2026-12-13.** [HypnoticCanvas](https://github.com/mikepenz/HypnoticCanvas) needs Android API 33 for its shaders. Below that the default brush is transparent. The optional shader bundle includes noncommercial licences. Keep it out. If Still Water needs an effect that Compose drawing cannot give us, compare a permitted core shader with our drawing. First settle the design for API 24 to 32 and reduced motion with the owner, then check iOS and measure frame times on a phone.

## Decision

Haze stays the candidate should blur be needed in more places. For controls see [Control libraries](control_Libraries.md). The standing rule is in [UI helpers](../../Decisions/ui_Helpers.md).
