package com.example.quran.core.design.scene.time

import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Three days as minutes after midnight: an ordinary one, a summer day far north with a short night, and one whose Isha falls after midnight. */
internal val SAMPLE_DAY = day(298, 374, 728, 930, 1081, 1171)
internal val NORTHERN_DAY = day(120, 230, 795, 1060, 1365, 1435)
internal val DAY_PAST_MIDNIGHT = day(150, 250, 800, 1070, 1390, 1505)

private fun day(fajr: Int, sunrise: Int, dhuhr: Int, asr: Int, maghrib: Int, isha: Int) =
    DayTimes(0, fajr * 60L, sunrise * 60L, dhuhr * 60L, asr * 60L, maghrib * 60L, isha * 60L)

internal fun momentAt(day: DayTimes, minute: Int): SkyMoment = SkyMoment.of(day, minute * 60L)

class SkyMomentTest {
    private fun assertSameColor(expected: Color, actual: Color, message: String) = assertEquals(expected, actual, message)

    @Test
    fun theSkyIsTheSkyOfEachPrayerAtItsMoment() {
        assertSameColor(SkyTone.Night.top, momentAt(SAMPLE_DAY, 298).tone.top, "at Fajr the night still holds")
        assertSameColor(SkyTone.Dawn.top, momentAt(SAMPLE_DAY, 336).tone.top, "halfway from Fajr to the sunrise it is dawn")
        assertSameColor(SkyTone.Day.top, momentAt(SAMPLE_DAY, 728).tone.top, "at Dhuhr it is day")
        assertSameColor(SkyTone.Afternoon.top, momentAt(SAMPLE_DAY, 1005).tone.top, "halfway from Asr to Maghrib it is afternoon")
        assertSameColor(SkyTone.Dusk.top, momentAt(SAMPLE_DAY, 1126).tone.top, "halfway from Maghrib to Isha it is dusk")
        assertSameColor(SkyTone.Night.top, momentAt(SAMPLE_DAY, 1300).tone.top, "long after Isha it is night")
        assertSameColor(SkyTone.Night.top, momentAt(SAMPLE_DAY, 100).tone.top, "before Fajr it is night")
    }

    @Test
    fun theSunClimbsToTheTopAtNoonAndTheMoonHoldsTheNight() {
        val noon = assertNotNull(momentAt(SAMPLE_DAY, 728).lead(inFront = false))
        assertTrue(noon.isSun, "at noon the sun leads")
        assertTrue(noon.arc.height > 0.99f && noon.opacity == 1f, "at noon the sun stands at the top of its path, whole")

        val midnight = assertNotNull(momentAt(SAMPLE_DAY, 0).lead(inFront = false))
        assertTrue(!midnight.isSun && midnight.arc.height > 0.9f && midnight.opacity == 1f, "at midnight the moon stands high")
    }

    @Test
    fun theMoonLingersBehindTheLandAfterFajrAndLeavesTheFrontAtOnce() {
        val moment = momentAt(SAMPLE_DAY, 308)
        val behind = assertNotNull(moment.lead(inFront = false))
        assertTrue(!behind.isSun && behind.opacity in 0.01f..0.99f, "ten minutes after Fajr the moon is fading under the land, but it is still there")
        assertNull(moment.lead(inFront = true), "in front the moon has faded out on its path by Fajr")
        assertNull(momentAt(SAMPLE_DAY, 340).lead(inFront = true), "between Fajr and the sunrise no body shows in front")
    }

    @Test
    fun aBodyInFrontFadesAlongItsPathSoItNeverJumpsFromOneSideToTheOther() {
        for ((name, day) in listOf("sample" to SAMPLE_DAY, "north" to NORTHERN_DAY, "past midnight" to DAY_PAST_MIDNIGHT)) {
            var before = momentAt(day, 0).lead(inFront = true)?.opacity ?: 0f
            for (minute in 1..1439) {
                val now = momentAt(day, minute).lead(inFront = true)?.opacity ?: 0f
                assertTrue(abs(now - before) <= 0.1f, "$name: the body in front changes from $before to $now between minute ${minute - 1} and $minute")
                before = now
            }
        }
    }

    @Test
    fun theLightNeverJumpsOverADay() {
        for ((name, day) in listOf("sample" to SAMPLE_DAY, "north" to NORTHERN_DAY, "past midnight" to DAY_PAST_MIDNIGHT)) {
            var before = momentAt(day, 0).tone
            for (minute in 1..1439) {
                val now = momentAt(day, minute).tone
                val steps = listOf(
                    before.top to now.top, before.horizon to now.horizon, before.farLand to now.farLand, before.nearLand to now.nearLand, before.body to now.body,
                ).flatMap { (a, b) -> listOf(abs(a.red - b.red), abs(a.green - b.green), abs(a.blue - b.blue)) }
                assertTrue(steps.max() <= 0.035f, "$name: a color of the sky changes by ${steps.max()} between minute ${minute - 1} and $minute")
                assertTrue(abs(now.night - before.night) <= 0.05f && abs(now.lit - before.lit) <= 0.05f, "$name: the night or the lit value jumps at minute $minute")
                before = now
            }
        }
    }

    @Test
    fun theStarsTurnWithTheWallClockOfThePlace() {
        assertEquals(0f, momentAt(SAMPLE_DAY, 0).dayShare)
        assertEquals(0.5f, momentAt(SAMPLE_DAY, 720).dayShare)
        assertEquals(0.25f, momentAt(SAMPLE_DAY, 1440 + 360).dayShare, "a moment on the next day counts from its own midnight")
    }

    @Test
    fun theSixTimesMustFollowEachOther() {
        assertFailsWith<IllegalArgumentException> { DayTimes(0, 100, 90, 300, 400, 500, 600) }
        assertFailsWith<IllegalArgumentException> { DayTimes(0, 100, 200, 300, 400, 500, 100 + SECONDS_PER_DAY) }
    }
}
