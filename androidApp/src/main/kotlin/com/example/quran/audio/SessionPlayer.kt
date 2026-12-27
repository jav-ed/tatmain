package com.example.quran.audio

import android.os.Handler
import androidx.annotation.OptIn
import androidx.media3.common.FlagSet
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.example.quran.audio.panel.PanelPicture
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.language.words.SharedPlacesText
import java.util.concurrent.CopyOnWriteArraySet

/**
 * The player as the media session shows it to the notification, the lock screen and the headset. Four things differ
 * from the plain player:
 *
 * - Next and Previous use the controller's ayah/span boundaries, just like the app buttons. A native queue item may be
 *   a whole recording, a continuous range or one repeated ayah slice, so a file step is not necessarily an ayah step.
 * - Stop pauses through the controller, so the place is kept.
 * - The cover picture inside a file is not shown. Some sources put their own logo into every mp3, and the notification
 *   would show it as if it were ours. The scene of the Home and the reciter are shown instead ([PanelPicture]).
 * - A recording of a whole surah names the ayah that sounds in its title, as the files of one ayah each already do.
 */
// ForwardingPlayer and its command methods are still marked unstable in Media3. The class is the one place that overrides them.
@OptIn(UnstableApi::class)
class SessionPlayer(player: Player, private val controller: PlaybackController) : ForwardingPlayer(player) {
    // The session's own listeners, so the title and the picture can be announced when they change: the native player knows neither.
    private val listeners = CopyOnWriteArraySet<Player.Listener>()
    private val handler = Handler(player.applicationLooper)
    private var picture: ByteArray? = null
    private var titled: String? = null

    // A whole recording has no event when the next ayah begins, so its title is checked twice a second while it plays, and only then.
    private val follow = object : Runnable {
        override fun run() {
            if (continuousTitle() != titled) announce()
            if (isPlaying) handler.postDelayed(this, FOLLOW_MILLIS)
        }
    }

    private val playingFollower = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            handler.removeCallbacks(follow)
            if (isPlaying) handler.post(follow)
        }
    }

    init {
        player.addListener(playingFollower)
        if (player.isPlaying) handler.post(follow)
    }

    /** Ends the following. The native player belongs to the process and outlives the session, so it must not keep this one. Not [release]: that would free the native player itself. */
    fun stopFollowing() {
        wrappedPlayer.removeListener(playingFollower)
        handler.removeCallbacks(follow)
        listeners.clear()
    }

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

    // A Stop from a headset, a car or a watch stopped the native player behind the controller's back: the sound ended while the app still
    // showed it playing and moved on through the ayat (seen on the phone, 2026-12-19). It pauses through the controller instead, so the
    // reader's place is kept and every screen agrees.
    override fun stop() = controller.pause()

    /** Shows [bytes] (a JPEG, see [PanelPicture]) as the picture of the panel and the lock screen; null shows none. */
    fun showPicture(bytes: ByteArray?) {
        if (bytes.contentEquals(picture)) return
        picture = bytes
        announce()
    }

    override fun getMediaMetadata(): MediaMetadata {
        val metadata = super.getMediaMetadata().buildUpon().setArtworkData(picture, picture?.let { MediaMetadata.PICTURE_TYPE_FRONT_COVER }).setArtworkUri(null)
        titled = continuousTitle()
        titled?.let(metadata::setTitle)
        return metadata.build()
    }

    // The same words as the title of a file of one ayah (PlaybackQueueBuilder). Null where the queue item's own title is right: files of one ayah,
    // a voice heard as a sample, and a surah that plays whole because its times could not be read.
    private fun continuousTitle(): String? {
        val state = playing() ?: return null
        if (state.queuedPerAyah || state.times == null || state.sample || !state.following) return null
        check(state.surahName.isNotBlank()) { "A followed recording of ${state.reciter.id} has no surah name for the media panel: ${state.ayah}" }
        return SharedPlacesText.surahAyah(state.surahName, state.ayah.ayah)
    }

    override fun addListener(listener: Player.Listener) {
        super.addListener(listener)
        listeners += listener
    }

    override fun removeListener(listener: Player.Listener) {
        super.removeListener(listener)
        listeners -= listener
    }

    private fun announce() {
        val metadata = mediaMetadata
        val events = Player.Events(FlagSet.Builder().add(Player.EVENT_MEDIA_METADATA_CHANGED).build())
        listeners.forEach {
            it.onMediaMetadataChanged(metadata)
            it.onEvents(this, events)
        }
    }

    private companion object {
        const val FOLLOW_MILLIS = 500L
    }
}
