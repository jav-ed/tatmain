# Duas redesign: emblems and motion

*The nine emblems that tell the topics apart (built in Z-D8, 2026-11-06, all redrawn as cut gold on 2026-12-22), how they are drawn, and what moves and how. The pages that use them are in [the pages as chosen](pages.md); the order of building is in [blocks and decisions](blocks_And_Decisions.md). The marks follow the app's own rules: [the Quran mark](../../Design/quran_Mark.md) and the marks of `core/design/marks`.*

## The nine emblems

A medallion holds each emblem. The family has the rules the app's marks already have: no building, no face and no eight-pointed star, one idea for each, opaque tones from `MarkTone` mixed into the colour behind (never transparency, because parts overlap), and every one readable at 40 dp.

| Topic | Emblem | Source | The idea |
| --- | --- | --- | --- |
| Essentials | Open hands | new | the gesture of a dua |
| Prophetic Duas | Olive branch | `MarkKind.OliveBranch` | one line, many leaves |
| Worship & Reflection | Moon | `MarkKind.Moon` | the quiet of the night |
| Family & Community | Honeycomb | `MarkKind.Honeycomb` | cells that hold together |
| Forgiveness & Mercy | Rain on water | new | rain that falls and spreads over everything |
| Guidance & Knowledge | Lantern | new | a light that shows the way |
| Protection & Hardship | Date palm | `MarkKind.DatePalm` | a tree that stands in a dry place |
| Provision & Gratitude | Ear of grain | `MarkKind.EarOfGrain` | what is given grows many times over |
| Hereafter | Horizon | new | the sun at the edge of the day |

An emblem belongs to a topic **by the topic's id**: `emblemOfTopic` (`feature/dua/DuaEmblems.kt`) maps the nine ids of the held list to the nine emblems and stops with a message that names the id for one it does not know. There is no default emblem, because a stand-in would hide the change. The same check runs when the list is read (`requireTopicEmblems`, called where the file is parsed, `duaCatalogOrNull`), so a tenth topic stops the load with its id and not the drawing of its tile; the made-up lists of the tests and of the offscreen driver carry real ids since Z-D9.

## Cut gold: the hand they are drawn in

Every form is cut along its middle into a side the light falls on and a side in shade, as gold is worked, and the light comes from the left. That is what makes one family of nine different things, and it stays clear at 40 dp because it needs two flat tones and no line inside.

Chosen on 2026-12-22 after the owner doubted the drawings ("Maybe we want to redraw them, make it even better"). The marks before it were flat shapes in half-strong tones: they looked grey, the leaves and the sprout were too thin to be seen, and each was drawn in another hand. Dropped: a **fine line** drawing (elegant when large, thin and busy at 88 dp, the grain and the hands most) and an **engraved** one (one tone with the cuts left open; between the two, without the depth).

The drawings live in `core/design/marks/drawings/`: `CutShapes.kt` has the shapes that are cut (a leaf along its rib, a finger, two halves of any form), `Shapes.kt` the plain ones, and the marks stand by kind in `NatureMarks.kt`, `GeometryMarks.kt`, `SacredMarks.kt` and `DuaMarks.kt`. The reciters without a photograph have the same marks, so they were redrawn with them; only the Kaaba stayed as it was, it was already drawn in lit and shaded sides.

- **The shaded side is bronze, not gold mixed with the ground** (`shadeOf` in `MarkMedallion.kt`). Mixed into the green glass it turned olive, and mixed into black it turned grey in the themes whose gold is pale (light, sepia).
- **Two sides are one piece** (`MarkPart.joined`): they are drawn on and wake together, or a gap opens along the cut.
- **Nothing round with a dot in it, and no closed rings under the drop:** both read as an eye, which has no place beside a dua. The first light over the hands was such a ring; the flame that followed it crowded the hands and is gone as well, the gesture alone says it.
- **The hands have thumbs and sleeves.** Without them the fingers read as a plant or a glove.

What the code has for them:

