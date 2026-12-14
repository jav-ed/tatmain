package com.example.quran.core.prayer

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.quran.core.prayer.model.CalculationMethod
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.model.HighLatitudeRule
import com.example.quran.core.prayer.model.Madhab
import com.example.quran.core.prayer.model.PrayerAdjustments
import com.example.quran.core.prayer.model.Shafaq
import com.example.quran.core.prayer.place.PrayerPlace
import com.example.quran.core.prayer.place.saved.PrayerPlaces
import kotlinx.coroutines.flow.first

/**
 * The prayer times choices (place, method, Asr, the rule for far north places, the minutes added, the clock) in the same small file as the reading choices, under keys of their
 * own. Nothing saved is the first launch and gives [PrayerSettings] with the default method and no place. Once anything is saved the whole block is there: a part of it, a name that no longer
 * exists or a place outside the globe is broken data and stops the load, like the reading settings. A migrated place is resolved from SQLite by ID; its location and adjustments
 * are no longer duplicated here. The legacy form is read for the one-time migration and for tools that seed a first launch.
 */
class PrayerSettingsStore(private val dataStore: DataStore<Preferences>) {

    suspend fun load(places: PrayerPlaces? = null): PrayerSettings {
        val saved = dataStore.data.first()
        val present = ALWAYS_WRITTEN.count { it in saved }
        if (present == 0) {
            check(PLACE_KEYS.none { it in saved } && PLACE_COUNTRY !in saved && METHOD !in saved && ADJUSTMENTS !in saved && ACTIVE_PLACE !in saved) { "Prayer times choices are saved without their settings: the file is broken" }
            return PrayerSettings()
        }
        check(present == ALWAYS_WRITTEN.size) { "The saved prayer times choices are incomplete ($present of ${ALWAYS_WRITTEN.size} values)" }
        val activeId = saved[ACTIVE_PLACE]
        val active = if (activeId == null) null else {
            check(activeId.isNotBlank()) { "The active saved prayer place ID is blank" }
            check(PLACE_KEYS.none { it in saved } && PLACE_COUNTRY !in saved && ADJUSTMENTS !in saved) { "Saved prayer choices mix a place ID with legacy location/adjustment keys" }
            val source = checkNotNull(places) { "Loading active prayer place $activeId requires the saved-place database" }
            checkNotNull(source.find(activeId)) { "Active saved prayer place is missing or removed: id=$activeId" }
        }
        return PrayerSettings(
            place = if (active == null) readPlace(saved) else active.place,
            // Older versions allowed saving a place before choosing a method. Unknown names still fail in valueOf.
            method = saved[METHOD]?.let(CalculationMethod::valueOf) ?: PrayerSettings.DEFAULT_METHOD,
            madhab = Madhab.valueOf(saved[MADHAB]!!),
            highLatitudeRule = HighLatitudeRule.valueOf(saved[HIGH_LATITUDE]!!),
            adjustments = if (active == null) readAdjustments(checkNotNull(saved[ADJUSTMENTS]) { "Legacy prayer choices have no adjustments" }) else active.adjustments,
            shafaq = Shafaq.valueOf(saved[SHAFAQ]!!),
            clock = ClockStyle.valueOf(saved[CLOCK]!!),
            polar = PolarChoice.valueOf(saved[POLAR]!!),
            // The migration for files saved before the Ramadan helper had an Imsak: none, as it always was.
            imsakMinutes = saved[IMSAK]?.toInt() ?: 0,
            savedPlaceId = activeId,
        )
    }

