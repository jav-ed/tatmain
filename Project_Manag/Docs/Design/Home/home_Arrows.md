# Home: arrows at the edges that say the home can be slid (2026-10-29)

*The owner looked at the home and said it does not say that it can be slid: "you have no real way of knowing that you can swipe to the right, left, up and down, this needs to become clearer", and left the answer to the agent. This page keeps the options weighed and the direction. It follows [Home redrawn](home_Redrawn.md), whose slim marks it replaces.*

## Options weighed

| Option | Verdict |
| --- | --- |
| A. Keep the slim bars, show them longer | The bars are the weak part, not their time. Dropped. |
| B. A small ring with an arrow at each edge that brings something, always there (the language of the ring round the line at the bottom) | Says "slide this way" at every look and stays quiet: a hairline and a chevron. **Chosen as the base.** |
| C. The names always beside the arrows | Clearest and busiest; at the largest text two names meet on a narrow phone. Names only while the home teaches. |
| D. Tabs flush against the edge, like a drawer | Strong, but the strips at the edges belong to the system (Back, the shade): a finger on a tab would start the system's gesture. The arrows stand inside those strips instead. |
| E. The arrows lean one after the other, as a hand would show the slide | Shows the movement without a picture of a finger. Ongoing motion, so bounded: two rounds per visit, only until the reader has slid once, never with reduced motion. **Chosen.** |
| F. A drawn finger, or a tour of coach marks | The clearest teaching and the heaviest: it covers the quiet picture the home is for. Left for later if the arrows are not enough. |
| G. A tap on an arrow works | A ring with a name under it looks like a button, and a button that does nothing breaks its promise. **Chosen:** a tap brings what the slide brings. |
| H. Teach for the first three starts, or until the first slide | Needs a counter in the store, and counts a start in which nothing was learned. **Until the first slide that brings something**, which needs only the flag the store already has. |

**Direction, a mix:** B for the always-there arrows, E for the lean, G for the tap, H for how long the home teaches, and the names of N11 kept for the teaching.

## 2026-11-01: the rings felt like a click, so a trail stands and a hand teaches

*The owner: the marks "do not really feel like a swipe but rather like a click, which is misleading", asked for icons, animations or "multiple elements" together, and then named the direction: "a hand showing a curve, so the hand follows that curve, and on top of that you have a text", with the animation only at the start, never fighting what the reader does, and a switch for it in the settings.*

**Why the rings read as buttons.** A closed shape round a symbol is the shape of a button in this app, and a name under it is its label. Four of them at the edges say "press one of these", not "go this way". Their tap stays (nothing that looks like a way may be dead), but it is no longer the look.

**What stood until 2026-12-11** (the look and the time it shows changed then, below): a **trail** at each edge that brings something: three Lucide chevrons one behind the other, pointing the way the finger goes, brightest at the inner end, with no ring and no box. It stood still. A finger on it brightened it and brought it a few dp inward, which the one chevron of today keeps.

**What teaches, at the start of a visit until a finger has slid once:** a **hand** (the Lucide pointer) shows each slide in turn: it arrives at the edge, follows a curve drawn inward from the trail (140 dp, bent the same way round for all four, so the four read as one gesture shown from four sides), lifts and goes, and the sentence of the slide ("Slide up for prayer times") stands on a veil where the hand is not going: above the end of the curve for the slide up, below the middle for the others, so it stays clear of the date at any text size ([HandGuide.kt](../../../../shared/src/commonMain/kotlin/com/example/quran/feature/home/slides/HandGuide.kt) holds the timing, [HandCurve.kt](../../../../shared/src/commonMain/kotlin/com/example/quran/feature/home/slides/HandCurve.kt) the drawing). One pass is 1.65 s, two rounds per visit, bounded. With the device asking for less motion the hand never comes and the names stand under the trails for eight seconds instead.

Where the next prayer stands on the arrow of the slide up, the hand of that slide starts beside the arrow and goes up past the pill, never over its words (2026-12-11).

**It never fights the reader.** The first touch of any kind, not only a slide, ends it for that visit (watched before any child takes the touch); the hand dissolves where it is in 120 ms. A view that opens ends it, whichever way it was opened. The first slide ends it for good, and **Home settings, "Show how to slide"** turns it off or on: the switch is the flag the store already has, turned round (on until a finger has slid, off after it, and switching it on shows the hand again).

| Option | Verdict |
| --- | --- |
| Ring and chevron, as before | The look that felt like a click. Dropped as the look, its tap kept. |
| Handle: a bar at the edge and a chevron | The slim bars of N11 read as a scroll bar or a glitch (above); a bar with a chevron keeps that reading. Dropped. |
| **Trail: chevrons fading outwards** | Says "this way" and "go on" without a shape to press. **Chosen as the mark that stands.** |
| Glow: a lit edge | Shows where the edge is, not which way the finger goes. Dropped. |
| **Finger: a hand that glides** | The clearest teaching, and it covers the picture: so only at the start, one slide at a time, never under a finger. **Chosen as the teaching.** |
| Peek: a slice of the view at the edge | Shows what is there, but four slices would cover the picture the home is for, at the edges the system keeps for itself (D above). Dropped. |

