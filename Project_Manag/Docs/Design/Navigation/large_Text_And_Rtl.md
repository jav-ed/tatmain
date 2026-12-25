# Large text and right to left (N11, 2026-10-22)

*DESIGN.md asks that every visual change is looked at in "light and dark themes, a narrow phone, a wide window, large text and right-to-left". The driver has the lines `fontScale: 2.0` and `direction: rtl` (see [desktop setup](../../Setup/desktop_Setup.md)), so the daily screens were taken at twice the text size and mirrored, and what broke was mended. This page holds the rules that came out of it and what to know when building. What each picture showed is in [the study](../../Investigation/Readability/large_Text_And_Rtl.md).*

## What broke, in short

At twice the text size: names broken letter by letter in the rows of the lists, a time wrapped between its digits, the names of the days in the calendar grid, titles that took half the screen, words broken inside their own glue, a deep card that cut its text, the reader's bar with a column of 60 dp for the name, the facts of a surah in two columns, and quiet lines cut to one. Mirrored: the arrows did not turn round, and the final period of an English sentence stood at the left end of the line.

## Rules that came out of it

**Text from 24 sp grows at most 1.3 times; the text that is read grows in full.** **A row that has a second way of saying the same moves it under the name, or gives it up, at large text before a name breaks; the Arabic name of a surah always moves and is never given up (2026-12-11).** **A glue that keeps a word whole is let go when the piece is wider than the line.** **A drawing with text in it does not grow with the text.** **A name that must stand on one line steps down in size, with its smallest size in dp, and is never cut.** **A grid of pictures with names has one column fewer from large text.** **A card with a portrait beside a name stacks them from large text.** **A figure in a button of fixed size keeps at most 1.15 times, and a fixed height that holds text is a least height.** **A line of time runs from the end side in a mirrored layout.** **The layout of the interface runs the way of the language the app speaks, never the way the phone is set** (`interfaceDirection()`; the Arabic of the reader is right to left on its own). **An icon that points the way of reading turns round in a right-to-left layout; an arrow that is a place on the glass does not.** The helpers are `isLargeText`, `FitText` and the cap in `TextScale.kt` ([design system](../../Architecture/design_System.md)).

## Reading direction

Tatmain currently keeps its English interface left to right. A mirrored preview exercises the other layout direction. Keep the two decisions separate. The UI text styles use the first strong character to place punctuation. The layout determines the alignment of the label and the position of its controls. An explicit alignment takes precedence. Keep the reading styles and all imported wording intact.

In search, the hint and editor share a text column. Check the empty field, text in both scripts and the caret after clearing. In the [short tab groups](choice_Controls.md#choosing-the-interaction), check the first and last options and movement between rows at double text size.

## Learned

- **Duration sliders (2026-12-14).** When a preview forces a mirrored layout, `SeekBar` offsets the thumb from the logical start but paints the filled track and reads taps from the physical left. The two can disagree. The [control comparison](../../Setup/desktop_Setup.md#compare-controls) keeps both duration scales and their English labels in [the app's current direction](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/layout/InterfaceDirection.kt). Before enabling mirrored seeking, check the thumb, fill, taps and dragging together at both ends and off centre.

- **The real worst case is milder than the picture.** The driver scales every size by exactly 2.0, while Android 14 and later scale large sizes less than small ones (its non-linear font scaling: Gap, the table of its curve was not looked up here). The cap of 1.3 is a plain rule of ours in the same spirit: a title that was 56 dp in the first picture is 36 dp.
- **A single line of text can be cut by its own break.** `BasicText` with `maxLines = 1` breaks at a hyphen when the whole word does not fit and shows only the first piece ("63. Al-"): a line that cannot fit even at its smallest size has to be allowed to wrap.
- **The glue was the cause of most of the broken words** (every "Internationa" over "l"): at large text a break after the hyphen is the better break.
- **Right to left is a layout and a language.** The mirrored pictures show the layout right and English text in it wrong at its punctuation. An Android phone set to Arabic or Urdu mirrors an app that declares `supportsRtl` (ours does) even when the app has no Arabic interface, so the layout of the interface is held left to right.

## Still open

The pages not yet taken at twice the text size are listed under [Navigation](linker_Navigation.md), next to the design pass.
