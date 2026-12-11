package com.example.quran.core.data

import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The text files that really are in the app match the fingerprints the build recorded for them (SD8). */
class BundledTextCheckTest {
    @Test
    fun everyBundledTextFileMatchesItsRecordedFingerprint() {
        val check = runBlocking { QuranRepository().checkText() }
        // The Arabic text in every script, the clean search script, the surah/page tables, and the four bundled translations.
        assertEquals(
            listOf("hafs-nastaleeq.json", "indopak-quranwbw.txt", "quran-data.xml", "quran-simple-clean.txt", "quran-uthmani.txt", "translations/de.aburida.txt", "translations/en.sahih.txt", "translations/en.transliteration.txt", "translations/ur.jalandhry.txt"),
            check.files.map { it.path },
        )
        check.files.forEach { assertTrue(it.matches, "${it.path} differs from the recorded fingerprint") }
        assertTrue(check.allMatch)
        assertTrue(check.version.contains("Version"), "the version line names no version")
    }
}
