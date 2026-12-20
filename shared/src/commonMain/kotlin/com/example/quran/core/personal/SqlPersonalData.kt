package com.example.quran.core.personal

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SavedPassage
import com.example.quran.core.personal.db.PersonalDatabase
import com.example.quran.core.prayer.place.saved.SqlPrayerPlaces
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.uuid.Uuid

/**
 * [PersonalData] on the SQLite database of the platform (a [PersonalDatabase] over the driver that the platform app made). The queries
 * are blocking, so each one runs on [dispatcher] and not on the main thread. [now] and [newId] are parameters so a test can fix them.
 *
 * Every write sets the time of the change, and a place or a row that is taken away stays as a row marked deleted (see the .sq files).
 * A row is never written with a time older than the one it replaces, because [merge] keeps the newer side.
 */
class SqlPersonalData(
    private val database: PersonalDatabase,
    private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    private val newId: () -> String = { Uuid.random().toString() },
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : PersonalData {
    override val prayerPlaces = SqlPrayerPlaces(database, now, newId, dispatcher)

    private val saved = database.savedPassageQueries
    private val highlight = database.highlightQueries
    private val note = database.noteQueries
    private val collection = database.collectionQueries
    private val reading = database.readingGoalQueries
    private val duas = database.savedDuaQueries

    override suspend fun savedPassages(): Set<SavedPassage> = withContext(dispatcher) {
        saved.selectLive { surah, first, last -> passage(surah, first, last) }.executeAsList().toSet()
    }

    override suspend fun replaceSavedPassages(passages: Set<SavedPassage>) = withContext(dispatcher) {
        database.transaction {
            val existing = saved.selectAll().executeAsList().associateBy { Triple(it.surah, it.first_ayah, it.last_ayah) }
            val wanted = passages.map { Triple(it.surah.toLong(), it.first.ayah.toLong(), it.last.ayah.toLong()) }.toSet()
            val time = now()
            for (key in wanted) {
                // A place that is saved already is left alone, a place that is new or was taken away is written as saved.
                if (existing[key]?.deleted == LIVE) continue
                saved.write(key.first, key.second, key.third, time, LIVE)
            }
            for ((key, row) in existing) {
                if (row.deleted == LIVE && key !in wanted) saved.write(key.first, key.second, key.third, time, TAKEN_AWAY)
            }
        }
    }

    override fun highlights(): Flow<Map<AyahRef, HighlightColor>> =
        highlight.selectLive { surah, ayah, color -> AyahRef(surah.toInt(), ayah.toInt()) to HighlightColor.valueOf(color) }
            .asFlow().mapToList(dispatcher).map { it.toMap() }

    override suspend fun setHighlight(ayah: AyahRef, color: HighlightColor?) = withContext(dispatcher) {
        database.transaction {
            val row = highlight.selectOne(ayah.surah.toLong(), ayah.ayah.toLong()).executeAsOneOrNull()
            if (color == null) {
                if (row != null && row.deleted == LIVE) highlight.write(row.surah, row.ayah, row.color, now(), TAKEN_AWAY)
            } else {
                highlight.write(ayah.surah.toLong(), ayah.ayah.toLong(), color.name, now(), LIVE)
            }
        }
    }

    override fun notes(): Flow<List<Note>> =
        note.selectLive().asFlow().mapToList(dispatcher).map { rows ->
            rows.map { Note(it.id, passage(it.surah, it.first_ayah, it.last_ayah), it.body, it.created_at, it.updated_at) }
        }

    override suspend fun addNote(passage: SavedPassage, body: String): Note {
        require(body.isNotBlank()) { "A note needs words" }
        val id = newId()
        val time = now()
        withContext(dispatcher) {
            note.write(id, passage.surah.toLong(), passage.first.ayah.toLong(), passage.last.ayah.toLong(), body, time, time, LIVE)
        }
        return Note(id, passage, body, time, time)
    }

    override suspend fun editNote(id: String, body: String) {
        require(body.isNotBlank()) { "A note needs words" }
        withContext(dispatcher) {
            database.transaction {
                val row = liveNote(id)
                note.write(row.id, row.surah, row.first_ayah, row.last_ayah, body, row.created_at, now(), LIVE)
            }
        }
    }

    override suspend fun deleteNote(id: String) = withContext(dispatcher) {
        database.transaction {
            val row = liveNote(id)
            note.write(row.id, row.surah, row.first_ayah, row.last_ayah, row.body, row.created_at, now(), TAKEN_AWAY)
        }
    }

    private fun liveNote(id: String) = checkNotNull(note.selectOne(id).executeAsOneOrNull()?.takeIf { it.deleted == LIVE }) { "There is no note $id" }

    override fun collections(): Flow<List<AyahCollection>> = combine(
        collection.selectLiveCollections().asFlow().mapToList(dispatcher),
        collection.selectLiveItems().asFlow().mapToList(dispatcher),
    ) { collections, items ->
        val byCollection = items.groupBy { it.collection_id }
        collections.map { row -> AyahCollection(row.id, row.name, byCollection[row.id].orEmpty().map { passage(it.surah, it.first_ayah, it.last_ayah) }, row.created_at) }
    }

    override suspend fun addCollection(name: String): AyahCollection {
        val clean = name.trim()
        require(clean.isNotEmpty()) { "A collection needs a name" }
        val id = newId()
        val time = now()
        withContext(dispatcher) { collection.writeCollection(id, clean, time, time, LIVE) }
        return AyahCollection(id, clean, emptyList(), time)
    }

    override suspend fun renameCollection(id: String, name: String) {
        val clean = name.trim()
        require(clean.isNotEmpty()) { "A collection needs a name" }
        withContext(dispatcher) {
            database.transaction {
                val row = liveCollection(id)
                collection.writeCollection(row.id, clean, row.created_at, now(), LIVE)
            }
        }
    }

    override suspend fun deleteCollection(id: String) = withContext(dispatcher) {
        database.transaction {
            val row = liveCollection(id)
            collection.writeCollection(row.id, row.name, row.created_at, now(), TAKEN_AWAY)
        }
    }

    private fun liveCollection(id: String) = checkNotNull(collection.selectOneCollection(id).executeAsOneOrNull()?.takeIf { it.deleted == LIVE }) { "There is no collection $id" }

    override suspend fun addToCollection(id: String, passage: SavedPassage) = withContext(dispatcher) {
        database.transaction {
            liveCollection(id)
            val row = collection.selectOneItem(id, passage.surah.toLong(), passage.first.ayah.toLong(), passage.last.ayah.toLong()).executeAsOneOrNull()
            if (row?.deleted != LIVE) collection.writeItem(id, passage.surah.toLong(), passage.first.ayah.toLong(), passage.last.ayah.toLong(), now(), LIVE)
        }
    }

    override suspend fun removeFromCollection(id: String, passage: SavedPassage) = withContext(dispatcher) {
        database.transaction {
            liveCollection(id)
            val row = collection.selectOneItem(id, passage.surah.toLong(), passage.first.ayah.toLong(), passage.last.ayah.toLong()).executeAsOneOrNull()
            if (row != null && row.deleted == LIVE) collection.writeItem(id, row.surah, row.first_ayah, row.last_ayah, now(), TAKEN_AWAY)
        }
    }

    override fun readingGoal(): Flow<ReadingGoal?> =
        reading.selectLiveGoal { perDay, start, started -> ReadingGoal(perDay.toInt(), start.toInt(), started) }.asFlow().mapToOneOrNull(dispatcher)

    override suspend fun setReadingGoal(goal: ReadingGoal) = withContext(dispatcher) {
        database.transaction {
            val time = now()
            reading.writeGoal(goal.ayahsPerDay.toLong(), goal.startIndex.toLong(), goal.startedOn, time, LIVE)
            takeDaysAway(time)
        }
    }

    override suspend fun clearReadingGoal() = withContext(dispatcher) {
        database.transaction {
            val row = reading.selectGoal().executeAsOneOrNull()
            val time = now()
            if (row != null && row.deleted == LIVE) reading.writeGoal(row.ayahs_per_day, row.start_index, row.started_on, time, TAKEN_AWAY)
            takeDaysAway(time)
        }
    }

    // Every day that is marked is written again as taken away, with the time of the change, so a backup carries the removal.
    private fun takeDaysAway(time: Long) {
        for (day in reading.selectAllDays().executeAsList()) {
            if (day.deleted == LIVE) reading.writeDay(day.day, day.ayahs, time, TAKEN_AWAY)
        }
    }

    override fun readingDays(): Flow<Map<Long, Int>> =
        reading.selectLiveDays { day, ayahs -> day to ayahs.toInt() }.asFlow().mapToList(dispatcher).map { it.toMap() }

    override suspend fun setReadingDay(day: Long, ayahs: Int) = withContext(dispatcher) {
        require(ayahs >= 0) { "A day cannot have fewer than no ayat" }
        database.transaction {
            checkNotNull(reading.selectLiveGoal().executeAsOneOrNull()) { "Days can only be marked while there is a goal" }
            val row = reading.selectDay(day).executeAsOneOrNull()
            when {
                ayahs > 0 -> reading.writeDay(day, ayahs.toLong(), now(), LIVE)
                row != null && row.deleted == LIVE -> reading.writeDay(day, row.ayahs, now(), TAKEN_AWAY)
            }
        }
    }

    override fun savedDuas(): Flow<List<String>> = duas.selectLive().asFlow().mapToList(dispatcher)

    override suspend fun setDuaSaved(id: String, saved: Boolean) = withContext(dispatcher) {
        require(id.isNotBlank()) { "A dua needs its id to be saved or taken out" }
        database.transaction {
            val row = duas.selectOne(id).executeAsOneOrNull()
            // A dua that is as the reader wants it already is left alone, so its time and the order of the saved duas stay.
            if ((row != null && row.deleted == LIVE) != saved) duas.write(id, now(), if (saved) LIVE else TAKEN_AWAY)
        }
    }

    override suspend fun snapshot(): PersonalSnapshot = withContext(dispatcher) {
        database.transactionWithResult {
            PersonalSnapshot(
                savedPassages = saved.selectAll().executeAsList().map { SavedPassageRow(it.surah.toInt(), it.first_ayah.toInt(), it.last_ayah.toInt(), it.updated_at, it.deleted == TAKEN_AWAY) },
                highlights = highlight.selectAll().executeAsList().map { HighlightRow(it.surah.toInt(), it.ayah.toInt(), it.color, it.updated_at, it.deleted == TAKEN_AWAY) },
                notes = note.selectAll().executeAsList().map { NoteRow(it.id, it.surah.toInt(), it.first_ayah.toInt(), it.last_ayah.toInt(), it.body, it.created_at, it.updated_at, it.deleted == TAKEN_AWAY) },
                collections = collection.selectAllCollections().executeAsList().map { CollectionRow(it.id, it.name, it.created_at, it.updated_at, it.deleted == TAKEN_AWAY) },
                collectionItems = collection.selectAllItems().executeAsList().map { CollectionItemRow(it.collection_id, it.surah.toInt(), it.first_ayah.toInt(), it.last_ayah.toInt(), it.updated_at, it.deleted == TAKEN_AWAY) },
                readingGoals = listOfNotNull(reading.selectGoal().executeAsOneOrNull()).map { ReadingGoalRow(it.ayahs_per_day.toInt(), it.start_index.toInt(), it.started_on, it.updated_at, it.deleted == TAKEN_AWAY) },
                readingDays = reading.selectAllDays().executeAsList().map { ReadingDayRow(it.day, it.ayahs.toInt(), it.updated_at, it.deleted == TAKEN_AWAY) },
                savedDuas = duas.selectAll().executeAsList().map { SavedDuaRow(it.id, it.updated_at, it.deleted == TAKEN_AWAY) },
            )
        }
    }

    override suspend fun merge(snapshot: PersonalSnapshot): Int {
        snapshot.validateRows()
        return withContext(dispatcher) {
            database.transactionWithResult {
                var changed = 0
                for (row in snapshot.savedPassages) {
                    val local = saved.selectOne(row.surah.toLong(), row.firstAyah.toLong(), row.lastAyah.toLong()).executeAsOneOrNull()
                    if (local != null && row.updatedAt <= local.updated_at) continue
                    saved.write(row.surah.toLong(), row.firstAyah.toLong(), row.lastAyah.toLong(), row.updatedAt, flag(row.deleted))
                    changed++
                }
                for (row in snapshot.highlights) {
                    val local = highlight.selectOne(row.surah.toLong(), row.ayah.toLong()).executeAsOneOrNull()
                    if (local != null && row.updatedAt <= local.updated_at) continue
                    highlight.write(row.surah.toLong(), row.ayah.toLong(), row.color, row.updatedAt, flag(row.deleted))
                    changed++
                }
                for (row in snapshot.notes) {
                    val local = note.selectOne(row.id).executeAsOneOrNull()
                    if (local != null && row.updatedAt <= local.updated_at) continue
                    note.write(row.id, row.surah.toLong(), row.firstAyah.toLong(), row.lastAyah.toLong(), row.body, row.createdAt, row.updatedAt, flag(row.deleted))
                    changed++
                }
                for (row in snapshot.collections) {
                    val local = collection.selectOneCollection(row.id).executeAsOneOrNull()
                    if (local != null && row.updatedAt <= local.updated_at) continue
                    collection.writeCollection(row.id, row.name, row.createdAt, row.updatedAt, flag(row.deleted))
                    changed++
                }
                for (row in snapshot.collectionItems) {
                    val local = collection.selectOneItem(row.collectionId, row.surah.toLong(), row.firstAyah.toLong(), row.lastAyah.toLong()).executeAsOneOrNull()
                    if (local != null && row.updatedAt <= local.updated_at) continue
                    collection.writeItem(row.collectionId, row.surah.toLong(), row.firstAyah.toLong(), row.lastAyah.toLong(), row.updatedAt, flag(row.deleted))
                    changed++
                }
                for (row in snapshot.readingGoals) {
                    val local = reading.selectGoal().executeAsOneOrNull()
                    if (local != null && row.updatedAt <= local.updated_at) continue
                    reading.writeGoal(row.ayahsPerDay.toLong(), row.startIndex.toLong(), row.startedOn, row.updatedAt, flag(row.deleted))
                    changed++
                }
                for (row in snapshot.readingDays) {
                    val local = reading.selectDay(row.day).executeAsOneOrNull()
                    if (local != null && row.updatedAt <= local.updated_at) continue
                    reading.writeDay(row.day, row.ayahs.toLong(), row.updatedAt, flag(row.deleted))
                    changed++
                }
                for (row in snapshot.savedDuas) {
                    val local = duas.selectOne(row.id).executeAsOneOrNull()
                    if (local != null && row.updatedAt <= local.updated_at) continue
                    duas.write(row.id, row.updatedAt, flag(row.deleted))
                    changed++
                }
                changed
            }
        }
    }

    private fun flag(deleted: Boolean) = if (deleted) TAKEN_AWAY else LIVE

    private companion object {
        // The values of the deleted column.
        const val LIVE = 0L
        const val TAKEN_AWAY = 1L
    }
}

private fun passage(surah: Long, first: Long, last: Long) =
    SavedPassage(AyahRef(surah.toInt(), first.toInt()), AyahRef(surah.toInt(), last.toInt()))

/** The restore preview and the final transaction enforce the same checks. */
fun PersonalSnapshot.validateRows() {
    // Everything is checked before the first write, so a snapshot with one broken row changes nothing.
    savedPassages.forEach { passage(it.surah.toLong(), it.firstAyah.toLong(), it.lastAyah.toLong()) }
    highlights.forEach { AyahRef(it.surah, it.ayah); HighlightColor.valueOf(it.color) }
    notes.forEach { passage(it.surah.toLong(), it.firstAyah.toLong(), it.lastAyah.toLong()); require(it.body.isNotBlank()) { "A note needs words" } }
    collectionItems.forEach { passage(it.surah.toLong(), it.firstAyah.toLong(), it.lastAyah.toLong()) }
    collections.forEach { require(it.name.isNotBlank()) { "A collection needs a name" } }
    readingGoals.forEach { ReadingGoal(it.ayahsPerDay, it.startIndex, it.startedOn) }
    readingDays.forEach { require(it.ayahs >= 1) { "A day of reading needs ayat" } }
    savedDuas.forEach { require(it.id.isNotBlank()) { "A saved dua needs its id" } }
}
