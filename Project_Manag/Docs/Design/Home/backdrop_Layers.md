# Home backdrop: pictures, light and movement as layers (owner, 2026-11-02)

**Current design, 2026-12-14.** The layers also draw [Stillwater](background_Upgrades.md) and the four downloadable places. The owner chose the drawn scenes over the six photographs (2026-11-02), wants the picture, the light that follows the hour and the movement chosen apart, approved the selection below and the way of building it (part 6), and asked on 2026-11-04 for everything that had been left open to be finished. A choice marked "agent" was made after weighing the options and the owner may overrule it.

The home used to hold one fixed sun for each prayer period, five fixed skies that changed in one cross-fade at each prayer and a photographic desert of six AI-made images ([Options drawn](options_Drawn.md)). The owner asked for a sun that follows the hour, for pictures other than dunes, and for weather that has nothing to do with the hour (falling leaves, rain, snow). The widgets of that selection were drawn first and judged by looking, as the home always is.

## What the reader chooses

| Layer | Choices | Follows the hour |
| --- | --- | --- |
| Scene | Stillwater (the Home default) and Courtyard, drawn; twelve [painted landscapes](painted_Landscapes.md) (Dunes by the hour, Oasis, Olive tree, By the sea, Mountain lake, Sunlit courtyard, Distant storm, Blue grotto, Rain on glass, Lattice light, Moon of the month, Ebru); Olive grove, Faint pattern, Quiet page on the theme | no |
| Light | Fixed light, Sun and moon, Turning sky, Light only | yes |
| Where the sun and moon sit | Behind the picture, In front of it | no |
| Motion | None, Clouds, Falling leaves, Rain, Snow, Fireflies, Breeze | no |
| Presets | Nine combinations that set the four choices above at once (the first is the starting choice) | no |

A picture offers only what it can draw, so no row of the page does nothing: Turning sky and Light only need a sky (the painted pictures draw their own and have none), the place of the sun is offered for the pictures that have a sky and a light that has a sun, Clouds need a sky and Breeze needs something that sways (Stillwater, and the paintings whose shader has weather: all but Ebru). Choosing a picture keeps the light and the movement it can show and drops the rest (`HomeSettings.withPicture`), and a saved block that asks a picture for what it cannot draw stops the load with the names.

The three pictures that sit on the paper of the theme (Olive grove, Faint pattern, Quiet page) stay as they are, outside the layers (agent): light and movement belong to the drawn pictures. Dropped: Contours, Day ring, the photographs, and (owner, 2026-12-17, when the paintings came) the drawn Tree, Town, Valley and Sundial; a saved choice of one of them becomes Stillwater with its light and movement. The Poster stays (agent): it is the one flat, graphic picture (a banded sky, flat hills, a flat round sun) where all the others are soft, and it carries rain, snow and leaves as well as they do; if the owner drops it, it is one picture file, the flat body style and the banded sky.

## Stillwater and ink

**2026-12-14.** The sky and the ink finder share a middle color stop. Stillwater uses its own light at that stop, with the same solar path inputs as the other pictures. Text over dark trees and a pale sky may need more than half shade at dawn. The finder tries the lightest veil that works, up to 68%. [Contrast tests](../../../../shared/src/commonTest/kotlin/com/example/quran/core/design/scene/time/SceneInkTest.kt) cover large dates, weather and the player band. The [background guide](background_Upgrades.md) separates ambient rendering from the gesture preview.

## Rules the layers keep

