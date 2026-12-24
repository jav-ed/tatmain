# Home backdrop: picture, light and movement (owner, 2026-11-02)

**Current design, 2026-12-18.** Home and the adhan share one gallery of [painted landscapes](painted_Landscapes.md), website backgrounds and simple pages. The original drawings have been retired. Each painting keeps its own light, movement and weather.

## What the reader chooses

| Layer | Choices | Follows the hour |
| --- | --- | --- |
| Background | twelve painted landscapes (Dunes by the hour, Oasis, Olive tree, By the sea, Mountain lake, Sunlit courtyard, Distant storm, Blue grotto, Rain on glass, Lattice light, Moon of the month, Ebru), the nine backgrounds of the website's adhan player (Al-Aqsa at sunset, Al-Aqsa at blue hour, Makkah, Madinah, Java, Sahel, Andalusia, Dusk, Fjord), Plain sky and the Quiet page on the theme | the paintings only |
| Light | Fixed light or Follow the day, with a temporary preview of the hour or prayer | Follow the day only |
| Motion | Still, Animated or the painting’s own weather. Android offers Rain, Snow, Fireflies and a shared Leaves & petals switch. | no |

**One list, called Background (owner, 2026-12-18, option A).** The presets and the scenes were the same thing under two names, and the adhan's website backgrounds were missing on Home. So there is one tab, Background, on Home and on the adhan's page, holding every picture; a preset's movement became the picture's own (`ScenePicture.ownMovement`: the olive tree comes with its rain, every other picture that can move with its breeze). Light and Motion are tabs only where the picture offers a choice in them. Dropped: a Presets tab beside the backgrounds (two names for one choice), and keeping the website backgrounds on the adhan alone (the reader asked for all of them on Home).

**Finding a picture.** The short row shows the current group. View all opens Sacred places, Gardens & courtyards, Land & water, Skies & weather and Simple. The voice player opens this gallery directly. Each picture appears once. A download icon and size mark a picture the phone still needs. Tap it to download and select when ready. A later choice or dismissal ends the pending selection without cancelling the transfer. Tap a downloading card to pause it. On Home, Plain sky and Quiet page need only the picture row, so the tab bar disappears.

**Offline previews (2026-12-18).** Run `uv run Code/Development/Design/Home_Landscapes/gallery_thumbnails.py` after a change to the hosted paintings or website backgrounds. It verifies source identities and makes small WebPs in `shared/src/commonMain/composeResources/files/background_previews`. The unlit Moon painting has no crescent, so its thumbnail uses the published poster. Ebru, Plain sky and Quiet page draw locally. Opening the gallery does not load twenty full paintings. The olive tree of the thanks page is bundled by `thanks_art.py` beside it ([Thanks](../../Thanks/target_Spec.md)).

**Motion on Android.** Landscape controls the picture itself. Tap any Atmosphere effect once to add it and again to remove it. All four can run over a still or animated picture. With at least one effect on, **Adjust** opens its controls in the same sheet. Only active effects appear, with tabs when there is more than one. **Done** or Back returns to the switches. A drag changes the preview and lifting the finger saves it. Turning a layer off leaves its settings intact. Ebru, Plain sky and Quiet page have no overlays. Makkah and Rain on glass already supply rain, and Java and Sahel already supply insects. These pictures omit the corresponding switch.

| Effect | Presets | Controls |
| --- | --- | --- |
| Rain | Drizzle, Steady, Heavy | Amount, wind, drop size, speed |
| Snow | Gentle, Steady, Blizzard | Amount, flake size, wind, speed |
| Fireflies | Subtle, Glowing, Enchanted | Amount, glow, movement, pulse |
| Leaves & petals → Leaves | Spring, Autumn, Golden | Amount, leaf size, wind, speed |
| Leaves & petals → Petals | Blush, Ivory, Rose | Amount, petal size, wind, speed |

**Adjustments (2026-12-18).** Home and the adhan each use their own `AtmospherePreferences` keys. Older choices without these keys start at Steady for rain and snow and Glowing for fireflies. The snow shader accumulates wind drift separately from descent. Fireflies use separate movement and pulse clocks. This keeps positions continuous when a rate changes. Wind always follows physical left and right.

