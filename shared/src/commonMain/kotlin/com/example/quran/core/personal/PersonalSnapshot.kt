package com.example.quran.core.personal

import com.example.quran.core.model.AyahRef
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * The version of the backup text. A newer version than this app knows is refused, an older one is read (a list that did not exist then is empty). 2 added the saved duas; a backup of format 1 holds none.
 */
const val SNAPSHOT_FORMAT = 2

/**
 * All of the reader's own data as it is stored, rows that were taken away included, so that two copies can be merged by the time of
 * each change (feature P10). Written as plain JSON text, which a reader can keep anywhere. It holds places and the reader's own words
 * and never the Quran text.
 */
@Serializable
data class PersonalSnapshot(
    val format: Int = SNAPSHOT_FORMAT,
    val savedPassages: List<SavedPassageRow> = emptyList(),
    val highlights: List<HighlightRow> = emptyList(),
    val notes: List<NoteRow> = emptyList(),
    val collections: List<CollectionRow> = emptyList(),
    val collectionItems: List<CollectionItemRow> = emptyList(),
    val readingGoals: List<ReadingGoalRow> = emptyList(),
    val readingDays: List<ReadingDayRow> = emptyList(),
    val savedDuas: List<SavedDuaRow> = emptyList(),
) {
    /** The first and the last ayah of every place in the snapshot, to check against the Quran before taking it in. */
    fun places(): List<AyahRef> =
        savedPassages.flatMap { listOf(AyahRef(it.surah, it.firstAyah), AyahRef(it.surah, it.lastAyah)) } +
            highlights.map { AyahRef(it.surah, it.ayah) } +
            notes.flatMap { listOf(AyahRef(it.surah, it.firstAyah), AyahRef(it.surah, it.lastAyah)) } +
            collectionItems.flatMap { listOf(AyahRef(it.surah, it.firstAyah), AyahRef(it.surah, it.lastAyah)) }

    fun toText(): String = backupJson.encodeToString(serializer(), this)

    companion object {
        /**
         * Reads the text a backup wrote. Text that is not a backup, or one made by a newer version of the app, stops here with a message
         * that says so, because the caller shows it to the reader. Nothing is half taken in.
         */
        fun fromText(text: String): PersonalSnapshot {
            val snapshot = try {
                backupJson.decodeFromString(serializer(), text)
            } catch (broken: Exception) {
                throw IllegalArgumentException("This is not a backup of this app", broken)
            }
            require(snapshot.format in 1..SNAPSHOT_FORMAT) { "This backup was made by a newer version of the app (format ${snapshot.format}), update the app to read it" }
            return snapshot
        }
    }
}

// Readable, so a reader who opens the file sees what is in it. An unknown key is a sign of a file from elsewhere and stops the read.
private val backupJson = Json { prettyPrint = true; encodeDefaults = true }

@Serializable
data class SavedPassageRow(val surah: Int, val firstAyah: Int, val lastAyah: Int, val updatedAt: Long, val deleted: Boolean)

@Serializable
data class HighlightRow(val surah: Int, val ayah: Int, val color: String, val updatedAt: Long, val deleted: Boolean)

@Serializable
data class NoteRow(val id: String, val surah: Int, val firstAyah: Int, val lastAyah: Int, val body: String, val createdAt: Long, val updatedAt: Long, val deleted: Boolean)

@Serializable
data class CollectionRow(val id: String, val name: String, val createdAt: Long, val updatedAt: Long, val deleted: Boolean)

@Serializable
data class CollectionItemRow(val collectionId: String, val surah: Int, val firstAyah: Int, val lastAyah: Int, val updatedAt: Long, val deleted: Boolean)

@Serializable
data class ReadingGoalRow(val ayahsPerDay: Int, val startIndex: Int, val startedOn: Long, val updatedAt: Long, val deleted: Boolean)

@Serializable
data class ReadingDayRow(val day: Long, val ayahs: Int, val updatedAt: Long, val deleted: Boolean)

/** A dua the reader saved, by its id in the duas file (an id never changes once a reader has saved it). */
@Serializable
data class SavedDuaRow(val id: String, val updatedAt: Long, val deleted: Boolean)
