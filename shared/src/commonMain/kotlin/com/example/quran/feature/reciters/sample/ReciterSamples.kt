package com.example.quran.feature.reciters.sample

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.Reciter
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.kinds.RecitationPacks
import com.example.quran.core.download.model.InstallProgress
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.words
import com.example.quran.core.model.QuranMetadata

/** What the sample button of a reciter shows. */
sealed interface SampleState {
    /** Nothing happens: a tap hears the voice. */
    data object Ready : SampleState

    /** The few files of the sample are on their way, [fraction] of them is here (null until it is known). */
    data class Getting(val fraction: Float?) : SampleState

    /** The sample plays, a tap stops it. */
    data object Playing : SampleState

    /** The few files could not be got: [words] says why, in our own words, and a tap tries again. */
    data class Problem(val words: String) : SampleState

    /** This voice cannot be heard here: its recording is not on the phone and cannot be downloaded. There is no button. */
    data object Unavailable : SampleState
}

/**
 * The short hearing of a reciter (feature A5): Al-Fatiha, the whole surah once, in that voice. It uses what is already there: the recording on the phone
 * if it is, otherwise the pack of that one surah, which the downloads fetch like any other (a small download, checked byte for byte, put in the folder the
 * player reads), so what was heard once is also there the next time and is part of the recitation if the reader gets all of it later.
 */
@Stable
class ReciterSamples internal constructor(
    private val center: DownloadCenter?,
    private val player: PlaybackController,
    private val metadata: QuranMetadata,
) {
    // The reciter whose sample was asked for and is not heard yet. A reader who leaves the page leaves it unheard: the small download goes on, nothing plays by itself later.
    var wanted: Reciter? by mutableStateOf(null)
        private set

    // What went wrong with the last sample that was asked for, until the reader asks again.
    private var problem: Pair<Reciter, String>? by mutableStateOf(null)

    private val fatiha get() = metadata.surah(SAMPLE_SURAH)

    fun packIdOf(reciter: Reciter): String = RecitationPacks.packId(reciter.id, SAMPLE_SURAH)

    // A reciter that can be downloaded is on the phone when its pack of this surah is ready, which the disk proved (the marker and every file). One that cannot be
    // downloaded (a recording that was put on the phone by hand) is asked of the player, which looks for the files.
    private fun onPhone(reciter: Reciter, packStates: Map<String, PackState>): Boolean =
        packStates[packIdOf(reciter)]?.let { it == PackState.Ready } ?: player.hasSurah(reciter, SAMPLE_SURAH, fatiha.ayahCount)

    /** What the button of [reciter] shows, from what the player plays and what the downloads say. */
    fun stateOf(reciter: Reciter, playerState: PlayerState, packStates: Map<String, PackState>): SampleState {
        val playing = playerState as? PlayerState.Playing
        if (playing != null && playing.sample && playing.reciter.id == reciter.id && playing.isPlaying) return SampleState.Playing
        if (wanted == reciter) {
            when (val state = packStates[packIdOf(reciter)]) {
                PackState.Waiting, PackState.WaitingForWifi -> return SampleState.Getting(null)
                is PackState.Working -> return SampleState.Getting((state.progress as? InstallProgress.Fetching)?.let { if (it.total == 0L) 0f else it.done.toFloat() / it.total })
                else -> Unit
            }
        }
        problem?.takeIf { it.first == reciter }?.let { return SampleState.Problem(it.second) }
        return if (packIdOf(reciter) in packStates || onPhone(reciter, packStates)) SampleState.Ready else SampleState.Unavailable
    }

    /** A tap on the button: stop the sample that plays, hear the voice, or fetch the few files first and then hear it. */
    fun press(reciter: Reciter, playerState: PlayerState) {
        val playing = playerState as? PlayerState.Playing
        if (playing != null && playing.sample && playing.reciter.id == reciter.id && playing.isPlaying) {
            player.stop()
            return
        }
        problem = null
        if (onPhone(reciter, center?.states?.value ?: emptyMap())) {
            wanted = null
            hear(reciter)
            return
        }
        val downloads = checkNotNull(center) { "${reciter.name} cannot be heard here: its recording is not on the phone and this platform cannot download" }
        wanted = reciter
        downloads.get(packIdOf(reciter))
    }

    /**
     * Another voice was taken: while the reader is hearing one, or waits for it, the new one is heard in its place, so the voices are compared with one tap each. The old hearing ends first, or the
     * player would carry it on in the new voice (what a change of the reciter does to a surah that plays).
     */
    fun follow(reciter: Reciter, playerState: PlayerState) {
        val playing = playerState as? PlayerState.Playing
        val heard = playing != null && playing.sample && playing.isPlaying
        if (!heard && wanted == null) return
        if (heard) player.stop()
        wanted = null
        if (stateOf(reciter, PlayerState.Idle, center?.states?.value.orEmpty()) != SampleState.Unavailable) press(reciter, PlayerState.Idle)
    }

    /** Called when the downloads change: the sample that was asked for plays once its files are in, and is forgotten if the download did not work. */
    internal fun arrived(packStates: Map<String, PackState>) {
        val reciter = wanted ?: return
        when (val state = packStates[packIdOf(reciter)]) {
            PackState.Ready -> {
                wanted = null
                hear(reciter)
            }
            is PackState.Failed -> {
                wanted = null
                problem = reciter to (state.failure.words(checkNotNull(center) { "A sample failed without a center" }.pack(packIdOf(reciter))))
            }
            PackState.NotYet, is PackState.Paused -> wanted = null
            else -> Unit
        }
    }

    private fun hear(reciter: Reciter) = player.playSample(reciter, SAMPLE_SURAH, fatiha.transliteratedName, fatiha.ayahCount)

    private companion object {
        // Al-Fatiha: it has no lead-in file (the Bismillah of the other surahs is its own first ayah), so its own files are all the sample needs.
        const val SAMPLE_SURAH = 1
    }
}

/** The samples of the page: remembered with the player and the downloads, and told when the downloads change so a sample that was waited for plays. */
@Composable
fun rememberReciterSamples(center: DownloadCenter?, player: PlaybackController, metadata: QuranMetadata): ReciterSamples {
    val samples = remember(center, player, metadata) { ReciterSamples(center, player, metadata) }
    LaunchedEffect(samples, center) {
        center?.states?.collect { samples.arrived(it) }
    }
    return samples
}
