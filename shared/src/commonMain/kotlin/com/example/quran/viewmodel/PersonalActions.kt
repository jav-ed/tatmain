package com.example.quran.viewmodel

import com.example.quran.core.app.PersonalState
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SavedPassage
import com.example.quran.core.personal.HighlightColor
import com.example.quran.core.personal.PersonalData
import com.example.quran.core.personal.ReadingGoal
import com.example.quran.core.personal.RestoreResult
import com.example.quran.core.personal.restoreFrom
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What the reader owns besides the saved places: the marks, the notes, the collections, the reading goal, and the backup of all of it. It is all in the database. */
class PersonalActions(private val holder: AppStateHolder, private val personalData: PersonalData, private val scope: CoroutineScope) {
    // What the reader owns follows the database, so a mark made in one place shows in every other.
    val state: StateFlow<PersonalState> = combine(
        combine(personalData.highlights(), personalData.notes(), personalData.collections(), ::Triple),
        combine(personalData.readingGoal(), personalData.readingDays(), personalData.savedDuas(), ::Triple),
    ) { (highlights, notes, collections), (goal, days, duas) -> PersonalState(highlights, notes, collections, goal, days, duas) }
        .stateIn(scope, SharingStarted.Eagerly, PersonalState())

    /** Saves a dua, or takes it out of the reader's duas (block Z-D14 of the duas redesign). A dua is a line of our own file and not a place in the Quran, so there is nothing to check against it here. */
    fun setDuaSaved(duaId: String, saved: Boolean) {
        scope.launch { personalData.setDuaSaved(duaId, saved) }
    }

    /** Marks the ayah with the colour, or takes the mark away when the colour is null (feature P5). */
    fun setHighlight(ayah: AyahRef, color: HighlightColor?) {
        val ready = holder.ready("An ayah cannot be highlighted")
        check(ready.metadata.contains(ayah)) { "$ayah does not exist" }
        scope.launch { personalData.setHighlight(ayah, color) }
    }

    /** Writes a new note on the place, in the reader's own words exactly as typed (feature P4). */
    fun addNote(passage: SavedPassage, body: String) {
        holder.ready("A note cannot be written").requireExists(passage)
        scope.launch { personalData.addNote(passage, body) }
    }

    /** Changes the words of a note. */
    fun editNote(id: String, body: String) {
        scope.launch { personalData.editNote(id, body) }
    }

    /** Takes a note away. */
    fun deleteNote(id: String) {
        scope.launch { personalData.deleteNote(id) }
    }

    /** Makes a new collection named [name] (feature P2) and, when [first] is given, puts that place in it. */
    fun addCollection(name: String, first: SavedPassage?) {
        val ready = holder.ready("A collection cannot be made")
        first?.let(ready::requireExists)
        scope.launch {
            val made = personalData.addCollection(name)
            first?.let { personalData.addToCollection(made.id, it) }
        }
    }

    fun renameCollection(id: String, name: String) {
        scope.launch { personalData.renameCollection(id, name) }
    }

    /** Takes a collection away. The places in it stay saved where they are saved. */
    fun deleteCollection(id: String) {
        scope.launch { personalData.deleteCollection(id) }
    }

    fun addToCollection(id: String, passage: SavedPassage) {
        holder.ready("A place cannot be added").requireExists(passage)
        scope.launch { personalData.addToCollection(id, passage) }
    }

    fun removeFromCollection(id: String, passage: SavedPassage) {
        scope.launch { personalData.removeFromCollection(id, passage) }
    }

    /** Starts a reading goal in place of any there was (feature P6), from the ayah with this number (0 is 1:1). */
    fun startGoal(ayahsPerDay: Int, startIndex: Int, today: Long) {
        scope.launch { personalData.setReadingGoal(ReadingGoal(ayahsPerDay, startIndex, today)) }
    }

    fun stopGoal() {
        scope.launch { personalData.clearReadingGoal() }
    }

    /** Sets the ayat marked as read on a day of the goal; zero takes the marks of that day back. */
    fun setReadingDay(day: Long, ayahs: Int) {
        scope.launch { personalData.setReadingDay(day, ayahs) }
    }

    /** Everything the reader owns here as one text, to keep somewhere safe (feature P10). It holds places and the reader's own words, never Quran text. */
    suspend fun backupText(): String = personalData.snapshot().toText()

    /** Merges a backup text into what the phone has, or says why it was refused (feature P10). The saved places are read again afterwards, so the screens show them. */
    suspend fun restoreBackup(text: String): RestoreResult {
        val ready = holder.ready("A backup cannot be restored")
        val result = personalData.restoreFrom(text, ready.metadata)
        if (result is RestoreResult.TakenIn && result.changed > 0) {
            val favorites = personalData.savedPassages()
            holder.update { it.with(favorites = favorites) }
        }
        return result
    }
}
