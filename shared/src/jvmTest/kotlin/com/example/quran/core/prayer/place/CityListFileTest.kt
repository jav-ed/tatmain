package com.example.quran.core.prayer.place

import com.example.quran.core.time.JavaZonedClock
import kotlinx.coroutines.runBlocking
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.Deflater
import java.util.zip.DeflaterOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The city list file that goes into the app, made by Code/Development/Places/make_cities.py: it reads, it is not big, every time zone in it is known to this Java, its
 * head says where it comes from, and the owner's naming holds (no Israel, Jerusalem is Al-Quds). The tests run from the shared module folder.
 */
class CityListFileTest {
    private val file = File("src/commonMain/composeResources/files/places/cities.tsv")
    private val text = file.readText()
    private val index = WorldPlaces.index(text)
    private val dataLines = text.lines().filter { it.isNotBlank() && !it.startsWith("#") && !it.startsWith("[") }

    @Test
    fun theFileReadsAndHoldsTheCitiesOfTheWorldWithTheHolyCitiesInFront() {
        assertTrue(index.places.size > 30_000, "only ${index.places.size} places")
        assertEquals(listOf("Makkah", "Madinah"), index.places.take(2).map { it.name })
        assertEquals(1, index.places.count { it.name == "Makkah" }, "GeoNames' own Makkah is left out, ours is at the Kaaba")
        assertEquals(1, index.places.count { it.name == "Madinah" })
    }

    @Test
    fun theFileIsSmallBecauseItKeepsOnlyWhatTheTimesNeed() {
        val deflated = ByteArrayOutputStream().also { out -> DeflaterOutputStream(out, Deflater(Deflater.BEST_COMPRESSION)).use { it.write(text.toByteArray()) } }.size()
        // What the APK stores is about the deflated size: a list that grows past these numbers is a decision to make again (Project_Manag/Docs/Azan/Prayer_Times/place_Sources.md), not a number to raise.
        assertTrue(file.length() < 2_000_000, "the city list is ${file.length()} bytes as text")
        assertTrue(deflated < 800_000, "the city list is $deflated bytes deflated")
    }

    @Test
    fun everyTimeZoneOfTheListIsKnownToThisJava() {
        val clock = JavaZonedClock()
        val unknown = index.zoneIds.filterNot(clock::isKnown)
        // The list is made against the zone database of the build machine, so a JDK with older data (the Android Studio one) can miss a newer zone: run the tests with the default java.
        assertEquals(emptyList(), unknown, "the city list names time zones this Java does not know, run the tests with a JDK whose zone data is as new as the build machine's")
    }

    @Test
    fun theHeadSaysWhereTheListComesFromAndThatItWasChanged() {
        val head = text.lines().takeWhile { it.startsWith("#") }.joinToString("\n")
        assertTrue("GeoNames" in head && "Creative Commons Attribution 4.0" in head, "the credit and the licence are in the head")
        assertTrue(Regex("sha256 of the zip [0-9a-f]{64}").containsMatchIn(head), "the head names the exact file it was made from")
        assertTrue("Changed by us" in head, "CC BY asks that a change is said")
    }

    @Test
    fun noPlaceAndNoCountryIsCalledIsraelAndJerusalemIsAlQuds() {
        // The data lines only: the head says what the script changed and so names the words.
        val shown = dataLines.flatMap { line -> line.split('\t').take(2) }
        assertTrue(shown.none { "israel" in it.lowercase() || "jerusalem" in it.lowercase() }, "a name or a country of the list says Israel or Jerusalem")
        assertEquals("Palestine", index.search("al-quds").first().country)
        assertEquals("Al-Quds", index.search("jerusalem").first().name, "a reader who types the English name finds the place under the owner's name")
        assertEquals(emptyList(), index.search("israel"), "nothing is listed under that name")
        assertEquals("Palestine", index.search("haifa").first().country, "what GeoNames codes Israel is listed as Palestine")
    }

    @Test
    fun theFileOfTheAppIsTheOneTheLoaderReadsFromTheResources() {
        // The same file reached the way the app reaches it, so a wrong path or a file that is not packed fails here and not on the phone.
        val loaded = runBlocking { WorldPlaces.load() }
        assertEquals(index.places.size, loaded.places.size)
    }
}
