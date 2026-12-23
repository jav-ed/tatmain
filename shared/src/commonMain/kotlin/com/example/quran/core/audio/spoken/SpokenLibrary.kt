package com.example.quran.core.audio.spoken

import com.example.quran.core.audio.streaming.StreamCatalogue
import com.example.quran.core.model.AyahRef
import com.example.quran.resources.Res
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Where the readings of the translations are. A platform that cannot play them hands none to the player, and the choice is not offered there. */
interface SpokenLibrary {
    /** The list of a voice is read when it is first heard, not at every start of the app. */
    fun isReady(voice: TranslationVoice): Boolean
    suspend fun prepare(voice: TranslationVoice)

    /** Null when the reading does not have this ayah. Only after [prepare]. */
    fun placeOf(voice: TranslationVoice, ref: AyahRef): SpokenPlace?
}

/** The readings heard over the internet, from the providers, through the same cache and the same Wi-Fi rule as the recitations ([StreamCatalogue]). */
class StreamedSpokenLibrary(
    private val catalogue: StreamCatalogue,
    private val read: suspend (path: String) -> String = { Res.readBytes(it).decodeToString(throwOnInvalidSequence = true) },
) : SpokenLibrary {
    // Written and read on the player's thread; only the reading of a list leaves it.
    private val lists = mutableMapOf<String, SpokenList>()

    override fun isReady(voice: TranslationVoice): Boolean = voice.id in lists

    override suspend fun prepare(voice: TranslationVoice) {
        if (isReady(voice)) return
        // The network rules of the reader arrive with the catalogue, so nothing is fetched before it.
        catalogue.awaitReady()
        val list = withContext(Dispatchers.Default) { SpokenList.parse(voice, read("files/spoken/${voice.id}.txt")).also { catalogue.add(it.sources) } }
        lists[voice.id] = list
    }

    override fun placeOf(voice: TranslationVoice, ref: AyahRef): SpokenPlace? =
        checkNotNull(lists[voice.id]) { "The list of ${voice.id} was asked for $ref before it was read" }.placeOf(ref)
}
