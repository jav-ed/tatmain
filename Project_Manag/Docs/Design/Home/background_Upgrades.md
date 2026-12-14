# Backgrounds and Stillwater

**Current direction, 2026-12-14.** Compose Canvas suits the drawings that respond to Tatmain’s time, theme and gestures. This is a working choice. Revisit the [animation tools](../../Decisions/ui_Helpers.md#choosing-an-animation-tool) when the artwork or authoring needs change.

## Where the picture lives

- **Home and adhan.** Stillwater is an optional picture and a finished look with a breeze. Calm dunes remains the default. The [scene adapter](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/scene/pictures/sky/Stillwater.kt) uses the hour, moon phase, body placement, weather and text clearance from [the shared layers](backdrop_Layers.md). With no known hour the lake has no sun or moon to reflect. The player frames the same still scene.
- **Exploring.** Choose Stillwater under Looks or Picture on the Starting picture page, then choose **Explore Stillwater**. The [interactive version](../../Investigation/Ui_Assets/Animation/motion_Lab.md#stillwater) keeps its own time and weather. Done and Back return to the settings. The viewer replaces the picture picker in the same window and restores its saved sheet state on return. The live Home keeps its slides, and the adhan and reader gain no extra touch targets.
- **Reading.** The [shoreline](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/backdrop/StillwaterBackdrop.kt) is a separate print on the theme’s paper. Firs and a low reflection frame the page. Only the small edge highlights move. The existing veil and motion choice apply.
- **Drawing.** Edit the [landscape](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/scene/stillwater/) once for both the lab and the app. It owns the light, terrain cache, meadow and composition. [Canvas motion](../../Investigation/Ui_Assets/Animation/compose_And_Icons.md#reusable-canvas-motion) owns shared timing, glints, wind, firs, stars and touch primitives. The lake and Oasis share glints and ripple geometry. Tree and Olive tree share [seeded leaf clusters](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/scene/pictures/sky/Canopy.kt). Each cluster carries its own highlights through the breeze. The hidden and paused states need their own checks.

## Inventory for the visual review

[ScenePicture](../../../../shared/src/commonMain/kotlin/com/example/quran/core/scene/ScenePicture.kt) defines 17 choices including Stillwater. Four depend on installed drawings. Several pictures are static or theme-based. The first eight layered pictures in the original [layer design](backdrop_Layers.md) are only part of the current inventory.

| Family | Existing choices | What to look at |
|---|---|---|
| Water and sand | Dunes by the hour, Oasis, Stillwater | Light along dune crests, reflections, the palm silhouette and ripples that follow perspective. |
| Plants | Tree, Olive tree, Plant | Branch depth, highlights, leaf silhouettes and gentle wind with the branches moving together. |
| Downloaded places | Town, Valley, By the sea, Courtyard | Distance, lit windows, coastal shimmer and light through arches. Keep availability tied to installed drawings and respect the original artwork. |
| Graphic and architectural | Poster, Sundial, Lattice light | Crisp bands, convincing contact shadows, stone texture and projected light. Preserve the poster's deliberately flat style. |
| Moon | Moon of the month | Phase, glow, quiet star field and separation from the sky. |
| On the theme's paper | Olive grove, Faint pattern, Quiet page | Restrained texture, spacing, edge detail and contrast across palettes. Quiet page should still feel empty. |

[ReaderBackground](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/backdrop/ReaderBackground.kt) offers Plain, Pattern, Olive grove and Stillwater. Plain draws nothing. The pattern uses cached geometry and the grove keeps its branches near the edges. Compare reading focus and scrolling against Plain before adding more detail.

## Evidence needed

See [phone measurements and limits](../../Investigation/Ui_Assets/Animation/performance.md#tatmain-backgrounds-on-android). Use [device proof](../../Descr/Features/Open/Platform_And_Quality/device_Proof.md) for the existing motion budget. Check foreground and hidden behavior, battery saver, scrolling during playback, dark and light palettes, large text, narrow and wide layouts, RTL, settings restoration and gesture conflicts. The Motion Lab checks cover a prototype. They do not prove that the Home, adhan or reading surfaces meet the same bar.
