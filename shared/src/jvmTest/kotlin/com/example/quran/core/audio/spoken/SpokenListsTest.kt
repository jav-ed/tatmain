package com.example.quran.core.audio.spoken

import com.example.quran.core.data.QuranRepository
import com.example.quran.core.model.AyahRef
import com.example.quran.resources.Res
import com.example.quran.testing.ReadingText
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/** The lists we ship, held against the ayat of the Quran: a list that is one line or one number off would read the wrong ayah everywhere after it. */
class SpokenListsTest {
    // Recordings that lack the ayah or words of it. Each was heard, and why is in Project_Manag/Docs/Spoken_Translations/voices.md: a new one is a decision, never a repair of this list.
    private val knownAbsent = mapOf(
        TranslationVoices.German.id to
            listOf(AyahRef(15, 40), AyahRef(18, 20), AyahRef(18, 26), AyahRef(21, 18), AyahRef(23, 45), AyahRef(30, 11), AyahRef(59, 3)),
        TranslationVoices.Urdu.id to listOf(AyahRef(60, 10)),
        TranslationVoices.English.id to listOf(AyahRef(4, 92), AyahRef(72, 16), AyahRef(95, 7)),
        TranslationVoices.French.id to listOf(AyahRef(3, 145), AyahRef(19, 31), AyahRef(26, 189)),
        TranslationVoices.Filipino.id to listOf(AyahRef(55, 66)),
    )

    @Test
    fun everyVoiceHasEveryAyahButTheKnownOnes() = runBlocking {
        val metadata = QuranRepository(ReadingText.shared).loadMetadata()
        for (voice in TranslationVoices.all) {
            val list = SpokenList.parse(voice, Res.readBytes("files/spoken/${voice.id}.txt").decodeToString())
            val absent = metadata.surahs.flatMap { surah -> (1..surah.ayahCount).map { AyahRef(surah.number, it) } }.filter { list.placeOf(it) == null }
            assertEquals(knownAbsent[voice.id].orEmpty(), absent, voice.id)
        }
    }
}