**Leaves & petals (2026-12-18).** The switch starts off. In Adjust, choose Leaves or Petals. The two share a single layer, so only one falls at a time. Each keeps its palette and four sliders when the reader changes type or switches the effect off. Older settings keep their saved Leaves switch and colours. The first petal palette is Blush. Changing colour alone keeps the motion.

`FALLING_VERTEX` in `FallingLeaf.kt` curls strips in a shared gust. The petal version slows their descent and lets some share a path before drifting apart. `LEAF_FRAGMENT` draws the blades, stems and veins, and `PETAL_FRAGMENT` in `FallingPetal.kt` draws translucent cups with rounded or notched edges. These particles enter from outside the screen, so they can be used across illustrations. Moving a tree’s own branches still needs that painting’s shader.

Andalusia exports one separate mesh with `#define PETAL 1`. The Android scene renderer skips that mesh while Leaves & petals is active. Switching the layer off restores the original scene. This keeps the amount slider in control of the whole fall and avoids mixing leaves with the original petals.

**Keeping a choice.** Compatible effects follow a change of picture. The adhan keeps its own choices unless it follows Home. If its saved picture is unavailable, choosing motion adopts the visible Home picture. A saved `Rainfall` becomes Animated with Rain. The older movement `Rain` still means the painting’s own weather. Where that weather includes a shower, it replaces adjustable rain and selecting adjustable rain returns the weather to Animated. Dust, mist, lattice light and ripples can run with adjustable rain. Snow, Fireflies and the selected falling effect stay as chosen.

**Drawing a frame.** On the existing OpenGL thread, `RainPass` and `ParticlePass` draw after the picture using the visible viewport. A separate clock lets the effects continue while Landscape is Still. Combining effects reduces the count in each layer. Reduced motion stops both clocks and removes overlays without changing saved choices. The small cards stay still.

Run `uv run Code/Development/Design/Home_Landscapes/check_atmosphere.py` with `glslangValidator` installed to compile and link the five programs with the app’s OpenGL ES preludes. Check the result on Android for placement, motion and contrast.

**The words over a website background (agent).** Its sky has no `home` uniform that calms it behind the date, so what stands behind the words was measured on each portrait frame (`PlaceInk`): every sky behind the date is dark enough for the light ink without a veil, and behind the prayer line the floors of Makkah and Madinah are bright, so Home lays a short shade of the lake's colour over the foot of every website background (`PlacePicture`). The ink test checks all ten (`SceneInkTest`).