## 2026-11-06: the next prayer stands on the trail of the slide up

*The owner, looking at the home on the phone with Fajr as the next prayer: the line says "Fajr tomorrow", and under it three arrows point up, away from the news. "The information about the next prayer is important, but we need to rethink the design: either we push Fajr a bit upwards, or? Try multiple and take the best direction."*

**The reading that was wrong.** A pill in a ring is a button, a trail of chevrons is a way. With the pill at the very foot and the trail above it, the trail pointed away from the pill, at nothing, and the pill looked like the label of an arrow that was somewhere else. In the home's own grammar a name stands on the side of its trail that faces the screen (the names of the three other edges, shown while the home teaches). At the bottom that side is above the trail. So the line is the name of the slide up, and it stands on it.

Five feet were drawn, all with the real face at 384 x 832 dp, with and without the player bar:

| Option | Verdict |
| --- | --- |
| 0. As it was: the trail over a one-line ring at the very foot | The trail points away from the line. This is what was wrong. Dropped. |
| 1. The same one-line ring pushed up, onto the trail | The right order, but "Fajr tomorrow 05:02 · in 7 h 32 min" is a long ring that crowds the trail and wraps at large text. Dropped for the two-tier ring. |
| 2. The chevrons of the slide up inside the ring, the ring as its handle | A closed shape round chevrons is the click look the owner turned down on 2026-11-01. Dropped. |
| 3. The line as a quiet caption under the date, no ring | Calm, but the date block grows downwards where the sun and the moon keep clear of it, the news leaves the foot, and the trail stands bare with no name. Dropped. |
| **4. Two tiers in one ring on the trail: the prayer and its time in the ink, the time left under it in the quiet ink** | The ring is narrower and has a first and a second glance (what and when, then how long). **Chosen.** |

**What is built.** `PrayerPill` ([PrayerPill.kt](../../../../shared/src/commonMain/kotlin/com/example/quran/feature/home/PrayerPill.kt)) stands in the slot of the arrow of the slide up, 4 dp into it (the slot is larger than its chevron), and the arrow keeps its place at the foot whether the line is on or off. The text is a `PrayerLineText` with a `main` and an optional `rest` (nothing under the ring where there is nothing more to say: no place chosen, no times today). The arrow draws no name of its own where the line is the name of that slide (`prayerLineNamesSlideUp`: the line is on and the slide up brings the prayer times). The veil under it holds from the foot to 140 dp, so the first tier lies on a whole veil as the contrast of the ink was worked out for.

**Where the reader put the prayer times on another edge**, or something else up, the ring is a button of its own at the very foot and the arrow of the slide up stands above it with its own name, as before: a pill on the arrow of the Quran would read as "slide up for the prayer times" and it brings the Quran.

**The room rule.** The lines stand above the player bar only while the date leaves them room; what they need is the whole foot (the top of the pill as laid out, or the top of the arrow where the line is off or stands apart). Where there is no room, the arrow stays where it is and the ring is left unseen under what floats, as before.

## 2026-12-11: the arrows only while the home is learned

*The owner finds the chevrons at the four edges ugly when they are there all the time, and chose: only while learning.*

**What is built.** The arrows stand while the reader has not slid the home with a finger yet (`hintSeen` false), together with the teaching hand and also after the hand has finished. After the first slide they are gone. Home settings has **"Always show the arrows"**, off by default, which keeps them; **"Show how to slide"** switched on again brings them back with the hand. The rule lives in `HomeSettings.arrowsShown`. A phone that had saved the old switch ("Arrows at the edges", on for everyone) does not carry it over: the choice has a new key in the store.

| Option | Verdict |
| --- | --- |
| Show them always, finer | Still four marks over the picture on every visit. Dropped. |
| **Only while learning, a switch for those who want them** | The picture is quiet once the slides are known. **Chosen** (owner). |
| Show them for the first few visits | Needs a counter and may stop before anything was learned. Dropped. |

**The look: one finer chevron.** An arrow is now one 24 dp Lucide chevron with a thinner line (1.4 of 24), a little nearer the edge than the leading one of the old three, in the ink at 78 % over a soft veil ([EdgeArrow.kt](../../../../shared/src/commonMain/kotlin/com/example/quran/feature/home/slides/EdgeArrow.kt)). It stands still; a finger or the teaching hand on it brings it to full ink.

| Option for the look | Verdict |
| --- | --- |
| Three 26 dp chevrons, as before | Heavy, and four of them read as noise on the picture. Dropped. |
| Three small fine ones | Almost lost at phone size. Dropped. |
| **One finer chevron** | Calm and still seen at once. **Chosen.** |
| A chevron with the name of what it brings | Words on every edge, and the side names lie across the pictures' palms. Dropped. |

**What stays without them:** the corner button (all features) and the line of the next prayer are the ways in for a reader who does not slide, and a screen reader keeps its named actions. The line of the next prayer keeps its place, so nothing moves when the arrows go.
