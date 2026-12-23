package com.example.quran.core.data

import com.example.quran.core.download.install.DownloadStore
import com.example.quran.core.download.kinds.ReadingPacks
import com.example.quran.testing.ReadingText
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** The text files that really are in the app match the fingerprints the build recorded for them (SD8). */
class BundledTextCheckTest {
    @Test
    fun everyBundledTextFileMatchesItsRecordedFingerprint() {
        val check = runBlocking { QuranRepository().checkText() }
        // The other Arabic script, the surah/page tables and the five bundled translations. The shipped Tanzil files are left out: the reader is shown the downloaded ones.
        assertEquals(
            listOf("indopak-quranwbw.txt", "quran-data.xml", "translations/de.aburida.txt", "translations/en.rwwad.csv", "translations/en.sahih.txt", "translations/en.transliteration.txt", "translations/ur.jalandhry.txt"),
            check.files.map { it.path },
        )
        check.files.forEach { assertTrue(it.matches, "${it.path} differs from the recorded fingerprint") }
        assertTrue(check.passes)
        assertEquals(ArabicCheck.NotOnPhone, check.arabic)
    }

    @Test
    fun theDownloadedTextPassesAndNamesItsVersion() {
        val arabic = runBlocking { QuranRepository(ReadingText.shared).checkText() }.arabic
        assertTrue(arabic is ArabicCheck.Whole && arabic.version.orEmpty().contains("Version"), "the installed text did not pass: $arabic")
    }

    // The size stays, so only the check can notice. What changes is the name in Tanzil's notice at the end of a copy in a folder of this test, never a line of an ayah.
    @Test
    fun aFileThatWasChangedOnThePhoneDoesNotPass() {
        val root = Files.createTempDirectory("quran-changed-text").toOkioPath()
        val store = DownloadStore(root).also(ReadingText::install)
        val installed = FileSystem.SYSTEM.listRecursively(root).single { it.name == ReadingPacks.ARABIC_FILE }
        val text = FileSystem.SYSTEM.read(installed) { readUtf8() }
        val noticeRenamed = text.split('\n').joinToString("\n") { if (it.startsWith("#")) it.replace("Tanzil", "xxxxxx", ignoreCase = true) else it }
        FileSystem.SYSTEM.write(installed) { writeUtf8(noticeRenamed) }
        val found = assertIs<ArabicCheck.Broken>(runBlocking { QuranRepository(store).checkText() }.arabic).found
        // The finding names the fault, never only that something is wrong.
        assertIs<TextFault.NoticeMissing>(found.fault)
    }
}
