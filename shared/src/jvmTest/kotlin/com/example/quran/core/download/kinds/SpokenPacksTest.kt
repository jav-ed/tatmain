package com.example.quran.core.download.kinds

import com.example.quran.core.audio.spoken.SpokenList
import com.example.quran.core.audio.spoken.SpokenFiles
import com.example.quran.core.audio.spoken.TranslationVoice
import com.example.quran.core.audio.spoken.TranslationVoices
import com.example.quran.core.audio.streaming.StreamCatalogue
import com.example.quran.core.data.QuranRepository
import com.example.quran.core.model.AyahRef
import com.example.quran.resources.Res
import com.example.quran.testing.ReadingText
import kotlinx.coroutines.runBlocking
import java.io.File
import java.io.RandomAccessFile
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What is downloaded must be what the player looks for: a file under another name would be paid for and never heard. */
class SpokenPacksTest {
    private val repository = QuranRepository(ReadingText.shared)
    private val metadata = runBlocking { repository.loadMetadata() }

    private fun packs(voice: TranslationVoice) = runBlocking { repository.spokenPacks(voice, metadata) }
    private fun list(voice: TranslationVoice) = SpokenList.parse(voice, runBlocking { Res.readBytes("files/spoken/${voice.id}.txt") }.decodeToString())

    @Test
    fun everyLanguageHasAllSurahsWithTheFilesThePlayerPlays() {
        val sizes = runBlocking { repository.spokenSizes() }
        for (voice in TranslationVoices.all) {
            val packs = packs(voice)
            val surahs = packs.filterNot { SpokenPacks.isJuz(it.id) }
            assertEquals((1..114).map { SpokenPacks.packId(voice.id, it) }, surahs.map { it.id })
            val list = list(voice)
            val played = metadata.surahs.flatMap { list.placesOf(it.number, 1..it.ayahCount) }.associate { it.path to it.source }
            val files = surahs.flatMap { it.files }
            assertEquals(played.mapValues { it.value.url to it.value.bytes }, files.associate { it.path to (it.url to it.bytes) }, voice.id)
            assertEquals(files.size, played.size, "${voice.id}: no file is in two surahs")
            assertEquals(sizes.getValue(voice.id), files.sumOf { it.bytes }, voice.id)
            // A juz is a second way to the same files. German has a file per surah, which cannot be cut.
            val juzs = packs - surahs.toSet()
            assertEquals(if (voice == TranslationVoices.German) 0 else 30, juzs.size, voice.id)
            if (juzs.isNotEmpty()) assertEquals(files.map { it.path }, juzs.flatMap { it.files }.map { it.path }, voice.id)
        }
    }

    @Test
    fun aVoiceIsKnownAtTheStartWhenSomethingOfItIsHereOrWaits() {
        val french = packs(TranslationVoices.French)
        val juz = french.last()
        assertEquals(TranslationVoices.French, SpokenPacks.voiceOf(juz.id))
        assertEquals(listOf(TranslationVoices.French), SpokenPacks.voicesIn(held = listOf(juz.stagingName, "recitation_ar.husary_1"), queued = emptyList()))
        assertEquals(listOf(TranslationVoices.French), SpokenPacks.voicesIn(held = listOf(french.first().stagingName), queued = emptyList()))
        assertEquals(listOf(TranslationVoices.German), SpokenPacks.voicesIn(held = emptyList(), queued = listOf(SpokenPacks.packId(TranslationVoices.German.id, 2))))
        assertTrue(SpokenPacks.voicesIn(listOf("recitation_ar.husary_1"), listOf("tanzil:de.aburida")).isEmpty())
    }

    @Test
    fun theFileOnThePhoneIsHeardOnlyWhenItIsTheRecordingTheListMeans() = runBlocking {
        val root = Files.createTempDirectory("spoken").toFile()
        try {
            val voice = TranslationVoices.French
            val library = SpokenFiles(StreamCatalogue().apply { register(repository.recitationPacks(metadata)) }, root.absolutePath)
            library.prepare(voice)
            val file = packs(voice).first().files.first()
            val here = File(root, file.path)
            assertNull(library.placeOf(voice, AyahRef(1, 1))?.onPhone)
            checkNotNull(here.parentFile).mkdirs()
            RandomAccessFile(here, "rw").use { it.setLength(file.bytes) }
            assertEquals(here.absolutePath, library.placeOf(voice, AyahRef(1, 1))?.onPhone)
            RandomAccessFile(here, "rw").use { it.setLength(file.bytes - 1) }
            assertNull(library.placeOf(voice, AyahRef(1, 1))?.onPhone, "Another size is another recording")
        } finally {
            root.deleteRecursively()
        }
    }
}