**Ebru is the start and the stand-in (agent).** It is drawn entirely by its shader, so it is in the app from the first start. A new reader sees it at once, until [the first background](background_Upgrades.md#the-first-background) arrives, and a chosen painting that is not on the phone yet (`ReadyPlaces`) is drawn as Ebru until its download is there (`HomeSettings.drawableWith`).

**Removed, 2026-12-17 and 2026-12-18.** The drawn Tree, Town, Valley and Sundial when the paintings came, then Stillwater, Courtyard, Olive grove and Faint pattern as Home pictures, the lights Turning sky and Light only, the place of the sun (behind or in front of the land), the movements Clouds, Falling leaves, Snow and Fireflies, and the adhan's "lights answer the call", which lit the drawn windows. A saved choice of one of them becomes the nearest the paintings draw: a drawn lake, valley, town or tree the painted Mountain lake, the courtyard the Sunlit courtyard, the grove and the pattern the quiet page, a turning sky the sun and moon, a falling or floating movement none (`ScenePicture.fromSavedName`, `savedLight`, `savedMovement`). The reader's page backgrounds of the reading view (Pattern, Olive grove, Stillwater) are a separate feature and stay.

## Rules the pictures keep

- **The sky is one continuous day** made from the six prayer times of the place: the hour a painting is drawn in comes from them (`SkyMoment.paintedHour`), so its sun follows the hour wherever the reader is. Until a place is chosen a painting shows noon. Fixed light keeps a bright noon.
- **The date stays readable on every painting at every hour.** Each shader calms itself behind the date and the prayer line (its `home` uniform, tuned by the painting's designer): it caps the brightness there, so the light ink reads at 3 : 1 for the big figure and 4.5 : 1 for the lines and the pill about the next prayer at every minute of the day, with no veil of the app's own. The ink is chosen from what stands behind the words (`paintedBehindWords`); if it ever asked for a veil the home stops with a message, because then the shaders and that color no longer agree. A test measures it over whole days.
- **A view onto the picture is the painting too.** The head of the player shows the top of the home's painting as one still frame of its shader, in the same ink (`SceneBand`); the prayer times card shows it in the light of the hour. Behind the quiet page they show the marbling.
- **Nothing moves unless a movement is chosen and allowed.** For a completely still picture, choose Still and turn off each atmosphere effect. The system setting that removes animations also stops all motion, while the battery saver and the low power mode do not (owner, 2026-11-04, [Polish](../Polish/linker_Polish.md)). The small pictures of the choices are drawn still.
- **Android scenes.** The OpenGL thread schedules frames only as needed and limits continuous animation to 30 frames per second. It advances the clocks by the time between frames, capped at 140 ms after a delay.
- **A long press opens the painting in the viewer** at full size, with the hour to try and a pause; the quiet page has nothing to show there, so a press goes straight to the choices.
- **The player bar floats over the home (owner, 2026-11-04 and 2026-12-11).** The sky of the home is dark at night in every theme, so a bar in the theme's card (cream under a night sky) did not belong to it, and a bar that turned into that card when a view was opened made the whole home jump. It floats over the home whatever is open over it, and nothing under it moves. It is a piece of glass over the picture: a tint with the picture frosted under it (Android below 12 cannot blur, so its tint is stronger), written in the ink the home chose; while a view is slid over the picture it is dimmed with it and written light; once a sheet from below has come under it, it is the theme's card floating on the sheet. A page that follows a swipe (the calendar, all surahs, the prayer times, all features) is slid under it the same way: the bar keeps floating and is the theme's card from halfway for a page from the side and at once for a page from above (it reaches the bar only at the end, and the card's colors need a moment), and only once the page covers the home does the bar take its own room under the screens, in one step hidden under the page (2026-12-18: switching at the first move of the finger squeezed the picture to make room and made the pill jump). The views end above it. The picture runs to the foot of the screen under it and the home keeps its lines above it. Its content is the same on every screen: the reciter in a disc, the surah's name in the serif, the ayah and the reciter, and one button inside a gold ring that shows how far the surah is. The lines stand above the bar only while the date leaves them room: `HomeFace` measures it (under the date, the foot must fit: the trail of the slide up with the pill about the next prayer standing on it, and the bar). Where they do not fit, a phone on its side or the largest text on a small phone, the lines stay where they are and the bar floats over them, and the pill about the next prayer, whose words would print through the see-through bar, is not drawn; the trail stays and the slide up still opens the prayer times (2026-11-06). Dropped there: lifting the lines anyway (the date meets the pill), leaving the pill under the bar (two sets of words over one another) and a fixed height of the face as the test (it did not know the large text on a small phone). On every other screen, and on a home on the theme's paper, the bar is the card of the theme under the screen. Weighed on 2026-12-11: the bar's content as the foot of the open card (the home still changes under it) and the bar folded into a disc beside the card (the words are lost); the bar that stays where it is was chosen. The frost is our own two small files, not a library ([Effects and helpers](../../Investigation/Ui_Assets/effects_And_Helpers.md)). In code: the home says how the bar stands (`BarOverPicture`, with the picture's drawing from `core/design/glass`), `PlayerBarPlace` lays the bar over the screens and keeps the room under them for every other screen, `feature/player/bar/` holds the bar and its colors.
- **No writing in any picture.**

## How it is built

**3. The settings page**

