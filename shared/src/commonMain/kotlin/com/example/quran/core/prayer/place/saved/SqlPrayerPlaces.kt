package com.example.quran.core.prayer.place.saved

import com.example.quran.core.personal.db.PersonalDatabase
import com.example.quran.core.personal.db.Prayer_place
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.model.PrayerAdjustments
import com.example.quran.core.prayer.place.PrayerPlace
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** Location fields are redacted on removal, while the ID/deletion marker follows the database's row contract. */
class SqlPrayerPlaces(
    private val database: PersonalDatabase,
    private val now: () -> Long,
    private val newId: () -> String,
    private val dispatcher: CoroutineDispatcher,
) : PrayerPlaces {
    private val queries = database.prayerPlaceQueries

    override suspend fun all(): List<SavedPrayerPlace> = withContext(dispatcher) { queries.selectLive().executeAsList().map(::decode) }

    override suspend fun find(id: String): SavedPrayerPlace? = withContext(dispatcher) {
        queries.selectOne(id).executeAsOneOrNull()?.takeIf { it.deleted == 0L }?.let(::decode)
    }

    override suspend fun create(place: PrayerPlace, adjustments: PrayerAdjustments, id: String?): SavedPrayerPlace = withContext(dispatcher) {
        val record = SavedPrayerPlace(id ?: newId(), if (place.country == null) place.name else place.title, place, adjustments)
        database.transaction {
            check(queries.selectOne(record.id).executeAsOneOrNull() == null) { "Prayer place ID already exists: ${record.id}" }
            write(record, now())
        }
        record
    }

    override suspend fun update(id: String, label: String, adjustments: PrayerAdjustments): SavedPrayerPlace = withContext(dispatcher) {
        database.transactionWithResult {
            val before = live(id)
            val record = decode(before).copy(label = label.trim(), adjustments = adjustments)
            write(record, before.created_at, maxOf(now(), before.updated_at + 1))
            record
        }
    }

    override suspend fun remove(id: String) = withContext(dispatcher) {
        database.transaction {
            val before = live(id)
            queries.redact(maxOf(now(), before.updated_at + 1), id)
        }
    }

    private fun live(id: String): Prayer_place = checkNotNull(queries.selectOne(id).executeAsOneOrNull()?.takeIf { it.deleted == 0L }) {
        "Saved prayer place is missing or removed: id=$id"
    }

    private fun decode(row: Prayer_place): SavedPrayerPlace {
        fun <T : Any> field(value: T?, name: String): T = checkNotNull(value) { "Saved prayer place has no $name: id=${row.id}" }
        val bound = PrayerSettings.MAX_ADJUSTMENT_MINUTES.toLong()
        check(listOf(row.fajr, row.sunrise, row.dhuhr, row.asr, row.maghrib, row.isha).all { it in -bound..bound }) {
            "Saved prayer place has an adjustment outside -$bound..$bound minutes: id=${row.id}"
        }
        return SavedPrayerPlace(
            row.id, field(row.label, "label"),
            PrayerPlace(field(row.name, "name"), row.country, Coordinates(field(row.latitude, "latitude"), field(row.longitude, "longitude")), field(row.zone_id, "time zone")),
            PrayerAdjustments(row.fajr.toInt(), row.sunrise.toInt(), row.dhuhr.toInt(), row.asr.toInt(), row.maghrib.toInt(), row.isha.toInt()),
        )
    }

    private fun write(record: SavedPrayerPlace, created: Long, updated: Long = created) {
        val place = record.place
        with(record.adjustments) {
            queries.write(record.id, record.label, place.name, place.country, place.coordinates.latitude, place.coordinates.longitude, place.zoneId,
                fajr.toLong(), sunrise.toLong(), dhuhr.toLong(), asr.toLong(), maghrib.toLong(), isha.toLong(), created, updated, 0L)
        }
    }
}
