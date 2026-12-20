package com.example.quran.core.prayer.place

import com.example.quran.core.prayer.model.Coordinates
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** The reading of the city list and the search in it, on a small list written here (the file of the app is checked in `CityListFileTest`). */
class WorldPlacesTest {
    private fun list(vararg lines: String) = lines.joinToString("\n")

    private val fixture = list(
        "# comment lines and empty lines are skipped",
        "",
        "[countries]",
        "SA\tSaudi Arabia",
        "TR\tTurkey",
        "CI\tCôte d'Ivoire",
        "PS\tPalestine",
        "US\tUnited States",
        "[places]",
        "Istanbul\tTR\t41.01\t28.95\tEurope/Istanbul",
        "Riyadh\tSA\t24.69\t46.72\tAsia/Riyadh",
        "Abidjan\tCI\t5.35\t-4.03\tAfrica/Abidjan",
        "Al-Quds\tPS\t31.769\t35.216\tAsia/Jerusalem\tJerusalem,Quds",
        "Springfield\tUS\t39.8\t-89.64\tAmerica/Chicago",
        "Springfield\tUS\t37.21\t-93.29\tAmerica/Chicago",
        "New Riyadh Town\tUS\t30.0\t-90.0\tAmerica/Chicago",
    )
    private val index = WorldPlaces.index(fixture)

    private fun names(query: String, limit: Int = PlaceIndex.DEFAULT_LIMIT) = index.search(query, limit).map { it.name }

    @Test
    fun aReferenceCityMustBeNearby() {
        assertEquals("Istanbul", index.nearbyCity(Coordinates(41.0, 29.0))?.name)
        assertEquals(null, index.nearbyCity(Coordinates(41.5, 29.0)))
    }

    @Test
    fun theHolyCitiesComeFirstAtTheirOwnPointsAndAreFoundByTheirOtherSpellings() {
        assertEquals(listOf("Makkah", "Madinah"), index.places.take(2).map { it.name })
        val makkah = index.search("mecca").single()
        assertEquals(Coordinates(21.4225, 39.8262), makkah.coordinates)
        assertEquals("Asia/Riyadh", makkah.zoneId)
        assertEquals("Madinah", index.search("medina").single().name)
        assertEquals("Madinah", index.search("MADINAH").single().name)
    }

    @Test
    fun aSearchWordFindsAPlaceAndNeverChangesWhatIsShown() {
        // Al-Quds is the name of the app, the words are only to be found by: nothing in the list is shown as Jerusalem.
        assertEquals("Al-Quds", index.search("jerusalem").single().name)
        assertEquals("Palestine", index.search("quds").single().country)
        assertTrue(index.places.none { "jerusalem" in it.name.lowercase() })
    }

    @Test
    fun namesComeBeforeWordsOfNamesAndThoseBeforeCountries() {
        // "ri": Riyadh begins with it, New Riyadh Town has a word that does, nothing else (no country begins with it).
        assertEquals(listOf("Riyadh", "New Riyadh Town"), names("ri"))
        // "saudi" is a country: Riyadh is found by it, and Makkah and Madinah (of the same country) come first of the group.
        assertEquals(listOf("Makkah", "Madinah", "Riyadh"), names("saudi"))
    }

    @Test
    fun lettersAreComparedWithoutCapitalsAndWithoutAccents() {
        assertEquals(listOf("Istanbul"), names("ISTAN"))
        assertEquals(listOf("Abidjan"), names("côte"))
        assertEquals(listOf("Abidjan"), names("cote d"))
    }

    @Test
    fun theOrderOfTheListIsKeptInsideAGroupAndTheLimitCutsTheEnd() {
        val springfields = index.search("springfield")
        assertEquals(listOf(39.8, 37.21), springfields.map { it.coordinates.latitude }, "the file puts the bigger city first and the search keeps it so")
        assertEquals(1, names("a", limit = 1).size)
        assertEquals(emptyList(), index.search("   "))
        assertEquals(emptyList(), index.search("nowhere at all"))
    }

    @Test
    fun aPlaceTitleSaysTheCountryAfterTheName() {
        assertEquals("Riyadh, Saudi Arabia", index.search("riyadh").first().title)
    }

    @Test
    fun aListThatDoesNotFitStopsWithTheLineAndWhatIsWrong() {
        fun problem(text: String) = assertFailsWith<IllegalArgumentException> { WorldPlaces.index(text) }.message!!
        assertTrue("country XX" in problem(list("[countries]", "SA\tSaudi Arabia", "[places]", "Riyadh\tXX\t24.6\t46.7\tAsia/Riyadh")), "a place of a country the list does not have")
        assertTrue("Line 4" in problem(list("[countries]", "SA\tSaudi Arabia", "[places]", "Riyadh\tSA\t24.6\tAsia/Riyadh")), "a place with a column missing")
        assertTrue("latitude 'north'" in problem(list("[countries]", "SA\tSaudi Arabia", "[places]", "Riyadh\tSA\tnorth\t46.7\tAsia/Riyadh")))
        assertTrue("before the" in problem(list("Riyadh\tSA\t24.6\t46.7\tAsia/Riyadh")), "a line outside any section")
        assertTrue("[other]" in problem(list("[other]")), "a section the list does not have")
        assertTrue("repeats the country SA" in problem(list("[countries]", "SA\tSaudi Arabia", "SA\tArabia")))
        assertTrue("no place" in problem(list("[countries]", "SA\tSaudi Arabia", "[places]")), "a list with nothing in it")
    }

    @Test
    fun aPlaceKeepsItsOwnRules() {
        assertFailsWith<IllegalArgumentException> { PrayerPlace("Home", null, Coordinates(1.0, 1.0), " ") }
        assertFailsWith<IllegalArgumentException> { PrayerPlace("Ho|me", null, Coordinates(1.0, 1.0), "UTC") }
        assertFailsWith<IllegalArgumentException> { PrayerPlace(" ", null, Coordinates(1.0, 1.0), "UTC") }
    }

    @Test
    fun theZonesOfTheListAreDistinctAndSorted() {
        assertEquals(listOf("America/Chicago", "Asia/Jerusalem", "Asia/Riyadh", "Europe/Istanbul", "Africa/Abidjan").sorted(), index.zoneIds)
    }
}
