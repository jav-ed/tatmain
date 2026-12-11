package com.example.quran.core.prayer.place

import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.time.FakeZonedClock
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The place made of one reading of the phone, and the words of a reading that failed. */
class DevicePlaceTest {
    private val clock = FakeZonedClock(now = 0, deviceZoneId = "Asia/Riyadh")

    @Test
    fun theReadingIsKeptToTwoDecimalsAndGetsTheZoneOfThePhone() {
        val place = DevicePlace.placeOf(Coordinates(21.42251, 39.82619), clock)
        assertEquals(Coordinates(21.42, 39.83), place.coordinates)
        assertEquals("Asia/Riyadh", place.zoneId)
        assertEquals("My place", place.name)
        assertNull(place.country)
        assertEquals(Coordinates(-33.87, 151.21), DevicePlace.placeOf(Coordinates(-33.8688, 151.2093), clock).coordinates)
        assertEquals(Coordinates(0.0, 0.0), DevicePlace.placeOf(Coordinates(0.001, -0.001), clock).coordinates, "a point next to the meridian is a plain zero, not -0.0")
    }

    @Test
    fun aPhoneWithoutANamedZoneCannotBeUsedAndSaysSo() {
        val unnamed = FakeZonedClock(now = 0, deviceZoneId = "GMT+03:00")
        assertTrue(DevicePlace.zoneProblem(unnamed)!!.contains("GMT+03:00"), "the message names the zone the phone has")
        assertNull(DevicePlace.zoneProblem(clock))
        assertFailsWith<IllegalStateException> { DevicePlace.placeOf(Coordinates(1.0, 1.0), unnamed) }
    }

    @Test
    fun aFixedLocatorGivesItsAnswerEveryTime() = runTest {
        val locator = FixedPlaceLocator(LocateResult.Failed(LocateProblem.LocationOff))
        assertEquals(LocateProblem.LocationOff, (locator.locate() as LocateResult.Failed).problem)
        assertEquals(LocateProblem.LocationOff, (locator.locate() as LocateResult.Failed).problem)
    }
}