- **The sky is one continuous day** made from the six prayer times of the place. Until a place is chosen, pictures with a sky show a fixed sunset for the illustration only. The sundial has no shadow then. Fixed light keeps a bright sky without a sun or moon.
- **The land follows the light.** A picture's own colours darken with a lit value of the sky, so a tree at dusk is not daylight green under a dusk sky.
- **The date stays readable on every sky and every picture.** The ink and a veil under the date are chosen from the colours behind the text: 3 : 1 for the big figure, 4.5 : 1 for the lines and for the pill about the next prayer at the bottom (its second tier, the time left, is in the quiet ink, the weaker of the two, so that is the one measured), with the veil as light as it can be. The veil under the pill holds its whole strength from the foot to 140 dp and fades out over the next 80 dp: the pill stands on the trail of the slide up, two tiers tall, so the first tier lies on a whole veil as the contrast was worked out for (the veil is measured in dp from the foot, as the pill is placed). A test measures it over the whole day for every picture. The date grows with the text size, so the home measures where it ends and the foot of its last line is checked as well, with the veil reaching down to it.
- **The sun and moon stay clear of the date.** Their path stays below it as the home lays it out: where the date comes down to the top of the path (the largest text size) the top of the path is pushed down, and a test guards it. Clouds and falling things fade in below the date.
- **Behind or in front.** Behind, the land, the tree and the palms can hide the body and it sets behind them. In front the path is flatter, the halo softer, and the body fades in and out on the path itself so it never jumps from one side to the other. The Light tab shows the difference instead of describing it: two small windows onto the horizon of the chosen picture, the land cutting the sun in the first and the sun standing whole above it in the second (part 3b).
- **Turning sky.** The stars and three lines of stars turn 15 degrees an hour around a point above the screen, so it is seen in the preview more than at a glance. A star under the date is a quarter as bright, so a point of light is never taken for a mark of a letter.
- **Light only** is the sun and the moon as one wide glow, strongest when the body is low, with only a small core in it: a spark for the sun, a small moon of its phase.
- **Rain and snow bring their own sky:** a grey overcast, a dim sun, heavy clouds and no stars, so they never fall under a bright sun; the ink is chosen again for the grey sky and a test measures it. Fireflies shine brightest at night, faintly by day, and at a steady middle glow in the fixed light, which has no night.
- **Nothing falls over the date.** Leaves, rain, snow and fireflies come into view under the foot of the date as the home measures it, and leave again above the pill about the next prayer; the clouds keep to the band of sky under the date.
- **A tree or palms may lie over a date that grows.** At the largest text size the date reaches down to the crown of the tree or the palms, so from where the picture's subject begins the ink is also checked against its color.
- **Nothing moves unless a movement is chosen and allowed.** None leaves the picture still, and the small extras of a picture (the twinkle of the stars, the breathing of the sun's halo, the shimmer and the ring on the water of the oasis) belong to the movement and stop with it. Only the reader's own choice (Still) and the system setting that removes animations make the picture a complete still one; the battery saver and the low power mode do not (owner, 2026-11-04, [Polish](../Polish/linker_Polish.md)). Movement stays inside the motion budget Q13 (one clock, about 30 updates a second, none while the app is not visible, and only the layers that move read it), and the frame times of the moving layers on the real phone are owed before any movement is recommended. The small pictures of the choices are drawn still.
- **Breeze on Home.** After five seconds the [shared scene clock](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/motion/canvas/CanvasClock.kt) samples the slow movement at up to 15 frames per second. Elapsed time still drives the scene. The menu, finger movement, picture viewer and faster effects use their usual timing. With reduced motion, Home stays still.
- **Paint only visible layers.** The lake covers the sky below its horizon. Leave a small overlap there and preserve the highest peaks when sizing the terrain cache. Record a copy for frosted glass only when the player bar is present.
- **The player bar floats over the home (owner, 2026-11-04 and 2026-12-11).** The sky of the home is dark at night in every theme, so a bar in the theme's card (cream under a night sky) did not belong to it, and a bar that turned into that card when a view was opened made the whole home jump. It floats over the home whatever is open over it, and nothing under it moves. It is a piece of glass over the picture: a tint with the picture frosted under it (Android below 12 cannot blur, so its tint is stronger), written in the ink the home chose; while a view is slid over the picture it is dimmed with it and written light; once a sheet from below has come under it, it is the theme's card floating on the sheet. A page that follows a swipe (the calendar, all surahs, the prayer times, all features) is slid under it the same way: the bar keeps floating and is the theme's card from halfway for a page from the side and at once for a page from above (it reaches the bar only at the end, and the card's colors need a moment), and only once the page covers the home does the bar take its own room under the screens, in one step hidden under the page (2026-12-18: switching at the first move of the finger squeezed the picture to make room and made the pill jump). The views end above it. The picture runs to the foot of the screen under it, the home keeps its lines above it and the veil under them rises with the bar. Its content is the same on every screen: the reciter in a disc, the surah's name in the serif, the ayah and the reciter, and one button inside a gold ring that shows how far the surah is. The lines stand above the bar only while the date leaves them room: `HomeFace` measures it (under the date, the foot must fit: the trail of the slide up with the pill about the next prayer standing on it, and the bar). Where they do not fit, a phone on its side or the largest text on a small phone, the lines stay where they are and the bar floats over them, and the pill about the next prayer, whose words would print through the see-through bar, is not drawn; the trail stays and the slide up still opens the prayer times (2026-11-06). Dropped there: lifting the lines anyway (the date meets the pill), leaving the pill under the bar (two sets of words over one another) and a fixed height of the face as the test (it did not know the large text on a small phone). On every other screen, and on a home on the theme's paper, the bar is the card of the theme under the screen. Weighed on 2026-12-11: the bar's content as the foot of the open card (the home still changes under it) and the bar folded into a disc beside the card (the words are lost); the bar that stays where it is was chosen. The frost is our own two small files, not a library ([Effects and helpers](../../Investigation/Ui_Assets/effects_And_Helpers.md)). In code: the home says how the bar stands (`BarOverPicture`, with the picture's drawing from `core/design/glass`), `PlayerBarPlace` lays the bar over the screens and keeps the room under them for every other screen, `feature/player/bar/` holds the bar and its colors.
- **No writing in any picture.**

