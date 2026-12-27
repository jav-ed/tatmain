package com.example.quran.widget

import androidx.glance.appwidget.GlanceAppWidget
import com.example.quran.core.language.words.DownloadsKindsText
import com.example.quran.core.language.words.PrayerCallTimetableText
import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.language.words.WidgetsLooksText
import com.example.quran.widget.player.PlayerWidget
import com.example.quran.widget.player.PlayerWidgetReceiver
import com.example.quran.widget.date.DateWidget
import com.example.quran.widget.date.DateWidgetReceiver
import com.example.quran.widget.prayer.PrayerWidget
import com.example.quran.widget.prayer.PrayerWidgetReceiver
import com.example.quran.widget.prayer.NextPrayerWidget
import com.example.quran.widget.prayer.NextPrayerReceiver
import com.example.quran.widget.reading.ReadingWidget
import com.example.quran.widget.reading.ReadingWidgetReceiver

/**
 * Every home screen widget of the app (Project_Manag/Docs/Widgets/linker_Widgets.md). The redraw goes through this list, so a new widget is drawn again on the same
 * occasions as the others by adding it here, with its receiver in the manifest.
 */
internal enum class WidgetKind(val widgetClass: Class<out GlanceAppWidget>, val receiverClass: Class<*>, val make: () -> GlanceAppWidget) {
    Prayer(PrayerWidget::class.java, PrayerWidgetReceiver::class.java, ::PrayerWidget),
    Next(NextPrayerWidget::class.java, NextPrayerReceiver::class.java, ::NextPrayerWidget),
    Reading(ReadingWidget::class.java, ReadingWidgetReceiver::class.java, ::ReadingWidget),
    Date(DateWidget::class.java, DateWidgetReceiver::class.java, ::DateWidget),
    Player(PlayerWidget::class.java, PlayerWidgetReceiver::class.java, ::PlayerWidget),
}

internal val WidgetKind.title get() = when (this) {
    WidgetKind.Prayer -> SharedPagesText.prayerTimes
    WidgetKind.Next -> PrayerCallTimetableText.nextPrayer
    WidgetKind.Date -> WidgetsLooksText.hijriDate
    WidgetKind.Player -> DownloadsKindsText.recitation
    WidgetKind.Reading -> SharedPagesText.continueReading
}
