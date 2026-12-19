package com.example.quran.widget.prayer

import com.example.quran.widget.WidgetKind

/**
 * The prayer times on the home screen: the prayer that comes next with the time left, and in the larger sizes the date and the six times of the day
 * (Project_Manag/Docs/Widgets/prayer_Widget.md). It only draws: what it says comes from the shared PrayerWidgetState, and when it is drawn again is [WidgetRedraw]'s.
 */
internal class PrayerWidget : com.example.quran.widget.design.DrawnWidget(WidgetKind.Prayer)