    suspend fun save(settings: PrayerSettings) {
        dataStore.edit { saved ->
            val place = settings.place
            if (place == null || settings.savedPlaceId != null) {
                PLACE_KEYS.forEach { saved.remove(it) }
                saved.remove(PLACE_COUNTRY)
            } else {
                saved[PLACE_NAME] = place.name
                saved[PLACE_LATITUDE] = place.coordinates.latitude
                saved[PLACE_LONGITUDE] = place.coordinates.longitude
                saved[PLACE_ZONE] = place.zoneId
                if (place.country == null) saved.remove(PLACE_COUNTRY) else saved[PLACE_COUNTRY] = place.country
            }
            saved[METHOD] = settings.method.name
            saved[MADHAB] = settings.madhab.name
            saved[HIGH_LATITUDE] = settings.highLatitudeRule.name
            val activeId = settings.savedPlaceId
            if (activeId == null) {
                saved.remove(ACTIVE_PLACE)
                saved[ADJUSTMENTS] = with(settings.adjustments) { listOf(fajr, sunrise, dhuhr, asr, maghrib, isha).joinToString(",") }
            } else {
                saved[ACTIVE_PLACE] = activeId
                saved.remove(ADJUSTMENTS)
            }
            saved[SHAFAQ] = settings.shafaq.name
            saved[CLOCK] = settings.clock.name
            saved[POLAR] = settings.polar.name
            saved[IMSAK] = settings.imsakMinutes.toString()
        }
    }

    // The four keys of a place are all there or all gone, the country is the only one that may be missing (a place typed in by its coordinates has none).
    private fun readPlace(saved: Preferences): PrayerPlace? {
        val present = PLACE_KEYS.count { it in saved }
        if (present == 0) return null
        check(present == PLACE_KEYS.size) { "The saved place of the prayer times is incomplete ($present of ${PLACE_KEYS.size} values)" }
        return PrayerPlace(saved[PLACE_NAME]!!, saved[PLACE_COUNTRY], Coordinates(saved[PLACE_LATITUDE]!!, saved[PLACE_LONGITUDE]!!), saved[PLACE_ZONE]!!)
    }

    private fun readAdjustments(text: String): PrayerAdjustments {
        val minutes = text.split(',').map { requireNotNull(it.toIntOrNull()) { "The saved prayer adjustments '$text' are six whole numbers of minutes separated by commas" } }
        check(minutes.size == ADJUSTMENT_COUNT) { "The saved prayer adjustments '$text' are ${minutes.size} numbers, there are six (Fajr, sunrise, Dhuhr, Asr, Maghrib, Isha)" }
        return PrayerAdjustments(minutes[0], minutes[1], minutes[2], minutes[3], minutes[4], minutes[5])
    }

    private companion object {
        val PLACE_NAME = stringPreferencesKey("prayer_place_name")
        val PLACE_COUNTRY = stringPreferencesKey("prayer_place_country")
        val PLACE_LATITUDE = doublePreferencesKey("prayer_place_latitude")
        val PLACE_LONGITUDE = doublePreferencesKey("prayer_place_longitude")
        val PLACE_ZONE = stringPreferencesKey("prayer_place_zone")
        val METHOD = stringPreferencesKey("prayer_method")
        val MADHAB = stringPreferencesKey("prayer_madhab")
        val HIGH_LATITUDE = stringPreferencesKey("prayer_high_latitude")
        val ADJUSTMENTS = stringPreferencesKey("prayer_adjustments")
        val ACTIVE_PLACE = stringPreferencesKey("prayer_active_place")
        val SHAFAQ = stringPreferencesKey("prayer_shafaq")
        val CLOCK = stringPreferencesKey("prayer_clock")
        val POLAR = stringPreferencesKey("prayer_polar")
        val IMSAK = stringPreferencesKey("prayer_imsak")

        val PLACE_KEYS = listOf(PLACE_NAME, PLACE_LATITUDE, PLACE_LONGITUDE, PLACE_ZONE)

        // Written at every save, so a file that has any of them has all of them.
        val ALWAYS_WRITTEN = listOf(MADHAB, HIGH_LATITUDE, SHAFAQ, CLOCK, POLAR)

        const val ADJUSTMENT_COUNT = 6
    }
}
