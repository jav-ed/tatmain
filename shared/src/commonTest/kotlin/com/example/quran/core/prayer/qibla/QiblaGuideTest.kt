package com.example.quran.core.prayer.qibla

import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.qibla.CompassReading.Issue
import com.example.quran.core.prayer.solar.QiblaUtil
import kotlin.test.*

class QiblaGuideTest {
    @Test fun aMissingOrZeroEstimateCannotConfirmAlignment() {
        for (error in listOf(null, -1f, 0f, Float.NaN, Float.POSITIVE_INFINITY)) {
            assertNull(headingErrorDegrees(error))
        }
        assertEquals(5.0, assertNotNull(headingErrorDegrees((kotlin.math.PI / 36).toFloat())), 0.00001)
    }

    @Test fun crossNorthByTheShortArc() {
        assertEquals(2.0, turnTo(359.0, 1.0))
        assertEquals(-2.0, turnTo(1.0, 359.0))
        assertEquals(0.0, turnTo(-10.0, 350.0))
        assertEquals("0°", QiblaBearing(359.8, 320.0).label)
        val berlin = assertNotNull(bearingFrom(Coordinates(52.52, 13.405), 3000.0))
        assertEquals("137°", berlin.label)
        assertTrue(berlin.kilometres in 4120.0..4140.0)
    }

    @Test fun doNotOfferAFalseDirectionAtTheDestinationOrItsAntipode() {
        val target = QiblaUtil.MAKKAH
        assertNull(bearingFrom(target))
        assertNull(bearingFrom(Coordinates(21.4225, 39.8262)))
        assertNull(bearingFrom(Coordinates(-target.latitude, target.longitude - 180)))
        assertNull(bearingFrom(Coordinates(21.45,39.83), 1500.0))
        assertNotNull(bearingFrom(Coordinates(21.45,39.83), 15.0))
    }

    @Test fun suspectHeadingCannotGiveTurnInstructions() {
        assertEquals(Issue.Tilted, CompassGuard().check(0, .4, 1.0, true, 2.0))
        assertEquals(Issue.Interference, CompassGuard().check(0, .99, 1.3, true, 1.0))
        assertEquals(Issue.Uncertain, CompassGuard().check(0, .99, 1.0, false, null))
        assertEquals(Issue.Uncertain, CompassGuard().check(0, .99, 1.0, true, 20.0))
        assertNull(CompassGuard().check(0, .99, 1.0, true, 5.0))
    }

    @Test fun interferenceDoesNotFlashTheNeedleOnAndOff() {
        val guard = CompassGuard()
        fun sample(ms: Long, microtesla: Double) = guard.check(ms * 1_000_000L, .99, microtesla / 49.8, true, null)
        assertNull(sample(0, 49.8))
        // Reproduces the Samsung samples around the original 15 µT threshold.
        repeat(30) { i ->
            assertEquals(Issue.Interference, sample(60L * (i + 1), if (i % 2 == 0) 34.1 else 36.4))
        }
        assertEquals(Issue.Interference, sample(1900, 41.0))
        assertEquals(Issue.Interference, sample(2000, 49.0))
        assertEquals(Issue.Interference, sample(2100, 34.0))
        repeat(12) { assertEquals(Issue.Interference, sample(2200L + 100L * it, 49.0)) }
        assertNull(sample(3400, 49.0))
        assertNull(sample(3500, 41.0))
        assertEquals(Issue.Stale, guard.stale())
        assertEquals(Issue.Stale, sample(3600, 49.0))
        assertEquals(Issue.Stale, sample(5000, 49.0))
    }
}
