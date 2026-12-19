package com.example.quran.widget.design

import android.content.Context
import android.content.res.Configuration
import com.example.quran.QuranApplication
import com.example.quran.core.calendar.MoonPhase
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.core.design.scene.skyNowOf
import com.example.quran.core.design.theme.QuranColors
import com.example.quran.core.prayer.schedule.prayerOutlook
import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.time.deviceZonedClock
import com.example.quran.feature.calendar.widget.DateWidgetState
import com.example.quran.feature.calendar.widget.dateWidgetState
import com.example.quran.feature.prayer.widget.PrayerWidgetState
import com.example.quran.feature.prayer.widget.prayerWidgetState
import com.example.quran.feature.reader.widget.ReadingWidgetState
import com.example.quran.widget.WidgetKind
import com.example.quran.widget.player.PlayerCard
import com.example.quran.widget.reading.loadReadingLook

internal data class WidgetData(
    val prayer: PrayerWidgetState,
    val day: DateWidgetState,
    val reading: ReadingWidgetState?,
    val home: ScenePicture,
    val sky: SkyNow,
    val colors: QuranColors,
    val player: PlayerCard? = null,
    val exactRedraw: Boolean = true,
) {
    fun redraw(kind: WidgetKind) = when (kind) {
        WidgetKind.Prayer, WidgetKind.Next -> prayer.redrawAtUtcSeconds
        WidgetKind.Date -> day.redrawAtUtcSeconds
        WidgetKind.Reading, WidgetKind.Player -> null
    }
}

// One snapshot feeds the entire gallery. The launcher loads the reading index only for its reading widget.
internal suspend fun widgetData(context: Context, includeReading: Boolean): WidgetData {
    val app = context.applicationContext as QuranApplication
    val store = app.settingsStore
    val place = store.prayer.load(app.personalData.prayerPlaces)
    val calendar = store.calendar.load()
    val clock = deviceZonedClock()
    val now = clock.nowUtcSeconds()
    val dark = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    return WidgetData(
        prayerWidgetState(place, calendar, clock, now), dateWidgetState(calendar, clock, now),
        if (includeReading) loadReadingLook(context) else null, store.home.load().picture,
        skyNowOf(prayerOutlook(place,clock,now,calendar), MoonPhase.of(now)),
        store.load().settings.themeFor(systemIsDark = dark).colors,
        exactRedraw = com.example.quran.call.CallAlarms(context).canSetExact(),
    )
}
