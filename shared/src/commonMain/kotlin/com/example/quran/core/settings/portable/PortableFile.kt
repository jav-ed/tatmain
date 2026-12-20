package com.example.quran.core.settings.portable

import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.personal.PersonalSnapshot
import com.example.quran.core.personal.validateRows
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.model.PrayerAdjustments
import com.example.quran.core.prayer.place.PrayerPlace
import com.example.quran.core.prayer.place.saved.PrayerPlaces
import com.example.quran.core.prayer.place.saved.SavedPrayerPlace
import com.example.quran.core.settings.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class History(val searches: List<String>, val recent: List<String>)

@Serializable
data class PlaceCopy(
    val label: String, val name: String, val country: String?, val latitude: Double, val longitude: Double,
    val zone: String, val offsets: List<Int>,
) {
    fun unpack(): SavedPrayerPlace {
        require(offsets.size == 6) { "A prayer place needs six time adjustments" }
        val point = PrayerPlace(name, country, Coordinates(latitude, longitude), zone)
        val adjustment = PrayerAdjustments(offsets[0], offsets[1], offsets[2], offsets[3], offsets[4], offsets[5])
        return SavedPrayerPlace("preview", label, point, adjustment)
    }

    companion object {
        fun from(p: SavedPrayerPlace) = with(p.place) {
            PlaceCopy(p.label, name, country, coordinates.latitude, coordinates.longitude, zoneId,
                with(p.adjustments) { listOf(fajr, sunrise, dhuhr, asr, maghrib, isha) })
        }
    }
}

@Serializable
data class PlacesCopy(val saved: List<PlaceCopy>, val active: Int?) {
    /** IDs belong to one installation. Match by content so importing twice cannot create duplicate places. */
    suspend fun includeIn(store: PrayerPlaces): SavedPrayerPlace? {
        val known = store.all().associateBy(PlaceCopy::from).toMutableMap()
        val imported = saved.map { copy ->
            known.getOrPut(copy) {
                val record = copy.unpack()
                val created = store.create(record.place, record.adjustments)
                if (created.label == record.label) created else store.update(created.id, record.label, record.adjustments)
            }
        }
        return active?.let(imported::get)
    }
}

suspend fun SettingsStore.portablePlaces(places: PrayerPlaces): PlacesCopy {
    val selected = prayer.load(places)
    val rows = places.all().map(PlaceCopy::from).toMutableList()
    val active = selected.place?.let { place ->
        val point = selected.savedPlaceId?.let { checkNotNull(places.find(it)) }
            ?: SavedPrayerPlace("local", place.title, place, selected.adjustments)
        val copy = PlaceCopy.from(point)
        if (copy !in rows) rows.add(copy)
        rows.indexOf(copy)
    }
    return PlacesCopy(rows, active)
}

@Serializable
data class WidgetCopy(val kind: String, val look: String, val size: String)

@Serializable
data class DeviceChoices(val countdown: String, val timetable: String)

/** New envelope, independent of the existing v1/v2 personal data format. No media bytes or remote paths. */
@Serializable
data class PortableFile(
    val version: Int,
    val created: Long,
    val items: PersonalSnapshot? = null,
    val position: String? = null,
    val settings: SettingsFields? = null,
    val notifications: DeviceChoices? = null,
    val places: PlacesCopy? = null,
    val history: History? = null,
    val widgets: List<WidgetCopy>? = null,
    val library: List<String>? = null,
) {
    fun encode(): String = Json.encodeToString(serializer(), this)

    suspend fun validate(metadata: QuranMetadata) {
        require(version == 1 && created > 0) { "Unsupported backup version or date" }
        require((notifications == null) == (settings == null)) { "Incomplete notification preferences" }
        items?.let { snapshot ->
            snapshot.validateRows()
            require(snapshot.format in 1..com.example.quran.core.personal.SNAPSHOT_FORMAT)
            require(snapshot.places().all(metadata::contains)) { "Invalid saved reference" }
            require(snapshot.readingGoals.all { it.startIndex in 0 until metadata.surahs.sumOf { s -> s.ayahCount } })
        }
        settings?.validate()
        position?.let { require(metadata.contains(parsePlace(it))) { "Invalid reading position" } }
        history?.let { h ->
            require(h.searches.size <= MAX_RECENT_SEARCHES && h.searches.all { it.isNotBlank() && '\n' !in it })
            require(h.recent.size <= RECENT_PLACES_LIMIT && h.recent.all { metadata.contains(parsePlace(it)) })
        }
        places?.let { p ->
            require(p.active == null || p.active in p.saved.indices) { "Missing active prayer place" }
            p.saved.forEach { it.unpack() }
        }
        library?.let { ids -> require(ids.all { it.isNotBlank() } && ids.distinct().size == ids.size) }
    }

    companion object {
        fun decode(text: String): PortableFile = Json.decodeFromString(serializer(), text)
    }
}
