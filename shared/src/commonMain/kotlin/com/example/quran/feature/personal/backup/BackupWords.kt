package com.example.quran.feature.personal.backup

import com.example.quran.core.download.model.joinedWithAnd
import com.example.quran.core.language.words.PersonalBackupText
import com.example.quran.core.model.EpochDay
import com.example.quran.core.personal.RestoreResult

/**
 * What a backup would hold right now, in words (feature P10): "3 saved places, 2 notes and 1 collection". Only what exists is named, and nothing at
 * all gives a sentence of its own.
 */
fun backupSummary(saved: Int, highlights: Int, notes: Int, collections: Int, hasGoal: Boolean = false, duas: Int = 0): String {
    val parts = listOf(
        saved.takeIf { it > 0 }?.let(PersonalBackupText::savedPlaces),
        highlights.takeIf { it > 0 }?.let(PersonalBackupText::highlights),
        notes.takeIf { it > 0 }?.let(PersonalBackupText::notes),
        collections.takeIf { it > 0 }?.let(PersonalBackupText::collections),
        if (hasGoal) PersonalBackupText.aGoal else null,
        duas.takeIf { it > 0 }?.let(PersonalBackupText::savedDuas),
    ).filterNotNull()
    return when (parts.size) {
        0 -> PersonalBackupText.nothingYet
        1 -> PersonalBackupText.youHave(parts[0])
        else -> PersonalBackupText.youHave(parts.joinedWithAnd())
    }
}

/** What the restore page says after it was asked to restore. */
fun restoreMessage(result: RestoreResult): String = when (result) {
    is RestoreResult.Refused -> result.reason
    is RestoreResult.TakenIn -> when (result.changed) {
        0 -> PersonalBackupText.hereAlready
        else -> PersonalBackupText.takenIn(result.changed)
    }
}

/** The name suggested for the backup file of [day]: "quran-app-backup-2026-10-10.json". */
fun backupFileName(day: Long): String = "quran-app-backup-${EpochDay.iso(day)}.json"

/** What the page says after the reader asked to save a file, or null when they cancelled and nothing needs saying. */
fun saveMessage(result: SaveResult): String? = when (result) {
    SaveResult.Saved -> PersonalBackupText.saved
    SaveResult.Cancelled -> null
    is SaveResult.Failed -> PersonalBackupText.notSaved(result.reason)
}
