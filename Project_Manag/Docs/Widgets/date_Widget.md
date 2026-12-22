# The date

Today in the calendar the reader put first, the other calendar beside it, as the home shows the day; the card adds the next day that matters. A tap opens the calendar. Built 2026-12-19; how every widget is drawn and seen is in [Building a widget](building_Widgets.md).

## Where the code lives

- `shared/.../feature/calendar/widget/DateWidgetState.kt`: what it says. The date comes from `dateLines` (the reader's count, adjustment and order), the next day that matters from the calendar page's own list (`CalendarView.comingFrom`) and its "in 16 days" from `CalendarWords.timing`. Today is the day on the wall of the phone's own zone, the calendar page's today, not the day at the place of the prayer times.
- `shared/.../core/time/ZonedClock.kt`: `midnightAfter`, the moment the next day begins, shared with the prayer widget.
- `androidApp/.../widget/date/` owns the provider and receiver. `design/drawing/personal/` draws the date and the reading position.

## The faces

The strip leads with the day beside the month and year. A wide one has the next event at its other end, without the part of its name in brackets, which the spoken text keeps. Taller faces centre the weekday, day, month and year, followed by the other date when available. On a wide card the reader can include the next event. Its name and timing have separate lines to keep longer names legible.

## When it is drawn again

At the next midnight of the phone's zone (its alarm), when the reader leaves the app (a new count, adjustment or order) and after a restart, an update, a clock change or a time zone change.
