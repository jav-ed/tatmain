package com.example.quran.feature.personal.backup

import com.example.quran.core.model.EpochDay
import com.example.quran.core.personal.RestoreResult

/**
 * What a backup would hold right now, in words (feature P10): "3 saved places, 2 notes and 1 collection". Only what exists is named, and nothing at
 * all gives a sentence of its own.
 */
fun backupSummary(saved: Int, highlights: Int, notes: Int, collections: Int, hasGoal: Boolean = false, duas: Int = 0): String {
    val parts = listOf(
        count(saved, "saved place", "saved places"),
        count(highlights, "highlight", "highlights"),
        count(notes, "note", "notes"),
        count(collections, "collection", "collections"),
        if (hasGoal) "a reading goal" else null,
        count(duas, "saved dua", "saved duas"),
    ).filterNotNull()
    return when (parts.size) {
        0 -> "You have nothing to back up yet."
        1 -> "You have ${parts[0]}."
        else -> "You have ${parts.dropLast(1).joinToString(", ")} and ${parts.last()}."
    }
}

private fun count(n: Int, one: String, many: String): String? = when (n) {
    0 -> null
    1 -> "1 $one"
    else -> "$n $many"
}

/** What the restore page says after it was asked to restore. */
fun restoreMessage(result: RestoreResult): String = when (result) {
    is RestoreResult.Refused -> result.reason
    is RestoreResult.TakenIn -> when (result.changed) {
        0 -> "Everything in this backup was here already."
        1 -> "Taken in: 1 change."
        else -> "Taken in: ${result.changed} changes."
    }
}

/** The name suggested for the backup file of [day]: "quran-app-backup-2026-10-10.json". */
fun backupFileName(day: Long): String = "quran-app-backup-${EpochDay.iso(day)}.json"

/** What the page says after the reader asked to save a file, or null when they cancelled and nothing needs saying. */
fun saveMessage(result: SaveResult): String? = when (result) {
    SaveResult.Saved -> "Saved. Keep the file where you keep important things."
    SaveResult.Cancelled -> null
    is SaveResult.Failed -> "The file could not be saved: ${result.reason}."
}
