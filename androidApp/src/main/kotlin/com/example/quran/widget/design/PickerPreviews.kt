package com.example.quran.widget.design

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.os.Build
import android.util.Log
import com.example.quran.QuranApplication
import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.calendar.MoonPhase
import com.example.quran.core.data.QuranRepository
import com.example.quran.core.design.scene.skyNowOf
import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.prayer.ClockStyle
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.place.PrayerPlace
import com.example.quran.core.prayer.schedule.prayerOutlook
import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.time.deviceZonedClock
import com.example.quran.feature.calendar.widget.dateWidgetState
import com.example.quran.feature.prayer.widget.prayerWidgetState
import com.example.quran.feature.reader.widget.readingWidgetState
import com.example.quran.widget.WidgetKind
import com.example.quran.widget.design.drawing.WidgetDrawing
import com.example.quran.widget.player.PlayerCard
import com.example.quran.widget.appearance.Appearance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Picker previews can outlive a session. Never put a personal location or reading history there.
internal val samplePlace = PrayerPlace("Dresden","Germany",Coordinates(51.05,13.74),"Europe/Berlin")

internal fun sampleData(metadata: QuranMetadata, place: PrayerPlace? = samplePlace, calendar: CalendarSettings = CalendarSettings(),
                        position: AyahRef? = null, theme: AppTheme = AppTheme.Ink,
                        clockStyle: ClockStyle = ClockStyle.Hours24, now: Long = deviceZonedClock().nowUtcSeconds()): WidgetData {
    val clock = deviceZonedClock()
    val prayer = PrayerSettings(place = place, clock = clockStyle)
    return WidgetData(prayerWidgetState(prayer, calendar, clock, now),dateWidgetState(calendar,clock,now),
        readingWidgetState(metadata,position),ScenePicture.Quiet,skyNowOf(prayerOutlook(prayer,clock,now,calendar),MoonPhase.of(now)),theme.colors,
        PlayerCard.example(metadata, position))
}

// A saved picker image cannot tick or follow a personal reading position.
internal suspend fun WidgetDrawing.pickerFace(kind: WidgetKind, sample: WidgetData) =
    kind.sizes.first().let { size ->
        render(kind, sample, Appearance.initial(kind).copy(countdown = false), size.width, size.height, false, 2f, 1f)
    }

internal suspend fun publishPickerPreviews(app: QuranApplication) {
    if (Build.VERSION.SDK_INT < 35) return
    withContext(Dispatchers.IO) {
        val manager = AppWidgetManager.getInstance(app)
        val home = AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN
        val providers = manager.getInstalledProvidersForPackage(app.packageName,android.os.Process.myUserHandle())
        val pending = WidgetKind.entries.filter { kind ->
            providers.any { it.provider == ComponentName(app,kind.receiverClass) && it.generatedPreviewCategories and home == 0 }
        }
        if (pending.isEmpty()) return@withContext
        val sample = sampleData(QuranRepository().loadMetadata())
        for(kind in pending) {
            val picture = app.widgetDrawing.pickerFace(kind, sample)
            if(!manager.setWidgetPreview(ComponentName(app,kind.receiverClass),home,picture.pickerViews(app))) {
                Log.w("WidgetPreview","Android limited picker updates for $kind. Retry the missing preview on the next launch.")
            }
        }
    }
}
