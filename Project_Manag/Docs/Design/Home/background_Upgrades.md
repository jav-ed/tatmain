# Backgrounds and Stillwater

**Current direction, 2026-12-14.** Compose Canvas suits the drawings that respond to Tatmain’s time, theme and gestures. This is a working choice. Revisit the [animation tools](../../Decisions/ui_Helpers.md#choosing-an-animation-tool) when the artwork or authoring needs change.

## Where the picture lives

- **Home and adhan.** Home starts with Stillwater in a breeze. Saved choices stay in place. The adhan keeps its own choice or follows Home. The [scene adapter](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/scene/pictures/sky/Stillwater.kt) uses the hour, moon phase, body placement, weather and text clearance from [the shared layers](backdrop_Layers.md). Before a place is chosen the lake reflects a painted sunset. It supplies no time to the calendar, the sundial or the prayer line. The player frames the same still scene.
- **Choosing.** A preset sets the scene, light, position of the sun and moon, and motion together. Lake breeze is the first preset. Scene changes only the artwork and keeps the choices it can show. Both rows use the card name alone. Light and Motion adjust the individual layers. The small cards stand still.
- **Previewing.** The expand icon on Starting picture opens [the current scene](../../../../shared/src/commonMain/kotlin/com/example/quran/feature/home/settings/picture/ScenePreview.kt) edge to edge, including the selected weather. Tap the sky or land to hide or show controls. Close or Back returns to the same tab. Pause affects the preview alone. The [Stillwater study](../../Investigation/Ui_Assets/Animation/motion_Lab.md#stillwater) in Motion Lab uses the same camera and water primitives.
- **Time.** The tab and the full-screen slider share one temporary minute. A place with known times uses its own day, with Now to return to live light. Otherwise [a sample day](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/scene/time/PreviewTime.kt) lets the reader explore the light without inventing prayer times. Reset clears that minute. Leaving the picker discards it. Fixed light and scenes independent of the hour have no slider.
- **Reading.** The [shoreline](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/backdrop/StillwaterBackdrop.kt) is a separate print on the theme’s paper. Firs and a low reflection frame the page. Only the small edge highlights move. The existing veil and motion choice apply.
- **Drawing.** Edit the [landscape](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/scene/stillwater/) once for both the lab and the app. It owns the light, terrain cache, meadow and composition. [Canvas motion](../../Investigation/Ui_Assets/Animation/compose_And_Icons.md#reusable-canvas-motion) owns shared timing, glints, wind, firs, stars and touch primitives. Home lowers the mountain ridges and their reflections together to leave a strip of sky for the flock below the date. The separate Motion Lab study has more vertical space for the peaks. The lake and Oasis share glints and ripple geometry. The [horizon](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/scene/light/HorizonLayer.kt) draws wisps and gives Stillwater, Oasis, Valley and By the sea a small flock in daylight and at sunset. Rain and snow replace it with heavier clouds. Tree and Olive tree share [seeded leaf clusters](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/scene/pictures/sky/Canopy.kt). Each cluster carries its own highlights through the breeze. The courtyard uses the openings and lamp positions in the downloaded drawing to place stone trim, lanterns and light on the paving. The hidden and paused states need their own checks.

## Where a gesture goes

- In [full-screen preview](../../../../shared/src/commonMain/kotlin/com/example/quran/feature/home/settings/picture/PreviewGestures.kt), drag to look across a layered landscape. Trees and nearby ground move farther than ridges. The moon study, sundial, lattice and paper designs stay framed. The time slider and buttons keep their own touch targets.
- Tap water in Stillwater, Oasis or By the sea. [WaterSurface](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/scene/WaterSurface.kt) maps the touch into the water using the lake bank or the downloaded quay. Rings sit behind the foreground. With reduced motion, the camera stays still and a brief stationary ring acknowledges a tap. Screen reader actions offer panning, centering and ripples where available.
- On Home, [swiping](home_Swipe_Views.md) still opens the assigned view. A moving landscape follows the same slide progress. Horizontal swipes shift the land by depth and vertical swipes move the framed picture. The date, controls and menu remain independent. For free panning, [hold the landscape](../../../../shared/src/commonMain/kotlin/com/example/quran/feature/home/HomeSceneHost.kt) until the viewer opens, then lift and drag. The screen-reader action is “Explore background”. Close or Back discards the trial time and pan. The reader and adhan receive no preview gestures.

## Inventory for the visual review

[ScenePicture](../../../../shared/src/commonMain/kotlin/com/example/quran/core/scene/ScenePicture.kt) defines 15 choices. Poster and Plant repeated motifs with less depth. Both settings stores read saved Poster as Dunes and Plant as Stillwater, retaining light, placement and motion. Four depend on installed drawings. Several pictures are static or theme-based. The first eight layered pictures in the original [layer design](backdrop_Layers.md) are only part of the current inventory.

| Family | Existing choices | What to look at |
|---|---|---|
| Water and sand | Dunes by the hour, Oasis, Stillwater | Light along dune crests, reflections, the palm silhouette and ripples that follow perspective. |
| Orchards | Tree, Olive tree | Terraces, cypresses, highlights, leaf silhouettes and gentle wind with the branches moving together. |
| Downloaded places | Town, Valley, By the sea, Courtyard | Distance, lit windows, the sail and its reflection and light through arches. Keep availability tied to installed drawings and respect the original artwork. |
| Architecture | Sundial, Lattice light | Contact shadows, stone texture and projected light. |
| Moon | Moon of the month | Phase, glow, arc of starlight and separation from the sky. |
| On the theme's paper | Olive grove, Faint pattern, Quiet page | Restrained texture, spacing, edge detail and contrast across palettes. Quiet page should still feel empty. |

[ReaderBackground](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/backdrop/ReaderBackground.kt) offers Plain, Pattern, Olive grove and Stillwater. Plain draws nothing. The pattern uses cached geometry and the grove keeps its branches near the edges. Compare reading focus and scrolling against Plain before adding more detail.

## Animation checks

**2026-12-14.** The default look moves continuously. Use the [shared clock](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/motion/canvas/CanvasClock.kt) for perpetual drawing. Its infinite animation policy lets Compose tests reach idle when advancing automatically. A simple loop on frame callbacks can keep the Home navigation test waiting for the breeze to end. Check actual movement separately on the phone.

## Evidence needed

See [phone measurements and limits](../../Investigation/Ui_Assets/Animation/performance.md#tatmain-backgrounds-on-android). Use [device proof](../../Descr/Features/Open/Platform_And_Quality/device_Proof.md) for the existing motion budget. Check foreground and hidden behavior, battery saver, scrolling during playback, dark and light palettes, large text, narrow and wide layouts, RTL, settings restoration and gesture conflicts. The Motion Lab checks cover a prototype. They do not prove that the Home, adhan or reading surfaces meet the same bar.
