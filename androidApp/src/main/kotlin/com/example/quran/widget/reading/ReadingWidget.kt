package com.example.quran.widget.reading

import com.example.quran.widget.WidgetKind
import com.example.quran.widget.redraw.KindReceiver

/**
 * Continue reading on the home screen: the surah, ayah and page where the reader stopped, and a tap opens the reader there (Project_Manag/Docs/Widgets/reading_Widget.md).
 * The place changes only while the app is open, so the widget has no alarm: leaving the app draws it again (WidgetRedraw).
 */
internal class ReadingWidget : com.example.quran.widget.design.DrawnWidget(WidgetKind.Reading)

/** The Continue reading widget as the launcher knows it. */
internal class ReadingWidgetReceiver : KindReceiver(WidgetKind.Reading)
