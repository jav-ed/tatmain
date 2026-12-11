package com.example.quran.core.prayer.adhan

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** Benefit 7/10: the length shown in the list is the one number the reader compares voices by, and a reading that truncates would show 2:33 for a recording of 2:33.9. */
class AdhanClockTest {
    @Test
    fun aTimeIsRoundedToTheNearestSecondAndCrossesTheMinuteWhenItRoundsUp() {
        assertEquals("2:34", adhanClock(154_018))
        assertEquals("1:27", adhanClock(86_544))
        assertEquals("1:00", adhanClock(59_500))
        assertEquals("0:59", adhanClock(59_499))
        assertEquals("0:00", adhanClock(0))
        assertEquals("0:09", adhanClock(9_000))
        assertFailsWith<IllegalArgumentException> { adhanClock(-1) }
    }
}
