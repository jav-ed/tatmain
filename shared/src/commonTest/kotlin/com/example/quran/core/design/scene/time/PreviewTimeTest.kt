package com.example.quran.core.design.scene.time

import com.example.quran.core.calendar.MoonShape
import com.example.quran.core.design.scene.SkyNow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame

class PreviewTimeTest {
    private val sky = SkyNow(SkyMoment.Unset, MoonShape(.34f, true), null)

    @Test
    fun sampleDayNeverCreatesPrayerTimes() {
        assertSame(sky, sky.previewAt(null))
        for (minute in 0 until MINUTES_PER_DAY) {
            val shown = sky.previewAt(minute)
            assertNull(shown.day)
            assertSame(sky.moon, shown.moon)
            assertEquals(minute.toFloat() / MINUTES_PER_DAY, shown.moment.dayShare, "the preview stands at the minute it was asked for")
        }
        assertEquals(SkyTone.Dusk.top, sky.previewAt(SAMPLE_SUNSET).moment.tone.top)
        assertFailsWith<IllegalArgumentException> { sky.previewAt(1440) }
    }

    @Test
    fun knownPlaceUsesTheActualDayAndResetReturnsToTheLiveSky() {
        val day = DayNow(SAMPLE_DAY, SAMPLE_DAY.dhuhr)
        val live = SkyNow(day.skyAt(day.nowMinute), sky.moon, day)
        val tried = live.previewAt(322)
        assertSame(day, tried.day)
        assertEquals(day.skyAt(322).tone.top, tried.moment.tone.top)
        assertSame(live, live.previewAt(null))
    }
}
