package com.example.quran.core.download.kinds

import com.example.quran.core.data.TanzilTextParser
import com.example.quran.core.download.model.ContentCheck
import com.example.quran.core.download.model.StagedFile
import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.core.model.QuranMetadata

/**
 * The final checks of the first run (Project_Manag/Docs/First_Run/first_Run_Plan.md): is what Tanzil sent a Quran text of the shape the app can use?
 * Tanzil may change its text without telling us, so nothing here pins a letter. The questions are about structure only: strict UTF-8; every line `sura|aya|text`
 * with no carriage return, no empty text and the ayat in order (the parser's own rules); every surah with exactly the number of ayat the tables of the app say, so all 114
 * surahs and 6,236 ayat are there; and the notice of Tanzil at the end, because its licence asks to keep it.
 * A file that fails is never placed. The reason names the file and what is wrong, so the log says it exactly, and the reader sees one plain message.
 * The same checks run on every file of the pack: the Arabic text and the text the search looks in have the same shape.
 */
class QuranTextCheck(private val metadata: QuranMetadata) : ContentCheck {
    override fun verify(files: List<StagedFile>) {
        files.forEach(::verifyFile)
    }

    private fun verifyFile(file: StagedFile) {
        val name = file.path.substringAfterLast('/')
        fun fail(reason: String): Nothing = throw DownloadFailure.ChangedAtSource(name, reason)

        val text = try {
            file.bytes.decodeToString(throwOnInvalidSequence = true)
        } catch (invalid: CharacterCodingException) {
            fail("it is not valid UTF-8")
        }
        val parsed = try {
            TanzilTextParser.parse(text)
        } catch (shape: IllegalArgumentException) {
            fail(shape.message ?: "its lines are not in the form sura|aya|text")
        }
        for (surah in metadata.surahs) {
            val found = parsed.passages.surah(surah.number).size
            if (found != surah.ayahCount) fail("surah ${surah.number} has $found ayat, the tables of the app say ${surah.ayahCount}")
        }
        if (parsed.footer.none { it.startsWith("#") && it.contains(NOTICE_WORD, ignoreCase = true) }) fail("the notice of $NOTICE_WORD at its end is missing")
    }

    private companion object {
        const val NOTICE_WORD = "Tanzil"
    }
}
