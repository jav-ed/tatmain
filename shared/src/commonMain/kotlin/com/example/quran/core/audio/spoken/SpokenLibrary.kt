package com.example.quran.core.audio.spoken

import com.example.quran.core.audio.streaming.StreamCatalogue
import com.example.quran.core.model.AyahRef
import com.example.quran.resources.Res
import okio.FileSystem
import okio.Path.Companion.toPath
import okio.SYSTEM
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Where the readings of the translations are. A platform that cannot play them hands none to the player, and the choice is not offered there. */
interface SpokenLibrary {
    /** Whether an ayah that is not on the phone is heard over the internet. Where it is not, the listener is told to download it. */
    val streams: Boolean get() = true

    /** The list of a voice is read when it is first heard, not at every start of the app. */
    fun isReady(voice: TranslationVoice): Boolean
    suspend fun prepare(voice: TranslationVoice)

    /** Null when the reading does not have this ayah. Only after [prepare]. */
    fun placeOf(voice: TranslationVoice, ref: AyahRef): SpokenPlace?
}

/**
 * The readings, from the phone where the listener has downloaded them (under [root], [com.example.quran.core.download.kinds.SpokenPacks]), otherwise over the internet from the providers, through the
 * same cache and the same Wi-Fi rule as the recitations ([StreamCatalogue]). Without a [catalogue] only what is on the phone is heard: an iPhone streams nothing, its recitations neither.
 */
class SpokenFiles(
    private val catalogue: StreamCatalogue?,
    private val root: String,
    private val read: suspend (path: String) -> String = { Res.readBytes(it).decodeToString(throwOnInvalidSequence = true) },
) : SpokenLibrary {
    override val streams: Boolean get() = catalogue != null

    // Written and read on the player's thread; only the reading of a list leaves it.
    private val lists = mutableMapOf<String, SpokenList>()

    override fun isReady(voice: TranslationVoice): Boolean = voice.id in lists

    override suspend fun prepare(voice: TranslationVoice) {
        if (isReady(voice)) return
        // The network rules of the reader arrive with the catalogue, so nothing is fetched before it.
        catalogue?.awaitReady()
        val list = withContext(Dispatchers.Default) { SpokenList.parse(voice, read("files/spoken/${voice.id}.txt")).also { catalogue?.add(it.sources) } }
        lists[voice.id] = list
    }

    override fun placeOf(voice: TranslationVoice, ref: AyahRef): SpokenPlace? =
        checkNotNull(lists[voice.id]) { "The list of ${voice.id} was asked for $ref before it was read" }.placeOf(ref)?.let { it.copy(onPhone = held(it)) }

    // The size is compared too: a newer list may name another recording, whose times do not fit the one that is still on the phone.
    private fun held(place: SpokenPlace): String? {
        val file = root.toPath().resolve(place.path)
        return file.toString().takeIf { FileSystem.SYSTEM.metadataOrNull(file)?.size == place.source.bytes }
    }
}
