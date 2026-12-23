package com.example.quran.core.download

import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.download.model.InstallProgress
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.model.thanksWords
import com.example.quran.core.download.model.source
import com.example.quran.core.download.model.thanks
import com.example.quran.core.download.transfer.DownloadFailure
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The words of the downloads: sizes, the ask, the steps, the thanks and the failures, in the natural voice. */
class InstallWordsTest {
    private val pack = testPack("a.txt" to ByteArray(900_000))

    @Test
    fun sizesAreWrittenInTheUnitsAReaderKnows() {
        assertEquals("0 B", formatBytes(0))
        assertEquals("999 B", formatBytes(999))
        assertEquals("1 KB", formatBytes(1_000))
        assertEquals("52 KB", formatBytes(52_300))
        assertEquals("1.0 MB", formatBytes(999_999))
        assertEquals("900 KB", formatBytes(900_000))
        assertEquals("1.0 MB", formatBytes(1_000_000))
        assertEquals("2.5 MB", formatBytes(2_536_347))
        assertEquals("1.2 GB", formatBytes(1_232_000_000))
    }

    @Test
    fun theAskSaysTheSizeFirstAndWhereItComesFrom() {
        assertEquals("From Tanzil (tanzil.net). Delivered from files.test.", pack.askWords())
        assertEquals("From Tanzil (tanzil.net). Delivered from files.test.", testPack("a.txt" to ByteArray(2_536_347)).askWords())
    }

    @Test
    fun theThanksIsTheOwnersSentenceAndTheDuaAsksArRahmanForThem() {
        assertEquals("JazakAllahu khairan, Tanzil. May Ar-Rahman accept from them and reward them in this life and the next.", DataProvider.Tanzil.thanks())
        assertEquals(
            "JazakAllahu khairan, Islamic Network and Mishary Alafasy. May Ar-Rahman accept from them and reward them in this life and the next.",
            thanksWords(listOf("Islamic Network", "Mishary Alafasy"), islamicInstitution = true),
        )
        assertTrue(thanksWords(listOf("A", "B", "C"), islamicInstitution = true).startsWith("JazakAllahu khairan, A, B and C."))
    }

    // Owner, 2026-10-11, very important: the du'a is made for everyone doing Islamic work who names themselves Muslim (widened 2026-12-03), never for a platform or an organisation that is not one.
    @Test
    fun whoIsNotAnIslamicInstitutionGetsAPlainThankYouAndNoDua() {
        val plain = thanksWords(listOf("GitHub"), islamicInstitution = false)
        assertEquals("Thank you, GitHub.", plain)
        assertEquals("Thank you, A, B and C.", thanksWords(listOf("A", "B", "C"), islamicInstitution = false))
        for (word in listOf("Ar-Rahman", "JazakAllahu", "May ", "Allah", "reward")) {
            assertTrue(word !in plain, "A thanks to someone who is not an Islamic institution must not hold '$word'")
        }
    }

    @Test
    fun theDuaFollowsTheProviderOfThePackAndTheListOfIslamicProvidersIsOnPurpose() {
        assertEquals("JazakAllahu khairan, Tanzil. May Ar-Rahman accept from them and reward them in this life and the next.", pack.thanks())
        // Adding a provider or changing a flag must be a decision of the owner: this list is the one in Project_Manag/Docs/Brand/thanks_And_Dua.md.
        assertEquals(setOf(DataProvider.Tanzil, DataProvider.IslamicNetwork, DataProvider.MP3Quran, DataProvider.AlAdhan, DataProvider.IslamHouse, DataProvider.QuranEnc, DataProvider.TwoHolyMosques), DataProvider.entries.filter { it.islamicInstitution }.toSet())
    }

    @Test
    fun theSourceIsToldPlainly() {
        assertEquals("These files come from tanzil.net, where Tanzil shares the Quran text and the translations. Made by Saheeh International.", DataProvider.Tanzil.source("Saheeh International"))
    }

    @Test
    fun theStepsNameTheProviderAndTheNumbers() {
        assertEquals("Downloading from files.test", InstallProgress.Fetching(0, 1, 1, 1).words(pack))
        assertEquals("400 of 900 KB", InstallProgress.Fetching(400_000, 900_000, 1, 1).numbers())
        assertEquals("0.4 of 2.5 MB", InstallProgress.Fetching(400_000, 2_536_347, 1, 1).numbers())
        assertEquals("1.1 of 1.2 GB", formatProgress(1_100_000_000, 1_232_000_000))
        assertEquals("Checking that every byte is exactly as Tanzil published it", InstallProgress.Checking(1, 1).words(pack))
        assertEquals("Putting it in place", InstallProgress.Placing.words(pack))
        assertEquals("Alhamdulillah, it is installed.", INSTALLED_WORDS)
    }

    @Test
    fun aFailureNeverCheersAndAsksArRahmanForEase() {
        val failures = listOf(
            DownloadFailure.NoConnection(),
            DownloadFailure.TimedOut(),
            DownloadFailure.ServerSaid(503),
            DownloadFailure.NoRoom(12_000_000),
            DownloadFailure.Other(IllegalStateException("x")),
        )
        for (failure in failures) {
            val words = failure.words(pack)
            assertTrue("May Ar-Rahman make it easy for you." in words, words)
            assertFalse(listOf("Mashallah", "Alhamdulillah", "Subhanallah").any { it in words }, words)
        }
        // The changed file is the one failure that is not about the phone: it says the file is not the verified copy and that the app cannot use it. It never promises a newer app
        // (Project_Manag/Docs/Investigation/Downloads/catalog_And_Verification.md: "It does not assume that a newer app exists").
        val changed = DownloadFailure.ChangedAtSource("a.txt").words(pack)
        assertTrue("did not match the verified copy" in changed, changed)
        assertFalse(listOf("inshallah", "newer", "Alhamdulillah").any { it in changed }, changed)
    }

    @Test
    fun aPausedPackSaysWhatItKept() {
        assertEquals("Paused, 400 KB kept", PackState.Paused(400_000).words())
        assertEquals("Waiting to continue", PackState.Paused(0).words())
    }

    @Test
    fun aRowSaysWhatThePackIsOrWhereItStands() {
        assertEquals("900 KB", pack.rowWords(PackState.NotYet, builtIn = false))
        assertEquals("Waiting for its turn", pack.rowWords(PackState.Waiting, false))
        assertEquals("Downloading · 400 of 900 KB", pack.rowWords(PackState.Working(InstallProgress.Fetching(400_000, 900_000, 1, 1)), false))
        assertEquals("Checking every byte", pack.rowWords(PackState.Working(InstallProgress.Checking(1, 1)), false))
        assertEquals("Paused, 400 KB kept", pack.rowWords(PackState.Paused(400_000), false))
        assertEquals("On this phone · 900 KB", pack.rowWords(PackState.Ready, false))
        assertEquals("Part of the app", pack.rowWords(PackState.Ready, true))
        assertEquals("Did not work, nothing was changed", pack.rowWords(PackState.Failed(DownloadFailure.NoConnection()), false))
    }

    @Test
    fun everyStateOfARowHasItsWordForTheAction() {
        assertEquals("Get", PackState.NotYet.actionWord())
        assertEquals("Pause", PackState.Waiting.actionWord())
        assertEquals("Pause", PackState.Working(InstallProgress.Starting).actionWord())
        assertEquals("Continue", PackState.Paused(0).actionWord())
        assertEquals(null, PackState.Ready.actionWord())
        assertEquals("Try again", PackState.Failed(DownloadFailure.TimedOut()).actionWord())
    }
}