## How it is built: the options per part

**1. The time model**

| Option | For | Against |
| --- | --- | --- |
| the five fixed periods, the sun moved inside each | smallest change | the sky still changes in one step at each prayer, and the sun cannot follow the hour |
| **one continuous day from the six prayer times (chosen)** | sun and moon follow the hour, one function gives the colours and the light, every place works because the prayer times already hold the place and the date | the sky needs keyframes between the prayers (shares of the day, so a short winter day scales) |
| the real height of the sun from latitude and date | exact | more data, breaks at the poles, and the picture only says where the day stands, as the arc of the prayer page already does |

**2. How a scene is composed**

| Option | For | Against |
| --- | --- | --- |
| one canvas per picture, as today | simple | everything is redrawn on every frame of a movement |
| **stacked layers: sky, bodies, land, movement (chosen)** | the still layers are drawn once a minute and only the movement layer redraws, and the sun in front or behind is the order of two layers | a few more files |
| a scene written as data and read by one renderer | one place for drawing | too much machinery for six pictures |

**3. The settings page**

| Option | For | Against |
| --- | --- | --- |
| three more rows under today's grid | small | no large preview, so a combination cannot be judged |
| a page with a small card of the home on top and the choices under it (built first, replaced 2026-11-06) | the choices stay in sight while the page scrolls | the card shows the picture alone and is small, so it cannot say whether the date reads, and the veil took two seconds to follow a tap |
| the same card drawn as a true miniature of the home, or a wider card on the same page | the words of the home in it / simple | still small / on a small phone the choices fall off the screen |
| **the page is the home itself at full size with one sheet of choices floating over its foot (chosen, owner 2026-11-06)** | a choice is seen at once on the real home, with its own words and lines; nothing is a stand-in; it is how a phone's own picker works | the sheet covers the foot of the picture until it is put down |
| finished looks first and "Customise" behind | calm | a second page, and it hides the combining the owner asked for (the looks are the first tab of the sheet) |

How the chosen page is built (owner: a choice shows at once, only the clock moves the sky slowly):

- `HomeFace` draws the home (picture, date, the pill at the bottom, corner button, marks at the edges); `HomeScreen` adds what answers a finger (slides, teaching, player bar). The picker replaces the menu grid with [full-screen preview](background_Upgrades.md). Tapping the scene in the picker collapses or opens the sheet.
- The ink and the veil follow the clock at the pace of the sky (2.4 s) on the home only. On the page and in the small cards they change in the same frame (`sceneLook(atOnce = true)`).
- The sheet is a card that floats with a margin, so the navigation bar stays over the picture and the system bars keep following the picture (they take one setting for both bars). Its head, the grip and the tabs (Presets, Scene, Light, Motion, Time), is always there; the tabs a picture cannot use are not listed. With the sheet down, only the head stays, and the lines of the home stand above it as they stand above the player bar (`barLift`).
- A window under 480 dp tall (a phone on its side) opens with the sheet down. `HomeFace` stands its lines above the head only where the date leaves them room (the same rule as for the player bar: where it does not, the pill about the next prayer is not drawn, the head would cover it), so the head floats over the foot; the sheet may take 85 % of the window there (60 % elsewhere), so a name is not cut at its edge.
- The cards grow with the text, up to one and a half times. Movements are drawn in the one frame they stand still in; the hour that is tried belongs to the page and is forgotten with it. The six local times on the Time tab wrap to a second line where they do not fit: a row that slides sideways hid the last one (Isha) off the edge with nothing to say that it went on.
- Presets and Scene show names under their cards without another caption. Light and Motion explain what a still image cannot show.

