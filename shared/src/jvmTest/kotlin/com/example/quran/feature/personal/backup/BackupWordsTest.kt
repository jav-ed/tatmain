package com.example.quran.feature.personal.backup

import com.example.quran.core.personal.RestoreResult
import kotlin.test.Test
import kotlin.test.assertEquals

/** The sentences of the backup page. */
class BackupWordsTest {
    @Test
    fun theSummaryNamesOnlyWhatExists() {
        assertEquals("You have nothing to back up yet.", backupSummary(0, 0, 0, 0))
        assertEquals("You have 1 note.", backupSummary(0, 0, 1, 0))
        assertEquals("You have 3 saved places and 1 collection.", backupSummary(3, 0, 0, 1))
        assertEquals("You have 3 saved places, 2 highlights, 5 notes and 1 collection.", backupSummary(3, 2, 5, 1))
        assertEquals("You have a reading goal.", backupSummary(0, 0, 0, 0, hasGoal = true))
        assertEquals("You have 1 note and a reading goal.", backupSummary(0, 0, 1, 0, hasGoal = true))
        // Saved duas travel in the backup, so a reader who only saved duas is not told there is nothing to back up.
        assertEquals("You have 1 saved dua.", backupSummary(0, 0, 0, 0, duas = 1))
        assertEquals("You have 2 notes and 3 saved duas.", backupSummary(0, 0, 2, 0, duas = 3))
    }

    @Test
    fun theFileIsNamedAfterTheDay() {
        assertEquals("quran-app-backup-2027-04-14.json", backupFileName(20_922))
    }

    @Test
    fun aSaveSaysWhatHappenedAndNothingWhenCancelled() {
        assertEquals("Saved. Keep the file where you keep important things.", saveMessage(SaveResult.Saved))
        assertEquals(null, saveMessage(SaveResult.Cancelled))
        assertEquals("The file could not be saved: the phone is full.", saveMessage(SaveResult.Failed("the phone is full")))
    }

    @Test
    fun aRestoreSaysWhatHappened() {
        assertEquals("Everything in this backup was here already.", restoreMessage(RestoreResult.TakenIn(0)))
        assertEquals("Taken in: 1 change.", restoreMessage(RestoreResult.TakenIn(1)))
        assertEquals("Taken in: 6 changes.", restoreMessage(RestoreResult.TakenIn(6)))
        assertEquals("This is not a backup of this app", restoreMessage(RestoreResult.Refused("This is not a backup of this app")))
    }
}
