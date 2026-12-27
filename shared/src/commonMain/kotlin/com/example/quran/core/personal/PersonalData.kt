package com.example.quran.core.personal

import com.example.quran.core.language.words.SettingsChoicesText
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SavedPassage
import com.example.quran.core.prayer.place.saved.PrayerPlaces
import kotlinx.coroutines.flow.Flow

/**
 * The soft colours an ayah can be marked with (feature P5). They are saved by name, so a constant that is renamed or removed needs a
 * migration of the highlight table. The screens decide what each one looks like in each theme.
 */
enum class HighlightColor(private val labelWords: () -> String) {
    Gold({ SettingsChoicesText.gold }),
    Green({ SettingsChoicesText.green }),
    Blue({ SettingsChoicesText.blue }),
    Rose({ SettingsChoicesText.rose }),
    Violet({ SettingsChoicesText.violet });

    val label: String get() = labelWords()
}

/** A private note on an ayah or a run of ayat (feature P4). [body] is the reader's own words, kept exactly as typed. Times are milliseconds since 1970. */
data class Note(val id: String, val passage: SavedPassage, val body: String, val createdAt: Long, val updatedAt: Long)

/** A named collection of places (feature P2), with the places it holds in reading order. */
data class AyahCollection(val id: String, val name: String, val passages: List<SavedPassage>, val createdAt: Long)

/**
 * A reading goal (feature P6): a portion of [ayahsPerDay] ayat a day, walked in the order of the Quran from the ayah at [startIndex] (0 is 1:1, and
 * the numbering runs through all 6,236 ayat), beginning on the day [startedOn] (days since 1970 in the reader's own time zone). It has no end date and
 * no penalty: how far the reader is comes from the days they marked, see [PersonalData.readingDays].
 */
data class ReadingGoal(val ayahsPerDay: Int, val startIndex: Int, val startedOn: Long) {
    init {
        require(ayahsPerDay >= 1) { "A goal needs at least one ayah a day" }
        require(startIndex >= 0) { "A goal cannot start before the first ayah" }
    }
}

/**
 * The reader's own data: what the reader saves, marks, writes and gathers (features P1, P2, P4, P5, P6 and P10). It lives on the device in
 * a SQLite database (see Project_Manag/Docs/Decisions/local_Database.md) and nothing in it is ever the Quran text, only references to
 * places in it and the reader's own words.
 *
 * What the reader takes away is not deleted but marked, with the time of the change, so [merge] can combine two copies without losing
 * the newer side. The lists that come back never hold what was taken away. The flows report again after every write.
 * Writes are suspending because they run off the main thread.
 */
interface PersonalData {
    /** Saved prayer locations stay on this device and are excluded from [snapshot] and [merge]. */
    val prayerPlaces: PrayerPlaces

    /** The saved places (feature P1). */
    suspend fun savedPassages(): Set<SavedPassage>

    /** Makes the saved places exactly [passages]: new ones are added, the ones that are missing are taken away. Places that stay are not touched. */
    suspend fun replaceSavedPassages(passages: Set<SavedPassage>)

    /** The highlighted ayat and their colours (feature P5). */
    fun highlights(): Flow<Map<AyahRef, HighlightColor>>

    /** Marks [ayah] with [color], or takes the mark away when [color] is null. */
    suspend fun setHighlight(ayah: AyahRef, color: HighlightColor?)

    /** All notes in reading order, those on the same place by the time they were made (feature P4). */
    fun notes(): Flow<List<Note>>

    /** Writes a new note on [passage] and returns it. [body] must not be blank: taking a note away is [deleteNote]. */
    suspend fun addNote(passage: SavedPassage, body: String): Note

    /** Changes the words of the note [id]. [body] must not be blank. */
    suspend fun editNote(id: String, body: String)

    suspend fun deleteNote(id: String)

    /** All collections, the oldest first (feature P2). */
    fun collections(): Flow<List<AyahCollection>>

    /** Makes a new empty collection named [name] (not blank) and returns it. */
    suspend fun addCollection(name: String): AyahCollection

    suspend fun renameCollection(id: String, name: String)

    /** Takes the collection away, with what it holds. The places themselves stay where they are saved. */
    suspend fun deleteCollection(id: String)

    /** Puts [passage] in the collection. A place that is in it already stays one place. */
    suspend fun addToCollection(id: String, passage: SavedPassage)

    suspend fun removeFromCollection(id: String, passage: SavedPassage)

    /** The reading goal, or null when the reader has none (feature P6). */
    fun readingGoal(): Flow<ReadingGoal?>

    /** Starts [goal] in place of any goal there was. The days marked for the old goal are taken away with it. */
    suspend fun setReadingGoal(goal: ReadingGoal)

    /** Takes the goal and the days marked for it away. */
    suspend fun clearReadingGoal()

    /** How many ayat the reader marked as read on each day of the goal (day: days since 1970), only the days that have some. */
    fun readingDays(): Flow<Map<Long, Int>>

    /** Sets the ayat marked as read on [day] to [ayahs]; zero takes the day away. Needs a goal. */
    suspend fun setReadingDay(day: Long, ayahs: Int)

    /**
     * The ids of the duas the reader saved (block Z-D14 of the duas redesign), the newest first. An id that this build's list of duas does not hold is in it too: it came in a backup made with another
     * list, and it is the reader's own, so it stays; the pages show only the duas they know.
     */
    fun savedDuas(): Flow<List<String>>

    /** Saves the dua [id], or takes it out of the saved ones. Doing what is done already changes nothing, so the order of the saved duas does not move. [id] must not be blank. */
    suspend fun setDuaSaved(id: String, saved: Boolean)

    /** Everything the reader owns here, with the marks of what was taken away, for a backup (feature P10). */
    suspend fun snapshot(): PersonalSnapshot

    /** Takes in what [snapshot] holds. For each row the newer change wins, a row the phone does not have is added. Returns how many rows changed here. */
    suspend fun merge(snapshot: PersonalSnapshot): Int
}