**3b. Showing "behind" and "in front" (agent, 2026-11-06)**

The two places were two chips with a line of words ("They rise and set behind the land"). The words are exact, but the reader has to picture a land and a sun, and nothing on a chip shows which of the two lies over the other. The owner asked for a better way to show what it means to stand behind and in front than text alone.

| Option | Verdict |
| --- | --- |
| 0. Two chips and a line of words (as it was) | Exact, but words about a picture the card does not show. The words stay as the name of the choice and the line under the cards. |
| A. Longer words, or an example ("like a sunset behind a hill") | The same imagining, more reading. Dropped. |
| B. A switch ("Hide the sun behind the land") | A switch for a thing that has two equal places, and the word "behind" again. Dropped. |
| C. A diagram of layers: sky, sun and land as bars with their order marked | Exact but abstract: the reader has to link the diagram to the picture. Dropped. |
| D. A card that plays a sunset | Shows it best, but two moving cards cost a clock in a sheet that stands still on purpose, and a phone that asks for less motion would show nothing. Dropped: the home itself shows it the whole day. |
| E. **Two cards that are windows onto the horizon of the chosen picture, in its light, at dawn with the sun just up (chosen)** | The land cuts the sun on the first card and the sun stands whole above the land on the second: the difference is seen, in the reader's own picture, with no word needed. The code is the home's own, so a card cannot disagree with the home. |

How it is built: `HorizonPreview` draws `PicturePreview` at the shape of a phone held upright (the land stands to the sun there as it does on the home; the small cards of the other tabs are stubbier, and in them the hills of the Olive tree never reach the sun) and 1.25 times as wide as its window, and places it so that both suns stand in the middle of the window, so both cards frame the same part of the picture whatever the picture is. The moment is dawn at any hour of the reader, so the difference can be seen at any time of the day. Behind, the sun stands where the land of the picture hides a good part of it, between a third and three fifths (`SkyScene.cutShare`, a point of its path that each picture states: 2 % for the Dunes, 2.8 % for the Plant, 3 % for the Poster, 3.5 % for the Tree, 7 % for the Oasis whose far bank and palms stand higher, and 0 for the Olive tree, whose hills lie so low that even the foot of the path hides only a third of the sun); in front it stands at 8 %, just past the 7 % over which a body in front fades in, whole in the sky, and in the Oasis and the Olive tree over the palm and the crown. The values were found by looking at the six windows and counting the pixels of the sun in each, not computed: a picture's land has no height to ask for. A new picture with a sky gets its own value the same way. The cards are half a row each, ringed as the other cards are, and they exist only where the choice does something (a picture with a sky and a light that has a sun). `PreviewCard` takes the shape of its picture (`ratio`); the window is 1.3 : 1.

**4. Choices that were saved before (agent)**

The store keeps the home's choices as one block, and a block that lacks a value stops the load. Every new setting therefore breaks every block saved by an older version, and a saved Photographic desert names a picture that no longer exists.

| Option | For | Against |
| --- | --- | --- |
| leave the hard error | the house rule, nothing is released yet | an old block stops the app at the start, and the owner's own phone may hold one |
| **one named upgrade step (chosen)** | the first eight values must all be there, the values that came later are optional and take their defaults, and saved Photograph and Poster become Dunes while Plant becomes Stillwater. A block with fewer than eight values still stops; the reader's backgrounds already have one such step | about ten lines and a test |
| new keys beside the old ones | old data is not touched | two sources of truth for the picture |

**5. Where the files go (agent)**

| Option | For | Against |
| --- | --- | --- |
| everything flat in one `scene/` folder | nothing moves | about thirty files, repeated prefixes, over the nine a folder keeps readable |
| **folders by kind inside `scene/` (chosen)** | each folder holds one kind of thing, a new picture or movement is one file in its folder | `scene/` gets four sub-folders |
| **a shared kit in `core/design/scene/` (chosen 2026-12-04)** | one library of scenes for every screen that shows one | first kept in `feature/home/scene/` while only the home used it; the adhan screen draws the same scenes, so the owner chose central scenes ("Yes, central scenes") and the kit moved, with names of a scene rather than of the home (`ScenePicture`, `SceneLight`, `SceneMovement`, `Scene`, `SceneBackdrop`, `SceneLook`, `SceneInk`, `SkyNow`) |

