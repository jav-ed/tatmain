package com.example.quran.core.data

import com.example.quran.core.audio.spoken.TranslationVoice
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.model.QuranMetadata

/** What the pages of the translations that are read aloud ask for: the size of each language, and the downloads of the one that is opened. */
class SpokenDownloads(private val repository: QuranRepository, private val center: () -> DownloadCenter?) {
    /** The bytes of the whole reading, by the id of its voice. */
    suspend fun sizes(): Map<String, Long> = repository.spokenSizes()

    /** Brings the surahs and juzs of [voice] into the center, where they stay for this run of the app. */
    suspend fun open(voice: TranslationVoice, metadata: QuranMetadata) {
        val center = checkNotNull(center()) { "The downloads of ${voice.id} were opened on a platform that cannot download" }
        center.addWhenOpened(repository.spokenPacks(voice, metadata))
    }
}
