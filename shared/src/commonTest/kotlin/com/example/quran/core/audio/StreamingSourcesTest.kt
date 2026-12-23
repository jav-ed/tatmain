package com.example.quran.core.audio

import com.example.quran.core.audio.streaming.StreamCatalogue
import com.example.quran.core.audio.streaming.StreamSource
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.License
import com.example.quran.core.download.model.PackFile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 9/10: permission boundaries and pinned originals must survive the new online route without another source lookup. */
class StreamingSourcesTest {
    @Test
    fun onlyTheApprovedRoutesAreEligible() {
        assertTrue(StreamSource.permitted("https://cdn.islamic.network/quran/audio/64/example/1.mp3"))
        assertTrue(StreamSource.permitted("https://cdn.mp3quran.net/audio/example/001.mp3"))
        assertTrue(StreamSource.permitted("https://assets.tatmain.javedab.com/recitation/translation/de/example/002-283-286-0123456789ab.webm"))
        listOf("https://assets.tatmain.javedab.com/adhan/example.webm", "http://cdn.mp3quran.net/001.mp3", "https://everyayah.com/001.mp3", "https://tatmain.javedab.com/001.mp3",
            "https://cdn.mp3quran.net.example.com/001.mp3", "https://user@cdn.mp3quran.net/001.mp3").forEach { assertFalse(StreamSource.permitted(it), it) }
    }

    @Test
    fun unknownAndChangedSourceIdentitiesAreRefused() {
        val catalogue = StreamCatalogue()
        val file = PackFile("https://cdn.mp3quran.net/audio/example/001.mp3", "Audio/example/001.mp3", "a".repeat(64), 1)
        catalogue.register(listOf(pack(file)))
        val source = checkNotNull(catalogue.source(file.path))
        assertEquals(source, catalogue.sourceForKey(source.cacheKey))
        assertFailsWith<IllegalStateException> { catalogue.sourceAt("https://cdn.mp3quran.net/audio/example/002.mp3") }
        assertFailsWith<IllegalArgumentException> {
            catalogue.register(listOf(pack(PackFile(file.url, file.path, "b".repeat(64), 1))))
        }
    }

    @Test
    fun aDownloadExceptionDoesNotCreateAnApprovedStreamingRoute() {
        val catalogue = StreamCatalogue()
        val file = PackFile("https://everyayah.com/example/001001.mp3", "Audio/example/001001.mp3", "a".repeat(64), 1)
        catalogue.register(listOf(pack(file)))
        assertNull(catalogue.source(file.path))
    }

    private fun pack(file: PackFile) = DownloadPack("recitation:example:1", AssetKind.Recitation, "Example", "Example",
        Reciters.RaadAlKurdi.source.provider, License.MP3Quran, listOf(file))
}
