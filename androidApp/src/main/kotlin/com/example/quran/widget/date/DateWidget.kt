package com.example.quran.widget.date

import com.example.quran.widget.WidgetKind
import com.example.quran.widget.redraw.KindReceiver

/**
 * The date on the home screen: today in the calendar the reader put first with the other beside it, and on the larger faces the next day that matters
 * (Project_Manag/Docs/Widgets/date_Widget.md). Its alarm is the next midnight of the phone's zone; a change of the calendar's settings shows when the reader leaves the app.
 */
internal class DateWidget : com.example.quran.widget.design.DrawnWidget(WidgetKind.Date)

/** The date widget as the launcher knows it. */
internal class DateWidgetReceiver : KindReceiver(WidgetKind.Date)
