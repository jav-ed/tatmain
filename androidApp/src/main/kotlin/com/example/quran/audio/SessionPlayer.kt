package com.example.quran.audio

import androidx.annotation.OptIn
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.PlayerState

/**
 * The player as the media session shows it to the notification, the lock screen and the headset. Two things differ
 * from the plain player:
 *
 * - Next and Previous use the controller's ayah/span boundaries, just like the app buttons. A native queue item may be
 *   a whole recording, a continuous range or one repeated ayah slice, so a file step is not necessarily an ayah step.
 * - The cover picture inside a file is not shown. Some sources put their own logo into every mp3, and the notification
 *   would show it as if it were ours.
 */
// ForwardingPlayer and its command methods are still marked unstable in Media3. The class is the one place that overrides them.
@OptIn(UnstableApi::class)
class SessionPlayer(player: Player, private val controller: PlaybackController) : ForwardingPlayer(player) {
    private fun playing(): PlayerState.Playing? {
        val state = controller.state.value as? PlayerState.Playing ?: return null
        val times = state.times
        if (state.queuedPerAyah || times == null) return state
        val sourceMillis = currentPosition + (wrappedPlayer.currentMediaItem?.clippingConfiguration?.startPositionMs ?: 0L)
        // At the exclusive end, Media3 may briefly expose the next start before delivering its ended callback.
        return state.copy(ayah = state.ayah.copy(ayah = times.ayahAt(sourceMillis).coerceIn(state.range)))
    }

    override fun getAvailableCommands(): Player.Commands {
        val commands = super.getAvailableCommands()
        if (playing()?.following != true) return commands
        return commands.buildUpon().addAll(Player.COMMAND_SEEK_TO_NEXT, Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM, Player.COMMAND_SEEK_TO_PREVIOUS, Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM).build()
    }

    override fun isCommandAvailable(command: Int): Boolean = availableCommands.contains(command)

    override fun hasNextMediaItem(): Boolean = playing()?.hasNext == true

    override fun hasPreviousMediaItem(): Boolean = playing()?.hasPrevious == true

    override fun seekToNext() = seekToNextMediaItem()

    override fun seekToNextMediaItem() {
        controller.skipToNext()
    }

    override fun seekToPrevious() = seekToPreviousMediaItem()

    override fun seekToPreviousMediaItem() {
        controller.skipToPrevious()
    }

    override fun getMediaMetadata(): MediaMetadata = super.getMediaMetadata().buildUpon().setArtworkData(null, null).setArtworkUri(null).build()

}