```
core/scene/   ScenePicture.kt (picture, light, sun place), SceneMovement.kt, Scene.kt (the four choices and the finished looks), drawing/ (our drawn places: the form, the pins, LocalDrawings)
core/design/scene/
  SceneBackdrop.kt, SceneLook.kt, SkyNow.kt   the layers in order, the ink and the veil, the sky of this moment
  time/       the day from the prayer times, the sky colours, the paths of the sun and moon, the ink finder (SceneInk)
  light/      the sky layer, sun and moon (glow, flat, light only), the turning stars
  pictures/   what every picture shares: the stack of layers of a picture with a sky (SkyScene), the ground each gives the ink finder, the helpers of the sheet
    sky/      Stillwater, and the Escarpment behind the drawn places
    painted/  the painted landscapes: the picture over its shader, the ground the ink reads (the GL surface is in androidMain)
    drawn/    the drawn places painted from a downloaded drawing: DrawnLand, DrawnShapes, DrawnScenes, Doves
  movement/   Clouds, Falling (leaves, rain, snow, fireflies), MovementLayer (what comes in under the date)
  choice/     the sheet of choices any scene page uses: its tabs, the rows of cards for looks, pictures, lights and movements, the hour panel, the small picture of a card (PicturePreview, HorizonPreview, PreviewCard)
core/home/    HomeSettings.kt (the slides and the home's scene), HomeSettingsStore.kt
feature/home/                   HomeScreen.kt (what answers a finger), HomeFace.kt (what the home looks like: picture, words, marks)
feature/home/settings/          the page of the settings and the slides
  picture/  the page of the starting picture: the home itself (HomeFace) with the sheet of choices (core/design/scene/choice) over its foot
```

**6. The order of building (owner approved the mix)**

| Path | What it is | Verdict |
| --- | --- | --- |
| 1. The moving sun first | only the time model, built into today's Dunes | its content is blocks 1 and 2 |
| 2. Everything at once | the whole sheet in one change | too big, nothing to try for a long time, the frame cost shows last |
| **3. The skeleton first (the spine)** | the layers and the settings built once with one picture and two lights, then one picture, light or movement at a time | one upgrade of the saved choices, every block can be tried on the phone |
| 4. Looks first | a few finished looks, "Customise" behind | possible later on top of the layers |
| dropped: SVG, Lottie or Rive files | | the sun comes from the hour and the colours from the light, a file cannot do that, and an SVG is not a resource in this app ([UI helpers](../../Decisions/ui_Helpers.md)) |

## The blocks

Each block has its own test only where the test guards something that cannot be seen (the contrast, a jump in the light, a saved choice, the sun clear of a large date). All eight are built.

1. **Time model.** The day from the six prayer times: sky colours, the paths of the sun and the moon, the ink and the veil. Tests: the light never jumps over a day, the contrast floors hold at every hour.
2. **Layers and the Dunes.** The layers, the four new choices in the settings with the named upgrade step, and the Photographic desert out of the list. The sun follows the hour on the Dunes.
3. **The settings page**: first a live preview with the choices under it and the scrubber, since 2026-11-06 the home itself with the sheet of choices (decision 3).
4. **The photographs out:** the six files, their scene, their credit entry, their pages and their line in the asset records.
5. **The pictures:** Oasis (palms on a far bank, a pond that shows them upside down and carries the light), Tree (one tree on three green hills, the sun passes behind its crown), Olive tree (a twisted trunk and a crown of grey green leaves), Stillwater (a mountain lake with firs and wildflowers). Each joins the contrast test; the sun clear of a large date and the veil under it live in code every picture shares and are tested there, not again per picture.
6. **The lights:** Turning sky and Light only.
7. **The movement:** a check for a library first ([Movement libraries](../../Investigation/Libraries/home_Movement_Libraries.md): none fits), then Clouds, Falling leaves, Rain with its grey sky, Snow, Fireflies, the Moving or Still choice, and the clock of the scene (at most 30 updates a second). Frame times on the phone are still owed (Q13).
8. **The rest:** the Breeze (the palms, the Tree, the Olive tree and the firs sway in the one breeze of the reader's olive grove), the Sundial and the Lattice light as whole pictures, and the finished looks.

The drawings are Compose code, so the code is the source of every picture, light and movement.
