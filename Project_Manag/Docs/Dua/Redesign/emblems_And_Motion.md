# Duas redesign: emblems and motion

*The nine emblems that tell the topics apart (built in Z-D8, 2026-11-06), how the four new ones are drawn, and what moves and how. The pages that use them are in [the pages as chosen](pages.md); the order of building is in [blocks and decisions](blocks_And_Decisions.md). The marks follow the app's own rules: [the Quran mark](../../Design/quran_Mark.md) and the marks of `core/design/marks`.*

## The nine emblems

A medallion holds each emblem. The family has the rules the app's marks already have: no building, no face and no eight-pointed star, one idea for each, opaque tones from `MarkTone` mixed into the colour behind (never transparency, because parts overlap), and every one readable at 40 dp.

| Topic | Emblem | Source | The idea |
| --- | --- | --- | --- |
| Essentials | Open hands | new | the gesture of a dua, with a small flame rising between the hands |
| Prophetic Duas | Olive branch | `MarkKind.OliveBranch` | one line, many leaves |
| Worship & Reflection | Moon | `MarkKind.Moon` | the quiet of the night |
| Family & Community | Honeycomb | `MarkKind.Honeycomb` | cells that hold together |
| Forgiveness & Mercy | Rain with ripples | new | rain that falls and spreads over everything |
| Guidance & Knowledge | Lantern | new | a light that shows the way |
| Protection & Hardship | Date palm | `MarkKind.DatePalm` | a tree that stands in a dry place |
| Provision & Gratitude | Sprout | `MarkKind.Sprout` | what grows from what is given |
| Hereafter | Horizon | new | the sun at the edge of the day |

An emblem belongs to a topic **by the topic's id**: `emblemOfTopic` (`feature/dua/DuaEmblems.kt`) maps the nine ids of the held list to the nine emblems and stops with a message that names the id for one it does not know. There is no default emblem, because a stand-in would hide the change. The same check runs when the list is read (`requireTopicEmblems`, called where the file is parsed, `duaCatalogOrNull`), so a tenth topic stops the load with its id and not the drawing of its tile; the made-up lists of the tests and of the offscreen driver carry real ids since Z-D9.

## The four new marks and what carries them

The geometry has one home, `core/design/marks/emblems/EmblemMarks.kt` (the frame of 100 by 100 that every mark uses, the parts in the order they draw on); this page keeps the idea and what wakes. Tones are `MarkTone` (Faint, Shade, Body, Light, Strong).

