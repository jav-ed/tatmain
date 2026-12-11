package com.example.quran.core.prayer.place

import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.resources.Res
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * The city list of the app: the places of the world with more than 15,000 people and every capital, inside the app as one text file (files/places/cities.tsv, made by
 * Code/Development/Places/make_cities.py from GeoNames), so a search needs no network, no key and no account, and nothing the reader types leaves the phone. A smaller place is
 * found by the device's place or typed in by its coordinates. Makkah and Madinah are put in front by hand, at the exact points below, and GeoNames' own two are left out.
 * Project_Manag/Docs/Azan/Prayer_Times/place_Sources.md has the why and the numbers.
 */
object WorldPlaces {
    // Makkah is the Kaaba, the same point the qibla is measured to (Adhan's Qibla). Madinah is Al-Masjid an-Nabawi, 24.46833 N 39.61083 E (Wikipedia, "Al-Masjid an-Nabawi", read 2026-10-11).
    private val holyCities = listOf(
        HandPlace(PrayerPlace("Makkah", "Saudi Arabia", Coordinates(21.4225, 39.8262), "Asia/Riyadh"), listOf("Mecca", "Makka")),
        HandPlace(PrayerPlace("Madinah", "Saudi Arabia", Coordinates(24.46833, 39.61083), "Asia/Riyadh"), listOf("Medina", "Madina", "Al-Madinah")),
    )

    private const val RESOURCE = "files/places/cities.tsv"

    private val lock = Mutex()
    private var loaded: PlaceIndex? = null

    /** The index of the list, read once from the file in the app and kept: the next call is free. A missing or broken file stops with the line, it is a broken build. */
    suspend fun load(): PlaceIndex = lock.withLock {
        loaded ?: withContext(Dispatchers.Default) { index(Res.readBytes(RESOURCE).decodeToString(throwOnInvalidSequence = true)) }.also { loaded = it }
    }

    /** The index of a text in the format of the list, with the holy cities in front: what [load] does with the file, for a test with a small list. */
    fun index(text: String): PlaceIndex = PlaceIndex.parse(text, holyCities)
}
