package com.example.quran.widget.player

import com.example.quran.core.language.words.LookScenesText
import com.example.quran.core.language.words.PlayerControlsText
import com.example.quran.core.language.words.PrayerCallPageText
import com.example.quran.core.language.words.SharedActionsText
import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.QuranApplication
import com.example.quran.adhan.AdhanStatus
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.Reciter
import com.example.quran.core.audio.Reciters
import com.example.quran.core.audio.resting.resting
import com.example.quran.core.audio.spoken.TranslationVoice
import com.example.quran.core.language.words.WidgetsLooksText
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.model.SurahInfo
import com.example.quran.core.prayer.adhan.AdhanPlayback
import com.example.quran.core.settings.DEFAULT_RECITER_ID
import com.example.quran.widget.reading.Metadata

internal enum class Command(private val labelWords: () -> String) {
    Play({ SharedActionsText.play }), Pause({ SharedActionsText.pause }), Previous({ PlayerControlsText.previousAyah }), Next({ PlayerControlsText.nextAyah }),
    Retry({ SharedActionsText.tryAgain }), Cancel({ WidgetsLooksText.cancelLoading });

    val label: String get() = labelWords()
}

internal fun adhanActive() = when (AdhanStatus.state.value) {
    is AdhanPlayback.Loading, is AdhanPlayback.Playing -> true
    else -> false
}

/** One position for the label, ring, available commands and spoken description. */
internal data class PlayerCard(
    val reciter: Reciter,
    val surah: SurahInfo,
    val ref: AyahRef,
    val action: Command?,
    val previous: Boolean,
    val next: Boolean,
    val following: Boolean = true,
    val status: String? = null,
    /** The voice of a translation that is heard alone; its reader is named then, and no reciter is shown. */
    val reading: TranslationVoice? = null,
) {
    val voiceName get() = reading?.title ?: reciter.name
    val progress get() = ref.ayah.toFloat() / surah.ayahCount
    val position get() = status ?: if (following) SharedPagesText.ayahOf(ref.ayah, surah.ayahCount) else PlayerControlsText.wholeSurah
    val spoken get() = listOf(surah.transliteratedName, voiceName, position).joinToString(", ")

    companion object {
        private fun start(reciter: Reciter, metadata: QuranMetadata, ref: AyahRef): PlayerCard {
            val surah = metadata.surah(ref.surah)
            return PlayerCard(reciter, surah, ref, Command.Play, ref.ayah > 1, ref.ayah < surah.ayahCount)
        }

        // A recitation that waits, with the steps it can take inside what was played.
        private fun resting(state: PlayerState.Resting, metadata: QuranMetadata) = start(state.reciter, metadata, state.ayah)
            .copy(reading = state.heard.aloneVoice, previous = state.movedBy(-1) != state, next = state.movedBy(1) != state)

        fun example(metadata: QuranMetadata, position: AyahRef?) =
            start(Reciters.byId(DEFAULT_RECITER_ID), metadata, position ?: AyahRef(36, 37))

        suspend fun current(app: QuranApplication, state: PlayerState): PlayerCard {
            val metadata = Metadata.get()
            val card = when (state) {
                PlayerState.Idle -> {
                    val saved = app.settingsStore.load()
                    resting(metadata.resting(app.restingPlace(saved), saved.settings.reciter).copy(heard = saved.settings.playMode.heard), metadata)
                }
                is PlayerState.Resting -> resting(state, metadata)
                is PlayerState.Playing -> PlayerCard(
                    state.reciter, metadata.surah(state.ayah.surah), state.ayah,
                    if (state.isPlaying) Command.Pause else Command.Play,
                    state.hasPrevious, state.hasNext, state.following,
                    if (state.isBuffering && state.isPlaying) WidgetsLooksText.buffering else null, state.heard.aloneVoice,
                )
                is PlayerState.Preparing -> PlayerCard(state.reciter, metadata.surah(state.ayah.surah),
                    state.ayah, Command.Cancel, false, false, false, LookScenesText.loading, app.player.mode.value.heard.aloneVoice)
                is PlayerState.Problem -> PlayerCard(state.reciter, metadata.surah(state.ayah.surah),
                    state.ayah, if (state.retryable) Command.Retry else null, false, false, false, if (state.retryable) WidgetsLooksText.couldNotPlay else WidgetsLooksText.openForDetails,
                    app.player.mode.value.heard.aloneVoice)
            }
            return if (adhanActive()) card.copy(action = null, previous = false, next = false, status = PrayerCallPageText.adhan)
            else card
        }
    }
}
