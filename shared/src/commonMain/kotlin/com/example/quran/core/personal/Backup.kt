package com.example.quran.core.personal

import com.example.quran.core.model.QuranMetadata

/** What happened when the reader asked to restore a backup (feature P10). */
sealed interface RestoreResult {
    /** The backup was read and merged in. [changed] is how many rows of the phone were added or replaced by a newer change, zero when the phone had all of it already. */
    data class TakenIn(val changed: Int) : RestoreResult

    /** Nothing was taken in. [reason] is a sentence for the reader. */
    data class Refused(val reason: String) : RestoreResult
}

/**
 * Reads the backup [text] and merges it into this data, or says in a sentence why it did not. Text that is not a backup, a backup of a newer
 * version, a place the Quran does not have and a row the app cannot read are all refused before anything is written, so a bad paste never leaves
 * the data half changed. The places are checked against [metadata] here because the database only knows the numbers, not how long each surah is.
 */
suspend fun PersonalData.restoreFrom(text: String, metadata: QuranMetadata): RestoreResult {
    val snapshot = try {
        PersonalSnapshot.fromText(text.trim())
    } catch (refused: IllegalArgumentException) {
        // The message of fromText is written for the reader.
        return RestoreResult.Refused(refused.message ?: "This is not a backup of this app")
    }
    val missing = try {
        snapshot.places().firstOrNull { !metadata.contains(it) }
    } catch (broken: IllegalArgumentException) {
        return RestoreResult.Refused("This backup names a place that does not exist (${broken.message}), so nothing was taken in")
    }
    if (missing != null) return RestoreResult.Refused("This backup names a place the Quran does not have ($missing), so nothing was taken in")
    val total = metadata.surahs.sumOf { it.ayahCount }
    val outside = snapshot.readingGoals.firstOrNull { it.startIndex >= total }
    if (outside != null) return RestoreResult.Refused("This backup has a reading goal that starts at ayah number ${outside.startIndex}, but the Quran has $total ayat, so nothing was taken in")
    return try {
        RestoreResult.TakenIn(merge(snapshot))
    } catch (broken: IllegalArgumentException) {
        // merge checks every row before it writes the first one.
        RestoreResult.Refused("A row of this backup cannot be read (${broken.message}), so nothing was taken in")
    }
}