- **One drawing of a `Mark`**, `MarkCanvas.kt` in `core/design/marks/`, shared by the emblems and the marks of the reciters. A mark is never changed after it is made: drawing scales the canvas, not the path, so a mark is kept and drawn again.
- **The draw-on** in the same file: a stroke is drawn along its length as by a pen (a dash effect over `MarkPart.length`), a filled part grows from its pivot, or from the middle of its lower edge, and comes in. Each piece takes SLOW (420 ms) and begins 24 ms after the piece before; with less motion asked for the mark is there from the start. A part is measured the first time it is drawn on (`MarkPart.length` and `MarkPart.bounds` are lazy).
- **An enum of its own**, `EmblemKind`, with nine entries, five of which hand over to `markOf`. The four new marks cannot join `MarkKind`: `markKindOf` gives a reciter the mark at `place % MarkKind.entries.size`, so a longer enum would change the mark of every reciter.
- **On a phone,** the debug build has one more screen, `EmblemsPreviewActivity` (`androidApp/src/debug`, never in the release build): the gallery of the driver's `emblems: on` on the real screen and the real clock. `adb shell am start -n com.javedab.tatmain/com.example.quran.EmblemsPreviewActivity --es theme Night` (any of the nine themes of `AppTheme`, Light when none is given; the system bars follow the theme that is drawn, and a name that is not a theme stops with the names that are).

## The medallion

`EmblemMedallion` (`core/design/marks/emblems/EmblemMedallion.kt`) is a circle that holds an emblem: gold on the dark glass of the theme (`hero`, the ornament colour of the hero) with a fine golden edge, on light and dark pages alike, so a topic looks the same wherever it is met. It stands in the circles of the first page and in their rows at large text. Without the circle the same gold emblem (`EmblemOnGlass`) stands on the stage of a topic, of a dua and of today's dua. The empty state draws the plain `EmblemMark` in the accent on the page. The emblem fills 68 % of the circle. `EmblemMedallion` is a `MarkMedallion` (`core/design/marks/MarkMedallion.kt`), and so is the face of a reciter without a photograph: beside the photographs a pale mark on paper looked like a picture that is missing.

Chosen on 2026-12-22 (the owner: "we need to upgrade the dua page as well") over the soft wash with the emblem in the accent, which was calm and read as a grey icon, and over tall tiles with the emblem grown out of their corner, which show six of the nine topics where the circles show all.

## Movement

Every duration is one of the constants of `Motion.kt` (QUICK 120, STANDARD 220, FOLLOW 300, SLOW 420, DONE 520, CELEBRATION 1100, TRAVEL 600 ms), never a number written in a screen, and every movement goes through `motionSpec` so it snaps when the system removes animations. The sketch the owner saw used close but not identical durations (the wake of an emblem took half a second to a second, the digit 150 ms, the heart 380 ms): the build takes the nearest constant for each and adds none.

