# Backgrounds: Home, adhan, player and reader

**Current direction, 2026-12-18.** The pictures of the home, the adhan screen and the player are the [painted landscapes](painted_Landscapes.md), website scenes and simple backgrounds. The drawn scenes in Compose Canvas were removed on the owner's word ([layers](backdrop_Layers.md)). The reader's page backgrounds are still drawn in Canvas on the theme's paper. Revisit the [animation tools](../../Decisions/ui_Helpers.md#choosing-an-animation-tool) when the artwork or authoring needs change.

## Where the picture lives

- **Home and adhan.** Home starts with Ebru, the moving marbling, which is part of the app, and a new reader gets [the first background](#the-first-background) in its place. The adhan keeps its own choice from the same list or follows Home (View all → Follow Home); on its first use it takes Al-Aqsa at sunset. A chosen painting that is not on the phone yet is drawn as Ebru until it is.
- **Choosing.** One Background tab holds every picture (the [layers](backdrop_Layers.md)); a picture comes with its own movement and keeps the light it can show. The compact row shows the current group. View all opens the gallery. The still thumbnails show a download size while a picture is missing. Light and Motion appear where the picture offers them.
- **Previewing.** The expand icon on Starting picture opens [the current scene](../../../../shared/src/commonMain/kotlin/com/example/quran/feature/home/settings/picture/ScenePreview.kt) edge to edge, with its movement. Tap it to hide or show the controls. Close or Back returns to the same tab. Pause affects the preview alone.
- **Time.** The slider under Light → Follow the day and the full-screen slider share one temporary minute. A place with known times uses its own day, with Now to return to live light. Otherwise [a sample day](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/scene/time/PreviewTime.kt) lets the reader explore the light without inventing prayer times. Reset clears that minute. Leaving the picker discards it. Fixed light and the quiet page have no slider.
- **Player and prayer times.** The head of the player, the window of a recording played whole and the prayer times card show the home's painting as a still frame in the light of the hour ([layers](backdrop_Layers.md)).
- **Reading: shader or animation (owner, 2026-12-22).** The first Olive grove and Stillwater were flat line prints and looked poor. What lives from light belongs to a shader, what has a shape that bends belongs to an animation:
  - Stillwater is the painted mountain lake with its water shader, in the light of the hour and independent of the Home. A lake drawn by formulas alone stays behind a real painting.
  - [Olive grove](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/backdrop/grove/OliveGroveBackdrop.kt) is drawn on the theme's paper, so one quiet choice without a picture remains: near branches with olives, soft ones behind them, and one wind that arrives on the left and reaches the tips last. Each leaf is drawn once and then only placed.
  - Pattern stays still on purpose.
- **The Home scene behind the page (owner, 2026-12-22).** The still prints felt flat while listening, so the page can stand over the scene of the Home. Three things keep it a page to read:
  - [SceneVeil](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/backdrop/scene/SceneVeil.kt) takes the lightest veil under which the translation still reads on the brightest place of that scene, for every theme. A website background that is painted again is measured again there.
  - The scene moves only while a surah plays, at 15 pictures a second. Each picture draws the page of words again: at 30 a second the S24+ spent 57 % of one core on a page nobody touched, against 0 % on the plain page. Scrolling stays as smooth as on the plain page.
  - It reaches to the foot of the screen under the player bar, and the words end above the bar.
- **The full view for listening (owner, 2026-12-22).** The same scene over the whole window with one ayah on it, light ink on a dark veil at every hour as in the adhan player. The veil lies only behind the words ([FullScene](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/backdrop/scene/FullScene.kt)), so the scene is clear around them.

## The first background

A new reader gets Mountain lake without asking (owner, 2026-12-24). It becomes the choice of the home at the first start and its download (about 200 KB) runs right after the Quran text, so Home shows Ebru first and the painting as soon as it is here. On an iPhone this matters most: Ebru needs a shader the iOS app does not have yet, so the home is plain until a painting arrives.

- **It is said, not silent.** The [welcome](../Navigation/welcome_Page.md#the-background) shows it on the whole screen with its progress and offers three other paintings. It stands behind the reading of a new reader too. A reader who skips that page sees it in Downloads.
- **Only a new reader.** Someone who had the app before keeps the home as it is, and a choice from a restored backup stays.
- **"Wi-Fi only" holds it** like every other download. Without a connection the page says it is not here and a tap asks again; the app does not ask again by itself at the next start.
- **To change it:** `FIRST_PICTURE` and `WELCOME_PICTURES` in [Scene.kt](../../../../shared/src/commonMain/kotlin/com/example/quran/core/scene/Scene.kt). Paintings only: the website's backgrounds need their list from the server first.

## Where a gesture goes

- In [full-screen preview](../../../../shared/src/commonMain/kotlin/com/example/quran/feature/home/settings/picture/PreviewGestures.kt) a tap shows or hides the controls and a drag does nothing, so letting go after one leaves them as they were. The time slider and buttons keep their own touch targets.
- On Home, a double tap opens the reader where the reading stopped (owner, 2026-12-22), the first ayah before the first reading. The switch **Double tap to read** turns it off, and screen readers have **Continue reading**. Dropped: choosing any view for it as for the slides (those already bring every view, and none brought the reader itself), and a button for it on the quiet home. A single tap does nothing, so no tap has to wait for a second one.
- On Home, [swiping](home_Swipe_Views.md) still opens the assigned view; the painting stays where it is. [Hold the picture](../../../../shared/src/commonMain/kotlin/com/example/quran/feature/home/HomeSceneHost.kt) to open it in the viewer. **Change background** opens the same picker as Settings, starting on **Background**. A hold on the quiet page opens Scene directly. A trial time belongs only to the viewer. Changing the picture returns the reader to Home on Back. Settings still opens **Presets**, and its full-screen preview returns to the same choices. Screen readers can open **Change background** directly or use **Explore background** on a painting. The reader and adhan receive no preview gestures.

## Inventory for the visual review

[ScenePicture](../../../../shared/src/commonMain/kotlin/com/example/quran/core/scene/ScenePicture.kt) defines 23 choices. Ebru, Quiet page and Plain sky come with the app.

| Family | Existing choices | What to look at |
|---|---|---|
| Painted | The twelve [painted landscapes](painted_Landscapes.md) | Each is the painter's shader: judge the hours, the weather and the text bands on the phone, and send changes back to the painter. |
| Website | Nine adhan backgrounds | Check the framing, legibility and movement. |
| Sky | Plain sky | Check the still gradient. |
| On the theme's paper | Quiet page | It should still feel empty. |

[ReaderBackground](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/backdrop/ReaderBackground.kt) offers Plain, Home scene, Pattern, Olive grove and Stillwater. Plain draws nothing. The pattern uses cached geometry and the grove keeps its branches near the edges. Compare reading focus and scrolling against Plain before adding more detail.

## Animation checks

**2026-12-14.** The default look moves continuously. Use the [shared clock](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/motion/canvas/CanvasClock.kt) for perpetual drawing. Its infinite animation policy lets Compose tests reach idle when advancing automatically. A simple loop on frame callbacks can keep the Home navigation test waiting for the breeze to end. Check actual movement separately on the phone.

## Evidence needed

See [phone measurements and limits](../../Investigation/Ui_Assets/Animation/performance.md#tatmain-backgrounds-on-android). Use [device proof](../../Descr/Features/Open/Platform_And_Quality/device_Proof.md) for the existing motion budget. Check foreground and hidden behavior, battery saver, scrolling during playback, dark and light palettes, large text, narrow and wide layouts, RTL, settings restoration and gesture conflicts.
