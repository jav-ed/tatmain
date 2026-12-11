package com.example.quran.core.audio.streaming

import com.example.quran.core.audio.engine.AudioLibrary
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.policy.DownloadPolicy

/** A platform supplies both the native transport/cache and the library that prepares its pinned sources. */
interface RecitationStreaming {
    val library: AudioLibrary
    suspend fun configure(packs: List<DownloadPack>, policy: DownloadPolicy)
}