| Option | For | Against |
| --- | --- | --- |
| three more rows under today's grid | small | no large preview, so a combination cannot be judged |
| a page with a small card of the home on top and the choices under it (built first, replaced 2026-11-06) | the choices stay in sight while the page scrolls | the card shows the picture alone and is small, so it cannot say whether the date reads, and the veil took two seconds to follow a tap |
| **the page is the home itself at full size with one sheet of choices floating over its foot (chosen, owner 2026-11-06)** | a choice is seen at once on the real home, with its own words and lines; nothing is a stand-in; it is how a phone's own picker works | the sheet covers the foot of the picture until it is put down |
| finished looks first and "Customise" behind | calm | a second page, and it hides the combining the owner asked for (the looks were then folded into the pictures, 2026-12-18) |

How the chosen page is built (owner: a choice shows at once, only the clock moves the sky slowly):

- `HomeFace` draws the home (picture, date, the pill at the bottom, corner button, marks at the edges); `HomeScreen` adds what answers a finger (slides, teaching, player bar). The picker replaces the menu grid with [full-screen preview](background_Upgrades.md). Tapping the scene in the picker collapses or opens the sheet.
- The ink follows the clock at the pace of the sky (2.4 s) on the home only. On the page and in the small cards it changes in the same frame (`sceneLook(atOnce = true)`).
- The sheet floats above the navigation bar. Its grip stays visible when collapsed. Home shows Background, Light and Motion where relevant and omits the tabs when Background is the only choice. The adhan also offers Sound and Display. Home keeps its lines above the collapsed sheet (`barLift`).
- A window under 480 dp tall (a phone on its side) opens with the sheet down. `HomeFace` stands its lines above the head only where the date leaves them room (the same rule as for the player bar: where it does not, the pill about the next prayer is not drawn, the head would cover it), so the head floats over the foot; the sheet may take 85 % of the window there (60 % elsewhere), so a name is not cut at its edge.
- Under Light, Follow the day offers a temporary preview. The shortcuts to local times wrap where they do not fit, keeping Isha reachable. The hour is forgotten when leaving the editor.
- Each compact card shows its name and any remaining download information. When text needs more room, the row can scroll and opens with the current picture in view.

Dropped with the drawn sky: the two windows onto the horizon that showed the sun behind or in front of the land (there is no such choice now).

**Choices that were saved before (agent).** The store keeps the home's choices as one block, and a block that lacks a value stops the load. The first eight values must all be there, the values that came later are optional and take their defaults, and the names of removed pictures, lights and movements become their nearest painted choice (above). A block with fewer than eight values still stops.

**Where the files go.** One library of scenes serves every screen that shows one (owner, 2026-12-04, "Yes, central scenes").

```
core/scene/   ScenePicture.kt (picture and light), SceneMovement.kt, Scene.kt (the three choices and the starting scene), ReadyPlaces.kt
  painted/    the landscapes, their packs and what is on the phone
  web/        the website backgrounds: WebPlace, their catalogue and library of packs (BackgroundCatalogue, WebBackgrounds), the frames on the phone (PlaceShelf)
core/design/scene/
  SceneBackdrop.kt, SceneLook.kt, SkyNow.kt, QuietLook.kt   the background or the quiet page, the ink, the sky of this moment
  time/       the day from the prayer times, the sky colours, the ink finder (SceneInk)
  painted/    the painting over its shader, a still frame for cards, what stands behind the words (the GL surface is in androidMain)
  web/        a website background over the website's own shader (WebScene, the GL surface in androidMain), what stands behind the words (PlaceInk); flag/ holds the flag of Al-Aqsa (its cloth, its canvas, its room on each screen)
  choice/     the sheet, the hour panel and atmosphere controls. gallery/ owns the compact row, full gallery, thumbnails and pending selection
  window/     views onto the scene beside other content (SceneView, SceneBand)
core/home/    HomeSettings.kt (the slides and the home's scene), HomeSettingsStore.kt
feature/home/                   HomeScreen.kt (what answers a finger), HomeFace.kt (what the home looks like: picture, words, marks)
feature/home/settings/picture/  the page of the starting picture: the home itself (HomeFace) with the sheet of choices over its foot
```
