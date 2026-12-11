package com.example.quran.core.download

import com.example.quran.core.download.model.InstallProgress
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.testing.ReadingText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** What the first-run loader shows at each moment of the install: the step that runs, the bytes, the thanks and the reason of a stop. */
class ReadingLoadTest {
    private val pack = ReadingText.pack
    private fun load(state: PackState, textRead: Boolean = false) = readingLoadOf(state, pack, textRead)

    @Test
    fun theThreeStepsFollowTheInstall() {
        assertEquals(ReadingLoad.Working(LoaderStep.Downloaded), load(PackState.Waiting))
        assertEquals(ReadingLoad.Working(LoaderStep.Downloaded), load(PackState.Working(InstallProgress.Starting)))
        assertEquals(ReadingLoad.Working(LoaderStep.FinalChecks), load(PackState.Working(InstallProgress.Checking(1, 2))))
        assertEquals(ReadingLoad.Working(LoaderStep.FinalChecks), load(PackState.Working(InstallProgress.Processing(1, 2, "Making it ready"))))
        assertEquals(ReadingLoad.Working(LoaderStep.Inclusion), load(PackState.Working(InstallProgress.Placing)))
    }

    @Test
    fun thePackIsPlacedButTheTextIsOnlyInTheAppOnceItIsRead() {
        assertEquals(ReadingLoad.Working(LoaderStep.Inclusion), load(PackState.Ready, textRead = false))
        assertEquals(ReadingLoad.Done, load(PackState.Ready, textRead = true))
    }

    @Test
    fun theBytesThatArrivedAreSaidAndTheLineNeverRunsPastItsEnd() {
        val half = load(PackState.Working(InstallProgress.Fetching(1_100_000, 2_200_000, 1, 2)))
        assertEquals(ReadingLoad.Working(LoaderStep.Downloaded, 0.5f, "1.1 of 2.2 MB"), half)
        // The size is only a guess, so the installer never reports less than arrived; the line is held at its end all the same.
        val over = load(PackState.Working(InstallProgress.Fetching(3_000_000, 2_200_000, 2, 2)))
        assertEquals(1f, assertIs<ReadingLoad.Working>(over).fraction)
    }

    @Test
    fun aStopSaysWhyAndNamesTheOneThingToDo() {
        assertEquals(LoaderAction.OpenDownloads, assertIs<ReadingLoad.Stopped>(load(PackState.WaitingForWifi)).action)
        assertEquals(LoaderAction.Continue, assertIs<ReadingLoad.Stopped>(load(PackState.Paused(1_000))).action)
        assertEquals(LoaderAction.TryAgain, assertIs<ReadingLoad.Stopped>(load(PackState.NotYet)).action)
        val offline = assertIs<ReadingLoad.Stopped>(load(PackState.Failed(DownloadFailure.NoConnection())))
        assertEquals(LoaderAction.TryAgain, offline.action)
        assertTrue("No connection" in offline.why)
    }

    @Test
    fun aTextThatCannotBeUsedIsNotBlamedOnAVerifiedCopyWeNeverHad() {
        val said = assertIs<ReadingLoad.Stopped>(load(PackState.Failed(DownloadFailure.ChangedAtSource("quran-uthmani.txt", "line 3 has no text")))).why
        assertFalse("verified copy" in said)
        // The exact reason is for the log, never for the reader.
        assertFalse("line 3" in said)
        assertTrue("could not be used" in said)
    }
}
