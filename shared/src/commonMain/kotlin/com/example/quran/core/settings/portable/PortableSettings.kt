package com.example.quran.core.settings.portable

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import com.example.quran.core.model.AyahRef
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.model.PrayerAdjustments
import com.example.quran.core.settings.SettingsStore
import kotlinx.coroutines.flow.*
import kotlinx.serialization.Serializable

/** Only values emitted by the selected settings writers enter a file. Never copy a device's preference file. */
@Serializable
data class SettingsFields(
    val text: Map<String, String>,
    val flags: Map<String, Boolean>,
    val integers: Map<String, Int>,
    val decimals: Map<String, Float>,
    val sets: Map<String, Set<String>>,
    val longs: Map<String, Long>,
) {
    internal fun unpack(): Preferences = mutablePreferencesOf().also { p ->
        text.forEach { (k, v) -> p[stringPreferencesKey(k)] = v }
        flags.forEach { (k, v) -> p[booleanPreferencesKey(k)] = v }
        integers.forEach { (k, v) -> p[intPreferencesKey(k)] = v }
        decimals.forEach { (k, v) -> p[floatPreferencesKey(k)] = v }
        sets.forEach { (k, v) -> p[stringSetPreferencesKey(k)] = v }
        longs.forEach { (k, v) -> p[longPreferencesKey(k)] = v }
    }

    companion object {
        internal fun pack(p: Preferences): SettingsFields {
            val result = p.asMap().mapKeys { it.key.name }
            fun <T> values(block: (Any) -> T?) =
                result.mapNotNull { (k, v) -> block(v)?.let { k to it } }.toMap()
            val out = SettingsFields(
                values { it as? String }, values { it as? Boolean }, values { it as? Int },
                values { it as? Float }, values { (it as? Set<*>)?.map { s -> s as String }?.toSet() },
                values { it as? Long },
            )
            check(out.unpack().asMap() == p.asMap()) { "Unsupported value in portable settings" }
            return out
        }
    }
}

private class Staging(initial: Preferences = emptyPreferences()) : DataStore<Preferences> {
    override val data = MutableStateFlow(initial)
    override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
        val updated = transform(data.value)
        data.value = updated
        return updated
    }
}

// Using the actual readers and writers keeps validation and migrations in the feature that owns each choice.
private suspend fun SettingsStore.copyChoices(to: SettingsStore, prayerChoices: PrayerSettings) {
    to.saveSettings(load().settings)
    to.home.save(home.load())
    to.adhanLook.save(adhanLook.load())
    to.translationSizes.save(translationSizes.load())
    to.downloads.saveWifiOnly(downloads.loadWifiOnly())
    to.calendar.save(calendar.load())
    to.calendarNotices.save(calendarNotices.load())
    to.call.save(call.load())
    to.prayer.save(prayerChoices)
}

suspend fun SettingsStore.portableSettings(places: com.example.quran.core.prayer.place.saved.PrayerPlaces? = null): SettingsFields {
    val source = SettingsStore(Staging(dataStore.data.first()))
    val output = Staging()
    // Coordinates, names, time zones and the active database ID belong only to the separate places opt-in.
    val prayer = source.prayer.load(places).copy(place = null, savedPlaceId = null, adjustments = PrayerAdjustments())
    source.copyChoices(SettingsStore(output), prayer)
    return SettingsFields.pack(output.data.value)
}

suspend fun SettingsFields.validate() {
    val original = SettingsStore(Staging(unpack()))
    require(original.portableSettings() == this) { "Unexpected, missing or invalid settings in this backup" }
}

/** All profile edits become visible in one DataStore commit. Unselected groups retain their current values. */
suspend fun SettingsStore.applyPortable(
    fields: SettingsFields?, position: AyahRef?, history: History?, active: com.example.quran.core.prayer.place.saved.SavedPrayerPlace?,
    places: com.example.quran.core.prayer.place.saved.PrayerPlaces,
) {
    dataStore.updateData { before ->
        val staging = Staging(before)
        val out = SettingsStore(staging)
        if (fields != null || active != null) {
            val local = out.prayer.load(places)
            val imported = fields?.let { SettingsStore(Staging(it.unpack())) }
            val combined = (imported?.prayer?.load() ?: local).copy(
                savedPlaceId = active?.id ?: local.savedPlaceId,
                place = active?.place ?: local.place,
                adjustments = active?.adjustments ?: local.adjustments,
            )
            if (imported == null) out.prayer.save(combined) else imported.copyChoices(out, combined)
        }
        position?.let { out.savePosition(it) }
        history?.let {
            out.saveRecentPlaces(it.recent.map { ref -> com.example.quran.core.settings.parsePlace(ref) })
            out.saveRecentSearches(it.searches)
        }
        staging.data.value
    }
}
