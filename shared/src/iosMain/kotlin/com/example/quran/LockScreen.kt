package com.example.quran

import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.engine.AudioEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import platform.MediaPlayer.MPMediaItemPropertyArtist
import platform.MediaPlayer.MPMediaItemPropertyPlaybackDuration
import platform.MediaPlayer.MPMediaItemPropertyTitle
import platform.MediaPlayer.MPNowPlayingInfoCenter
import platform.MediaPlayer.MPNowPlayingInfoPropertyElapsedPlaybackTime
import platform.MediaPlayer.MPNowPlayingInfoPropertyPlaybackRate
import platform.MediaPlayer.MPRemoteCommand
import platform.MediaPlayer.MPRemoteCommandCenter
import platform.MediaPlayer.MPRemoteCommandHandlerStatusSuccess

/**
 * The recitation on the lock screen, in Control Center and on a headset: what is heard, and its buttons. The buttons go through the [controller], as SessionPlayer does on
 * Android, so every screen agrees. Only the recitation has one, never the second player of the duas. [scope] runs on the main thread.
 */
internal class LockScreen(private val controller: PlaybackController, private val engine: AudioEngine, scope: CoroutineScope) {
    private val info = MPNowPlayingInfoCenter.defaultCenter()
    private val buttons = MPRemoteCommandCenter.sharedCommandCenter()

    init {
        buttons.playCommand.does(controller::resume)
        buttons.pauseCommand.does(controller::pause)
        buttons.togglePlayPauseCommand.does(controller::toggle)
        buttons.nextTrackCommand.does(controller::skipToNext)
        buttons.previousTrackCommand.does(controller::skipToPrevious)
        scope.launch {
            controller.state.collectLatest { state ->
                when (state) {
                    is PlayerState.Playing -> {
                        show(state)
                        // The length is known only once the file is prepared, and nothing reports that moment.
                        while (engine.durationMillis() == null) delay(LENGTH_CHECK_MILLIS)
                        show(state)
                    }
                    // The next surah is on its way: what was shown stays until it plays.
                    is PlayerState.Preparing -> Unit
                    // A recitation that rests from an earlier visit has nothing loaded, so there is nothing to show before Play.
                    PlayerState.Idle, is PlayerState.Resting, is PlayerState.Problem -> info.nowPlayingInfo = null
                }
            }
        }
    }

    private fun show(state: PlayerState.Playing) {
        buttons.nextTrackCommand.enabled = state.hasNext
        buttons.previousTrackCommand.enabled = state.hasPrevious
        info.nowPlayingInfo = buildMap<Any?, Any?> {
            put(MPMediaItemPropertyTitle, if (state.following) "${state.surahName} · ayah ${state.ayah.ayah}" else state.surahName)
            put(MPMediaItemPropertyArtist, state.voiceName)
            put(MPNowPlayingInfoPropertyElapsedPlaybackTime, engine.positionMillis() / MILLIS_PER_SECOND)
            put(MPNowPlayingInfoPropertyPlaybackRate, if (state.isPlaying) controller.mode.value.speed.factor.toDouble() else 0.0)
            engine.durationMillis()?.let { put(MPMediaItemPropertyPlaybackDuration, it / MILLIS_PER_SECOND) }
        }
    }

    private fun MPRemoteCommand.does(action: () -> Unit) {
        addTargetWithHandler { _ ->
            action()
            MPRemoteCommandHandlerStatusSuccess
        }
    }

    private companion object {
        const val LENGTH_CHECK_MILLIS = 250L
        const val MILLIS_PER_SECOND = 1000.0
    }
}