| Moment | What moves | Constant |
| --- | --- | --- |
| A page opens | the app's own page transition, unchanged | as the app has it |
| The first page arrives (built in Z-D9: `core/design/motion/Arrival.kt`) | the search field, then today's dua 60 ms later with its emblem drawing itself on, then the topics 45 ms apart, each rising 10 dp as it fades in with its emblem already drawn (nine drawings at once would be busy, so an emblem draws on where it stands alone); it plays when the page opens and never again while the reader works on it: not after a turn of the phone, a scroll, a trip into a dua and back, or a cleared search | STANDARD each |
| An emblem appears (built in Z-D8) | each part draws on (a stroke along its length) or grows from its base (a fill), 24 ms after the part before | SLOW |
| A topic is pressed | its circle gives way to 0.95 | QUICK |
| An emblem wakes (built in Z-D15, see [the wake](#the-wake)) | once when an emblem that stands alone has drawn itself on (the stage of a topic, of a dua and of today's dua), and on each press of a topic: leaves sway, the flame flickers, the ripples spread, the drop falls, the rays shine and the centre cell pulses, the moon breathes and the hands rise a little. One run, no loop. The nine topics do not wake on arrival, because nine at once would be busy | CELEBRATION |
| A topic opens (built in Z-D10: `TopicDelays` in `feature/dua/list/DuaListScreen.kt`) | the search field at once and the emblem of the stage drawing itself on, then the rows rise 10 dp as they fade in, 40 ms apart; only the first ten wait their turn and a row past the tenth comes with the tenth, because the rows below the screen are not waited for. It plays once when the page opens and not again after a turn of the phone, a scroll, a trip into a dua and back or a cleared search, as on the first page | STANDARD and SLOW |
| A dua opens | the first three cards rise 40 ms apart, the others do not wait | STANDARD |
| The pill | rises into view and leaves at the top, the digit rolls up when the number changes | STANDARD, digit QUICK |
| The bar title | crossfades between "Duas" and the dua's name | QUICK |
| A jump | the list scrolls to the card, and its border turns gold for about a second | TRAVEL |
| The heart (built in Z-D15: `SaveHeart.kt`) | a tap that saves pops the heart (0.6, then 1.3, then 1) while a gold ring spreads from the glyph to the edge of the button and fades. The pop belongs to the tap: a dua that was saved before the page opened, or the next dua the foot brings, shows its heart still, and taking a dua out is a quiet change of the glyph | FOLLOW and DONE |
| Listen becomes Pause (built in Z-D15: `ListenAction.kt`) | the symbol in the ring and the word change with a crossfade; no loop, because the player already shows what plays | QUICK |

### The wake

`core/design/marks/MarkWake.kt` is the whole of it: the enum `Wake` (None, Sway, Flicker, Spread, Fall, Pulse, Shine, Breathe), the length of a run (`MARK_WAKE_MILLIS`, the CELEBRATION time) and `wakeFrame(wake, progress, order)`, which gives the turn, the stretch and the shift of one part at one moment. A `MarkPart` carries its `wake` and, where it should turn about a point other than its foot, a `pivot`; `drawMark` moves the parts that carry a wake and draws the others as they were. The marks of the reciters share five of these shapes and carry the same tags, but nothing on their pages asks for a wake, so they stay as they were. `MarkCanvas` plays one run when `wake` is raised or, with `wakeAfterDrawOn`, once after the drawing on; a press that comes while a run is still going starts it again.

- **Every movement begins and ends at rest,** so a wake leaves the mark exactly as it found it and nothing jumps when it starts or ends (a test holds this for every wake, every position among the parts, and a progress outside the run).
- **Parts that move the same way follow each other** (`order`): the leaves of a branch, the rays of the sun and the ripples of the water are a little apart, and the last still ends before the run does.
- **What turns, turns about its foot** (the middle of its lower edge, or the `pivot`): leaves, flames, the drop and the hands. What swells, swells about its middle.
- **One kind of movement for one idea, set for the smallest place an emblem stands.** The amounts are chosen for an emblem of 34 dp, where a unit of the 100 wide frame is a third of a dp, and a part that moves less than about a dp there is not seen: the first amounts (leaves 5 degrees, flame 14 %, rays 14 %) were gentle to the point of being invisible there. Now the leaves turn up to 9 degrees, the flame stretches by 24 %, narrows by 10 % and leans up to 5 degrees to each side a little behind its stretch (so it wavers and does not only grow), the ripples widen by 22 %, the centre cell swells by 30 %, the rays by 80 % (they are five units long, so they must swell far more than the rest to be seen at all, which is why they have their own `Shine`), the moon by 9 %, and the drop lifts 7 units. The flames are the smallest parts and the ones to check first. A change of an amount or a new emblem is looked at in a strip of the stage of a dua (`filmstrip.py`, enlarged, and `--measure` for how much of the medallion differs from the rest frame at each moment, see [desktop setup](../../Setup/desktop_Setup.md)): a number alone does not say whether a flicker is seen, the enlarged frames do.

| Emblem | What wakes | Wake |
| --- | --- | --- |
| Open hands | both hands | Fall: they rise a little and settle, as hands do when a dua begins |
| Olive branch | the leaves along the stem | Sway, each about where it leaves the stem |
| Moon | the crescent | Breathe |
| Honeycomb | the cell in the middle | Pulse |
| Rain on water | the drop, then the three waves from the inside out | Fall (it lifts slowly and falls back faster), Spread |
| Lantern | the flame | Flicker |
| Date palm | the fronds | Sway, about the crown |
| Ear of grain | the kernels and the leaves | Sway, each about where it leaves the stalk |
| Horizon | the seven rays, one after another round the sun | Shine |

### Reduced motion

With the system's remove-animations setting everything arrives finished: no draw-on, no stagger, no wake, no pop, the pill and the title change at once and a jump scrolls at once. A state is not a movement and stays: the gold border of the card jumped to, the colour of the saved heart. The battery saver never stills these animations (owner, 2026-11-04, [Polish](../../Design/Polish/linker_Polish.md)).

## Details of polish

- Gold is for the names of topics, the chevrons, the emblems and the saved heart; counts and places are the caption style in the secondary colour.
- "Next dua" is a card that names the next dua, so the end of a long page leads somewhere.
- The empty search is a small scene with the open hands, not a line of words alone.
- The only haptic is one light tick when a dua is saved, through `Ticks.kt` (the place of the haptics).
- A topic is one target for a screen reader and says "Forgiveness & Mercy, 4 duas"; its emblem says nothing.
- A touch target is at least 48 dp; the actions of a passage are at least 56 dp high.
