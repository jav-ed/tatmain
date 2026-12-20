package com.example.quran.core.prayer.qibla

import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.qibla.CompassReading.Issue
import com.example.quran.core.prayer.solar.QiblaUtil
import kotlin.test.*

class QiblaGuideTest {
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
        assertEquals(Issue.Tilted, compassIssue(.4, 0.0, true, 2.0))
        assertEquals(Issue.Interference, compassIssue(.99, -25.0, true, 1.0))
        assertEquals(Issue.Uncertain, compassIssue(.99, 1.0, false, null))
        assertEquals(Issue.Uncertain, compassIssue(.99, 1.0, true, 20.0))
        assertNull(compassIssue(.99, 1.0, true, 5.0))
    }
}
