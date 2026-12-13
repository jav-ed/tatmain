# Decision: starting the recitation from an ayah the reader chooses (R14)

**Status (2026-10-21):** the agent's choice after weighing the options below, owner may overrule. The owner said it was "terribly hard to select an ayah and play from there" and that app ergonomics are very important. Before this, the only way was a long press on the ayah (nothing on screen hints at it), then a search for the first row of a sheet with a dozen rows; a plain tap did nothing. The play button of the top bar plays from the first ayah in view, so it cannot start at an ayah the reader is looking at lower down.

## What a good way has to be

One obvious step, found without being told, big enough for a thumb, calm (nothing pops up that has to be dismissed over and over), and the long press for the whole sheet stays for who knows it.

## The options

| Option | For | Against |
| --- | --- | --- |
| **A. A tap chooses the ayah, a small bar offers "Listen from here" (chosen as the base)** | the gesture everyone tries first; one tap to choose, one to listen; the ayah is marked so the reader sees what will play; the same words in the same place every time | a tap while reading now shows a bar (it goes when the finger drags the list, on a second tap on the ayah, or when something is picked) |
| B. The ayah number becomes the play button | one tap, no bar | nothing says that the number plays, the target is small, and the number sits in different places in the four layouts |
| C. The play button of the top bar names the ayah ("From 34") | no new element | only the ayah at the top, so it does not solve choosing one |
| D. Keep the long press, make the sheet start with one big "Listen from here" | no new gesture to learn | the gesture stays hidden, which was the problem |
| E. A double tap plays | fast for who knows it | hidden too, and a double tap makes a single tap wait before it acts |
| F. A swipe on the row reveals play | familiar from mail apps | collides with the edge gesture for Back on Android, hidden |

**The mix:** A is the way in. The long press still opens the whole sheet at once (D's wish, kept as it is). The bar has Save (the star, one tap, it stays open) and **More**, which opens the whole sheet for the ayah, where "Choose a range from here" and the page and juz rows are. B and C are not built: B only if the owner wants a second way, C costs nothing later.

## How it behaves

- A tap marks the ayah with the same soft wash a chosen run has, and the bar rises over the bottom of the reader, above the player bar when one is there. The bar is one big button "Listen from here", then Save and More, each at least 48 dp.
- Listening from here ends the choosing and the recited ayah is marked as always. While something already plays, the same button jumps there.
- A second tap on the same ayah lets it go, a tap on another ayah moves the mark, a finger dragging the list takes the bar away (the list that follows the recitation by itself does not), and a long press, More or the range choosing replace it with their own.
- While a run of ayat is being chosen the tap keeps its old job (it moves the end of the run) and the range bar is shown, never both.
- The ayah announces "Choose this ayah" to a screen reader and "Ayah actions" for the long press.

## Seen and not tested

Pictured offscreen on a phone-sized screen, tapped and played (`press: 1`, then `tap: Listen from here`): the mark, the bar, and the recitation starting at the tapped ayah. No flow test is written because the owner asked to skip tests; one is justified (benefit about 7: this is the main way to listen from an ayah, and only a UI test notices a tap that stops working): tap an ayah, tap "Listen from here", the engine's first file is that ayah's. The bar on a real phone is still to look at (thumb reach, the gesture handle).

**Look, changed 2026-10-21 (N11 of the navigation design):** the wash of the chosen ayah is a soft rounded shape inset a little from the edges of the page, with the hairline under the ayah outside it, and the bar stands on a veil (`BarVeil`): the colour of the page fades in over the text above it and is solid under it, down to the edge of the screen, because lines of text cut off at the edge and running on around the bar looked like a mistake. The sheet of a held ayah starts with a strip of four rings (`ListenStrip`: from here, this ayah, the page, the juz) and the rest follow as rows with hairlines between them, where it had been four rows that looked alike and pushed the other actions down the page. The range bar shows its actions in one line, a symbol over each word.

**Changed 2026-12-11 (owner, U1 option A):** the small bar over the bottom of the reader is gone. The same three offers (Listen from here, Save, More; or Listen from the start with its reason when the recording cannot start at an ayah) stand in the card of the tapped ayah, under its text, as plain words in the accent from the start edge, and close the ways named above plus a tap on the page outside the card and Back. Code: `feature/reader/actions/AyahActionsRow.kt` (the words), the slot and the slide in `feature/reader/ayah/AyahRow.kt`, the tap outside in `feature/reader/list/TapOutsideCard.kt`, the state in `ReaderScreen.kt`; `BarVeil.kt` stays for the range bar and `ListenStrip.kt` for the sheet of a held ayah. The paragraphs above describe the first way and say "bar" where the row is now.
