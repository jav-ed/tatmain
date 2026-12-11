# The cost of a move on the ayah scrubber

*The owner asked on 2026-11-06, after the scrubber felt good under a thumb, whether sliding and selecting an ayah is implemented in a performant way: "is the implementation performant?" A good feel can hide a cost, so the question was what one move of the finger costs, and where. This page holds the measurement, what it showed and what was changed, so that the next change to the bar, the lens or the page behind them can be judged against it. The rule the work followed, from the owner on 2026-11-07: no animation or detail is taken away, only a clear performance bug is fixed (work done over and over), and only when it is needed. The design of the scrubber is in [the ayah scrubber](../../Design/Navigation/ayah_Scrubber.md), the tools in [how to measure](how_To_Measure.md), the rules of a cache in [caches made on the device](../../Architecture/device_Caches.md).*

## What a move drives

A finger on the bar of the player sheet sends a move at every frame, and each one changes four things: the thumb and the played part of the bar, the lens (the large number and the ruler under it), the headline and the line under the name, and the page behind the lens, which shows the ayah under the finger with the ayat around it, in Arabic and in the translations the reader chose. The first three are small (a placement, some lines and a short text). The page is text: three ayat laid out afresh whenever the ayah changes, and laying out text is the most expensive thing a move can do.

## What was found

The first timing (desktop host, a window of 360 by 780 pixels, a sweep to and fro over Al-Baqara; `scrub_bench.py --density 1`) put a move at 55.6 ms on the coarse sweep (a finger on the bar, about three ayat a move) and 48.8 ms on the fine one (a finger 64 dp above the bar, one ayah a move). Of that, 80 to 87 % was Skia drawing on the CPU, which the test host does and a phone gives to its graphics chip, so the number to read is what is left: 11.1 and 6.3 ms a move of composing, measuring, shaping text and our own code, which the main thread of a phone has too. In that remainder:

- **The page behind was the biggest piece.** One third of the samples that were not drawing sat in the layout of text (`ParagraphKt._nLayout`), and `CurrentAyahPage` was the largest frame of our own code (6.7 %). The page was also changed through an `AnimatedContent`, which keeps the page that is leaving composed next to the new one, so two pages were composed for every ayah the finger passed.
- **The lens was cheap on its own but made everything else compose.** It was given a new `Scrub` object at every move, so the bar and the lens were composed again at every frame; it drew its ruler through an offscreen layer with a gradient mask to fade the ends, and it shaped the text of the numbers again each time.
- **Garbage.** 378 KB were allocated for each move, and the garbage collector ran six times in the warm sweeps.

## What was changed, and why each change holds

