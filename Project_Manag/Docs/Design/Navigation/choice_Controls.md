# The choice controls: the control that fits the choice (N11, 2026-10-22)

*The pages where the reader chooses: the calendar settings, the converter, the call page, the prayer settings, the method and the downloads of one kind. The versions drawn, the direction and what to know when building ([Navigation N11](linker_Navigation.md)).*

## Versions drawn

The calendar settings page in three versions, light and Night, with the real palettes (the words are ours).

| Version | What it is | Verdict |
| --- | --- | --- |
| A. Before | Chips, the chosen one filled with the accent | Sound and plain, the heaviest fill on the page, a chip for everything: names wrapped and left one alone ("30 min", "Tabular, astronomical"), long names told nothing, five chips stood for a step along a line (the adjustment of the Hijri date), and a screen reader did not hear which chip was chosen (they were `clickable`, not `selectable`). |
| B. Calmer chips | The same chips with a ring and a coloured name for the chosen one, the surface for both | Quiet, one rule for the whole app. Still a wrapping row of boxes, and a name with a text under it stays a name alone. |
| C. The control that fits | Underline tabs for two to five short names, rows with a ring (and the text under the name) for long names, a stepper for the step along a line | Each choice shows itself: the five minutes are one line, the three ways of counting each say what they are, the adjustment is "‹ 1 day later ›". More to build. |

**Direction C, with B for chips.** Show selection with a ring, a tick or an underline. The chosen name stays readable on the surface.

## Choosing the interaction

- Use [NavigationTabs](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/components/controls/selection/AdaptiveTabs.kt) for short sets of pages such as How you read and All surahs. Keyboard focus can open a page immediately. In a grid, Left and Right follow reading order and Up and Down move within a column. Tab leaves the group.
- Use `ChoiceStrip` for a short set that needs explicit activation. Both kinds measure each label in the current face and text scale. They keep one underline row while the labels fit and use balanced rows when space is tight. This keeps the last option discoverable and the selected name clear at large text sizes.
- Use `UnderlineTabs` for scrolling choices, optional selections and commands. Moving focus alone must never start a timer. `TabsSection` chooses segments for two or three fixed options, a `ChoiceStrip` for four to six and a scrollable strip for longer or optional lists. Illustrated choices such as line spacing use `ChoiceTabs`.
- Use `ChoiceRows` with `ChoiceRow` for a single answer with a longer name, explanation or font specimen. A separate action inside the row keeps its own focus. Use a stepper to move through a range.
- A `ChoiceChip` represents one radio choice. An `ActionChip` reopens a search, goes to a recent place or applies a suggestion. Give it a button role without a selected state. Use the corresponding group for wrapping and spacing.

The [component index](../../Architecture/design_System.md#choosing-a-component) points to the shared implementations and [control libraries](../../Investigation/Ui_Assets/control_Libraries.md) explains the behavior behind them.

## Gotchas

- **A tab row must not say "scrollable" while it fits.** `performScrollTo` of the Compose test library scrolls the closest parent that has a scroll action (`Actions.kt`: `findClosestParentNode { hasScrollAction() }`), and a tab row that always scrolls sideways is that parent: a test could not bring a tab below the fold into view by scrolling the page, and a screen reader was told that the row scrolls. `UnderlineTabs` scrolls only where the names do not fit (`horizontalScroll(state, enabled = state.maxValue > 0)`; the foundation sets its scroll action only when `enabled`, `AbstractScrollableNode.kt`).
- **Keep the chosen name clear of the fade.** The scrolling strip uses the same edge width as the fade so the label, underline and focus ring stay visible together when space permits. With reduced motion the scroll is immediate.
- **The places of the names are counted from the edge where the row begins** (the left, and the right when the layout is mirrored). The gold line is placed with an offset that turns round in a mirrored layout, and the scroll of the row is counted from its beginning too, so a place counted from the left stood the line under another name when mirrored (seen in the player sheet); each tab writes its place from the beginning of the row (`UnderlineTabs`, `starts`).
- **A control inside a selectable row stays a target of its own** (a nested node that merges its own children is not merged into the row), so "Read more" in the chosen row opens its text and does not choose the row again.
- **A note under a list of rows reads as the words of the last row.** The years a count can state stand in the chosen row, under its name. Where a note does belong to the whole choice, a hairline that closes the list (as the line under tabs does) separates them.
- **The desktop renderer does not balance lines** whatever `LineBreak.Paragraph` says, and iOS shares the desktop's renderer, so a last line such as "count." can stand alone. The sentence is a contract of the tests, so a non-breaking space is no option. The date is the answer, so it is the one thing at body size and in the ink, and the words round it are caption-sized and quiet (`CalendarView.todayDate`; a screen reader and a test still read the one sentence): the line fits on one line at 360 dp.