| Mark | Parts | What wakes |
| --- | --- | --- |
| Open hands | two mirrored hands, each a thick round stroke for the palm and four thinner strokes for the fingers, spread outward, with a gap between the hands; between the inner fingers a small flame (a faint glow with a strong core, the same two-leaf flame as the lantern's) | the flame rises a little and flickers |
| Rain with ripples | a drop (filled, in the full tone) with a highlight on its left, and under it three ripples, ellipses that are each wider and fainter than the one before | the drop falls, the ripples spread outward |
| Lantern | a ring and a cap on top, a six-sided glass body with two ribs and a glow round a flame of two leaves, a base and a foot | the flame flickers |
| Horizon | a half sun on the horizon line, two arcs round it, seven short rays between them, and two layers of dunes below that end in rounded corners (a hard right angle at their feet cut the picture like a frame) | the rays pulse |

What the code has for them:

- **The shapes** `line`, `ellipse` and `arc` in `Shapes.kt`, beside `leaf`, `curve`, `circle`, `bar`, `polygon` and `crescent`. A stroked ellipse is a ring seen from a slant; an arc that is filled closes straight across, a half disc.
- **One drawing of a `Mark`**, `MarkCanvas.kt` in `core/design/marks/`: the loop that was private to the portrait of a reciter, now shared by it and by the emblems (the two marks on the page of the reciters came out pixel for pixel as they were). A mark is never changed after it is made: drawing scales the canvas, not the path, so a mark is kept and drawn again.
- **The draw-on** in the same file: a stroke is drawn along its length as by a pen (a dash effect over `MarkPart.length`), a filled part grows from the middle of its lower edge and comes in. Each part takes SLOW (420 ms) and begins 24 ms after the part before, so the open hands, with 12 parts, take 684 ms; with less motion asked for the mark is there from the start. A part is measured the first time it is drawn on (`MarkPart.length` and `MarkPart.bounds` are lazy).
- **An enum of its own**, `EmblemKind`, with nine entries, five of which hand over to `markOf`. The four new marks cannot join `MarkKind`: `markKindOf` gives a reciter the mark at `place % MarkKind.entries.size`, so a longer enum would change the mark of every reciter.
- **The order of the hands' parts:** the two hands open at the same time (each step is a part of the left hand and the same part of the right), and the fingers come before the palms, because a palm that was there first with four dots over it looked like a footprint for a moment.
- **On a phone,** the debug build has one more screen, `EmblemsPreviewActivity` (`androidApp/src/debug`, never in the release build): the gallery of the driver's `emblems: on` on the real screen and the real clock. `adb shell am start -n com.javedab.tatmain/com.example.quran.EmblemsPreviewActivity --es theme Night` (any of the nine themes of `AppTheme`, Light when none is given; the system bars follow the theme that is drawn, and a name that is not a theme stops with the names that are).
- **No thumb, on purpose.** The first drawing had one, and every try failed: a thumb as a stroke in a stronger tone made a letter W with the two palms, and one in the tone of the palm made a lump. Without it the four spread fingers and the upright palms read as two open hands, and the picture stays calm at 24 dp.
- **The light is a flame, never a ring with a dot.** The first light, a dot in a faint ring above the hands, looked fine in the sketches and read as an eye on the real screen at 96 dp (a bullseye, or the nazar bead against the evil eye, which has no place beside a dua; in the blue themes it looked most like one). The rest of the tries: a lone dot (a head above raised arms), three rays (a trident), a dot with rays (a second sun beside the Horizon). The flame is the one that reads as light and cannot read as anything else.

## The medallion

`EmblemMedallion` (`core/design/marks/emblems/EmblemMedallion.kt`, with `EmblemMark`, the emblem without the circle) is a circle that holds an emblem, shared by the tile, the header of a topic, the hero of the page of a dua (44 dp, beside the topic's name, drawing itself on as the page opens), the strip of the home slide and (without the circle) the empty state and the resting emblem. Its ground is the soft wash the theme already has, made opaque over what the medallion stands on, because the parts of the emblem are mixed into the ground and a transparent ground would give them no colour to mix into. On the light themes the wash is `highlight` (the tint behind a chosen ayah, a cream); on the dark themes it is the accent at the strength of `highlight`, because the warm tint of a dark theme made a muddy disc under a green or a blue emblem (Dark, Black, Night and the dark contrast theme), and a disc in the family of the emblem is calm. So there is no new colour token and no colour written in a screen. The emblem is drawn in the accent of the theme and fills 75 % of the circle; more, and the dunes of the horizon touch the edge. The sizes the pages give it: 48 dp in a tile and in the strip (the mark about 34 dp), 56 dp in a header, 96 dp for the empty state, and a large faint emblem (200 dp at most, the accent mixed 34 % into the page) for the rest under a short list.

## Movement

Every duration is one of the constants of `Motion.kt` (QUICK 120, STANDARD 220, FOLLOW 300, SLOW 420, DONE 520, CELEBRATION 1100, TRAVEL 600 ms), never a number written in a screen, and every movement goes through `motionSpec` so it snaps when the system removes animations. The sketch the owner saw used close but not identical durations (the wake of an emblem took half a second to a second, the digit 150 ms, the heart 380 ms): the build takes the nearest constant for each and adds none.

| Moment | What moves | Constant |
| --- | --- | --- |
| A page opens | the app's own page transition, unchanged | as the app has it |
| The first page arrives (built in Z-D9: `core/design/motion/Arrival.kt`) | the search field, then today's card 60 ms later, then the tiles 45 ms apart, each rising 10 dp as it fades in with its emblem already drawn (nine drawings at once would be busy, so an emblem draws on where it stands alone, as in the empty state of a search); it plays when the page opens and never again while the reader works on it: not after a turn of the phone, a scroll, a trip into a dua and back, or a cleared search | STANDARD each |
| An emblem appears (built in Z-D8) | each part draws on (a stroke along its length) or grows from its base (a fill), 24 ms after the part before | SLOW |
| A tile is pressed | scale to 0.98 and the border turns gold | QUICK |
| An emblem wakes (built in Z-D15, see [the wake](#the-wake)) | once when an emblem that stands alone has drawn itself on (the header of a topic, the hero of a dua), and on each press of a tile: leaves sway, the flame flickers, the ripples spread, the drop falls, the rays shine and the centre cell pulses, the moon's ring breathes. One run, no loop. The nine tiles do not wake on arrival, because nine at once would be busy | CELEBRATION |
| A topic opens (built in Z-D10: `TopicDelays` in `feature/dua/list/DuaListScreen.kt`) | the search field at once and the emblem of the header drawing itself on, then the rows rise 10 dp as they fade in, 40 ms apart; only the first ten wait their turn and a row past the tenth comes with the tenth, because the rows below the screen are not waited for. It plays once when the page opens and not again after a turn of the phone, a scroll, a trip into a dua and back or a cleared search, as on the first page | STANDARD and SLOW |
| The resting emblem (built in Z-D10: `RestingEmblem.kt`) | fades in 500 ms after the last row has come in, without rising: it rests, it does not answer. Only a short topic has one, see [a topic](pages.md#a-topic) | SLOW |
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
- **What turns, turns about its foot** (the middle of its lower edge, or the `pivot`): leaves, flames and the drop. What swells, swells about its middle.
- **One kind of movement for one idea, set for the smallest place an emblem stands.** The amounts are chosen for the 44 dp medallion of the hero, where a unit of the 100 wide frame is a third of a dp, and a part that moves less than about a dp there is not seen: the first amounts (leaves 5 degrees, flame 14 %, rays 14 %) were gentle to the point of being invisible there. Now the leaves turn up to 9 degrees, the flame stretches by 24 %, narrows by 10 % and leans up to 5 degrees to each side a little behind its stretch (so it wavers and does not only grow), the ripples widen by 22 %, the centre cell swells by 30 %, the rays by 80 % (they are five units long, so they must swell far more than the rest to be seen at all, which is why they have their own `Shine`), the ring of the moon by 9 %, and the drop lifts 7 units. The flames are the smallest parts and the ones to check first. A change of an amount or a new emblem is looked at in a strip of the hero (`filmstrip.py`, enlarged, and `--measure` for how much of the medallion differs from the rest frame at each moment, see [desktop setup](../../Setup/desktop_Setup.md)): a number alone does not say whether a flicker is seen, the enlarged frames do.

| Emblem | What wakes | Wake |
| --- | --- | --- |
| Open hands | the flame between the hands (glow and core) | Flicker, about its foot, leaning a little to each side |
| Olive branch | the leaves along the stem | Sway, each about where it leaves the stem |
| Moon | the thin ring round it | Breathe |
| Honeycomb | the cell in the middle | Pulse |
| Rain with ripples | the drop and its highlight, then the three ripples from the inside out | Fall (it lifts slowly and falls back faster), Spread |
| Lantern | the flame | Flicker |
| Date palm | the fronds | Sway, about the crown |
| Sprout | the three leaves | Sway, each about where it leaves the stem |
| Horizon | the seven rays, one after another round the sun | Shine |

### Reduced motion

With the system's remove-animations setting everything arrives finished: no draw-on, no stagger, no wake, no pop, the pill and the title change at once and a jump scrolls at once. A state is not a movement and stays: the gold border of the card jumped to, the colour of the saved heart. The battery saver never stills these animations (owner, 2026-11-04, [Polish](../../Design/Polish/linker_Polish.md)).

## Details of polish

- Gold is for the names of topics, the chevrons, the border of a jumped-to card and the saved heart; counts and places are the caption style in the secondary colour.
- "Next dua" is a card that names the next dua, so the end of a long page leads somewhere.
- The empty search is a small scene with the open hands, not a line of words alone.
- The only haptic is one light tick when a dua is saved, through `Ticks.kt` (the place of the haptics).
- A tile is one target for a screen reader and says "Forgiveness & Mercy, 4 duas"; its emblem says nothing.
- A touch target is at least 48 dp; the actions of a passage are at least 56 dp high.
