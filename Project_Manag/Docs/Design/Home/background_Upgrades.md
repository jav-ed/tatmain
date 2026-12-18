# Backgrounds: Home, adhan, player and reader

**Current direction, 2026-12-18.** The pictures of the home, the adhan screen and the player are the [painted landscapes](painted_Landscapes.md), website scenes and simple backgrounds. The drawn scenes in Compose Canvas were removed on the owner's word ([layers](backdrop_Layers.md)). The reader's page backgrounds are still drawn in Canvas on the theme's paper. Revisit the [animation tools](../../Decisions/ui_Helpers.md#choosing-an-animation-tool) when the artwork or authoring needs change.

## Where the picture lives

- **Home and adhan.** Home starts with Ebru, the moving marbling, which is part of the app. The adhan keeps its own choice from the same list or follows Home (View all → Follow Home); on its first use it takes Al-Aqsa at sunset. A chosen painting that is not on the phone yet is drawn as Ebru until it is.
- **Choosing.** One Background tab holds every picture (the [layers](backdrop_Layers.md)); a picture comes with its own movement and keeps the light it can show. The compact row shows the current group. View all opens the gallery. The still thumbnails show a download size while a picture is missing. Light and Motion appear where the picture offers them.
- **Previewing.** The expand icon on Starting picture opens [the current scene](../../../../shared/src/commonMain/kotlin/com/example/quran/feature/home/settings/picture/ScenePreview.kt) edge to edge, with its movement. Tap it to hide or show the controls. Close or Back returns to the same tab. Pause affects the preview alone.
- **Time.** The slider under Light → Follow the day and the full-screen slider share one temporary minute. A place with known times uses its own day, with Now to return to live light. Otherwise [a sample day](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/scene/time/PreviewTime.kt) lets the reader explore the light without inventing prayer times. Reset clears that minute. Leaving the picker discards it. Fixed light and the quiet page have no slider.
- **Player and prayer times.** The head of the player, the window of a recording played whole and the prayer times card show the home's painting as a still frame in the light of the hour ([layers](backdrop_Layers.md)).
- **Reading.** The [shoreline](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/backdrop/StillwaterBackdrop.kt) is a separate print on the theme's paper. Firs and a low reflection frame the page. Only the small edge highlights move. The existing veil and motion choice apply.

## Where a gesture goes

- In [full-screen preview](../../../../shared/src/commonMain/kotlin/com/example/quran/feature/home/settings/picture/PreviewGestures.kt) a tap shows or hides the controls and a drag does nothing, so letting go after one leaves them as they were. The time slider and buttons keep their own touch targets.
- On Home, [swiping](home_Swipe_Views.md) still opens the assigned view; the painting stays where it is. [Hold the picture](../../../../shared/src/commonMain/kotlin/com/example/quran/feature/home/HomeSceneHost.kt) to open it in the viewer. **Change background** opens the same picker as Settings, starting on **Background**. A hold on the quiet page opens Scene directly. A trial time belongs only to the viewer. Changing the picture returns the reader to Home on Back. Settings still opens **Presets**, and its full-screen preview returns to the same choices. Screen readers can open **Change background** directly or use **Explore background** on a painting. The reader and adhan receive no preview gestures.

## Inventory for the visual review

[ScenePicture](../../../../shared/src/commonMain/kotlin/com/example/quran/core/scene/ScenePicture.kt) defines 23 choices. Ebru, Quiet page and Plain sky come with the app.

| Family | Existing choices | What to look at |
|---|---|---|
| Painted | The twelve [painted landscapes](painted_Landscapes.md) | Each is the painter's shader: judge the hours, the weather and the text bands on the phone, and send changes back to the painter. |
| Website | Nine adhan backgrounds | Check the framing, legibility and movement. |
| Sky | Plain sky | Check the still gradient. |
| On the theme's paper | Quiet page | It should still feel empty. |

[ReaderBackground](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/backdrop/ReaderBackground.kt) offers Plain, Pattern, Olive grove and Stillwater. Plain draws nothing. The pattern uses cached geometry and the grove keeps its branches near the edges. Compare reading focus and scrolling against Plain before adding more detail.

## Animation checks

**2026-12-14.** The default look moves continuously. Use the [shared clock](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/motion/canvas/CanvasClock.kt) for perpetual drawing. Its infinite animation policy lets Compose tests reach idle when advancing automatically. A simple loop on frame callbacks can keep the Home navigation test waiting for the breeze to end. Check actual movement separately on the phone.

## Evidence needed

See [phone measurements and limits](../../Investigation/Ui_Assets/Animation/performance.md#tatmain-backgrounds-on-android). Use [device proof](../../Descr/Features/Open/Platform_And_Quality/device_Proof.md) for the existing motion budget. Check foreground and hidden behavior, battery saver, scrolling during playback, dark and light palettes, large text, narrow and wide layouts, RTL, settings restoration and gesture conflicts.