| Change | Why it holds | Where |
| --- | --- | --- |
| The finger is state that is read late (`ScrubState`: position, height, whether it holds) | The thumb is placed in `offset {}`, the played part and the ruler are drawn in `drawBehind {}` and a `Canvas`, the screen reader reads it in `semantics {}`: none of these is a composition, so a move places and draws and composes nothing. A read in a composable body would compose the bar and the lens at every frame. | `core/design/components/controls/seek/lens/ScrubState.kt`, `seek/bar/SeekBar.kt`, `seek/lens/ScrubLens.kt` |
| Ticks fade by their own alpha, not through an offscreen layer with a mask | No offscreen buffer and no shader at every frame. The picture is the same to the eye at full size: in the walkthrough of three pictures (light, 360 by 780, `diff_pictures.py`) everything outside the band of the ruler (rows 1050 to 1213 of 1560) is identical to the original lens pixel for pixel, the page behind it included, and inside the band 0.2 to 0.6 % of the picture differs (6,780, 3,916 and 2,509 pixels; 80 to 100 at a tolerance of 3 % a channel): the outline of the large number and the brightness of the marks at the two faded ends. | `ScrubLens.kt` |
| The text of every number is laid out once (`rememberNumberTexts`: a `LazyTable` keeps each layout, and the measurer's own cache is set to one entry because the table replaces it) | A ruler shows the same numbers for most of a sweep; laying them out again is the work of text layout the profile showed. The table is made on the phone while the lens is on screen and goes with it; nothing of it is in the source or the package. Its share is not measured apart from the changes beside it: the original lens already had a measurer cache of 48 entries, and the table keeps every layout of the range instead of the last 48 and saves the key made for each lookup at every frame. | `core/design/components/text/NumberTexts.kt`, `core/cache/LazyTable.kt`, `ScrubLens.kt` |
| The ruler is its own layer (`graphicsLayer {}` on the canvas) | A move redraws the ruler only; the card, its lattice, its shadow and the captions stay as they were drawn. | `ScrubLens.kt` |
| While a finger is down the page changes in place and does not fade between two ayat | An animated change keeps both pages composed for its length; in place there is one page. The picture does not change: the change already had no transition while a finger was down. | `CurrentAyahPage.kt` |

The first three rows are what halved the garbage (the numbers below). The last two show in no number of this host: the garbage is the same with and without them and the times are within the spread. They stay because the code can be read to repeat work (a card recorded again at every move, a second page composed) and they take nothing from what the reader sees, not because a number asked for them. By the owner's rule they are the first to drop if one ever gets in the way.

## The numbers

Desktop host, density 1, the mean of the warm sweeps (the cold one is the first and includes the JIT). "Without the drawing" is what is left of a move after the samples in Skia are taken out; it is the number to compare. The first column is the original code (one run). The middle column is the same code as the last one plus a pace for the page (below; one run). The last column is the code as it is, three runs: the middle one and, in brackets, the lowest and the highest.

| Sweep | | Before | With a pace of 90 ms | Now |
| --- | --- | ---: | ---: | ---: |
| Coarse, three ayat a move | a move, with the drawing | 55.62 ms | 36.08 ms | 42.4 ms (37.6 to 46.2) |
| | without the drawing | 11.06 ms | 6.13 ms | 9.6 ms (8.6 to 10.1) |
| | allocated for a move | 378.5 KB | 118.4 KB | 190.9 KB (190.8 to 190.9) |
| Fine, one ayah a move, 64 dp above | a move, with the drawing | 48.84 ms | 30.24 ms | 37.8 ms (31.2 to 39.4) |
| | without the drawing | 6.33 ms | 3.65 ms | 4.9 ms (4.3 to 5.2) |
| | allocated for a move | 364.8 KB | 104.2 KB | 181.1 KB (181.0 to 181.3) |

**The garbage is the firm number:** it halved on both sweeps (378.5 to 190.9 KB, 364.8 to 181.1 KB), and the three runs agree to 0.3 KB. The times are not firm: the warm sweeps of one run differ by up to 20 ms when another session uses the processor, so a whole move is about a quarter cheaper than before (the runs say between a fifth and a third), and the part that is not drawing about a seventh cheaper on the coarse sweep and a fifth on the fine one. What is left of the work is the work itself: the layout of the ayat of the page (`ParagraphKt._nLayout`) is 43 % of the samples that are not drawing on the coarse sweep and 23 % on the fine one, a new page for every new ayah.

## What the numbers do not say

- **They are not a promise for a phone.** They are the timings of one JVM on a fast desktop processor, with the drawing on the CPU. They compare one version with another. What carries over is the work that is not drawing, and the garbage.
- **The test is gentler than a finger.** Its moves come every 30 to 40 ms of real time and a finger every 8 to 16, so a finger asks for more of everything a move drives, and a saving for each move saves at least as much on a phone.
- **Not measured:** the first move of a touch (the lens card appearing, inside the cold sweep and not apart from it), a sweep over very long ayat (compare runs of the same sweep only), the path with less motion switched on and a turn of the phone in the middle of a drag (read in the code, not run), and the frames of a real phone under the code as it is now. The owner tried the scrubber on the phone on 2026-11-07, on the build from before these changes, and it works; a look at this code on the phone is one line in [on the phone](../../../Live_Working/Owner_Checks/on_The_Phone.md).

## What was left on purpose

`Ruler.marks` still makes a list for each move; it is small next to what was removed and returns to the list only if a reading on the phone shows the garbage collector at work during a sweep. The `AnimatedContent` of the page stays for everything but a finger (a tap on the next ayah, the recitation going on to the next one), where the fade is the point.

**A pace for the page behind the lens was built, measured and left out.** It let the page take the ayah under the finger at most every 90 ms, the newest one when the gap was over (and a finger that lets go was never made to wait). Of everything tried it saved the most, as the middle column shows against the last: on the coarse sweep the garbage fell from 190.9 to 118.4 KB and the part that is not drawing from about 9.6 to 6.1 ms, because the page, the costliest thing a move does, was laid out once for every two or three moves. It was dropped by the owner's rule of 2026-11-07: a pace repeats no work, it changes what the reader sees (the page can trail the finger by up to 90 ms), and the build the owner tried on the phone before any of this, with the page following every move, felt good, so no need was shown. Its code and its test (`PacedValue.kt`, `PacedValueTest.kt`) are in git at commit `61e3ddd`. If a slower phone ever stutters on a fast sweep, it is the first lever to bring back, with the middle column as its case.

## Verdict

Yes, with less than the first reading showed. A move allocates half the garbage it did and costs about a quarter less, and the bar and the lens read the finger only where nothing is composed (placing and drawing), so by construction a move does not compose them again. What a move costs now is mostly the work of showing a new page for each ayah, which is the work itself and no waste. The language did not matter: the cost found was repeated work, and it is removed in Kotlin ([the review](code_Review.md)). What is left to look at is the phone with this code.
