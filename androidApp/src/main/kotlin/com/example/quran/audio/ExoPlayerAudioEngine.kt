package com.example.quran.audio

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.LoadEventInfo
import androidx.media3.exoplayer.source.MediaLoadData
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import com.example.quran.core.audio.engine.AudioEngine
import com.example.quran.core.audio.engine.AudioItem
import com.example.quran.core.audio.loudness.VoiceLoudness
import com.example.quran.audio.loudness.LevelingProcessor
import java.io.File
import java.io.IOException
import com.example.quran.audio.streaming.isNotAtSource
import com.example.quran.audio.streaming.silentTurn
import com.example.quran.audio.streaming.streamWords
import com.example.quran.audio.streaming.ExplicitPlaybackRetry

/**
 * Plays the list of mp3 files with ExoPlayer, which also plays them gapless, one after the other. The player itself is
 * made by [createExoPlayer] and lives in the process, and the [PlaybackService] puts it behind a media session. That is
 * what keeps the recitation going with the screen off and the app closed, and lets the notification, the lock screen and
 * the headset buttons pause, skip and resume it. This class starts that service when something plays and ends it when
 * nothing is left to play.
 *
 * ExoPlayer wants to be called from one thread, the main thread here, so the first use is in the app, the widget or the service
 * (through QuranApplication) and every call comes from the screens or the session, which also run there.
 *
 * The second player of the process (a passage of a dua heard beside the recitation, see SecondPlayer) passes a null [serviceIntent]: it has no service, no notification and no lock-screen entry,
 * its sound lives with the page that asked for it, and the recitation keeps the one media session.
 */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class ExoPlayerAudioEngine(
    private val context: Context,
    private val player: ExoPlayer,
    private val loudness: VoiceLoudness,
    private val serviceIntent: Intent? = Intent(context, PlaybackService::class.java),
    private val keepService: () -> Boolean = { false },
) : AudioEngine {
    override var listener: AudioEngine.Listener? = null

    init {
        player.addListener(Reports())
        player.addAnalyticsListener(MissingAhead())
    }

    // The app is on screen or the widget has already started the foreground service. The service
    // is already there while it plays, and a paused recitation that was swiped away has none, so every start asks again.
    private fun startService() {
        serviceIntent?.let(context::startService)
    }

    private fun stopService() {
        if (!keepService()) serviceIntent?.let(context::stopService)
    }

    override fun play(items: List<AudioItem>, startIndex: Int, startMillis: Long, playWhenReady: Boolean) {
        require(startIndex in items.indices) { "Audio queue starts at $startIndex but has ${items.size} items" }
        items[startIndex].requirePosition(startMillis)
        trace { "queue items=${items.size} index=$startIndex sourceStart=$startMillis autoPlay=$playWhenReady" }
        startService()
        loudness.renew()
        // Local recordings do not need a Wi-Fi lock; only a queue that may use provider transport requests one.
        player.setWakeMode(if (items.any { it.stream != null }) C.WAKE_MODE_NETWORK else C.WAKE_MODE_LOCAL)
        pass = 1
        silenced.clear()
        player.playWhenReady = playWhenReady
        player.setMediaItems(items.map(::mediaItemOf), startIndex, startMillis - items[startIndex].startMillis)
        player.prepare()
    }

    override fun pause() = player.pause()

    override fun resume() {
        startService()
        player.play()
    }

    override fun skipTo(index: Int, play: Boolean) {
        startService()
        player.seekTo(index, 0L)
        if (play) player.play()
    }

    override fun seekTo(millis: Long) {
        val item = checkNotNull(currentItem()) { "Cannot seek audio to $millis ms without a current item" }
        item.requirePosition(millis)
        trace { "seek source=$millis clip=${item.clip}" }
        player.seekTo(millis - item.startMillis)
    }

    override fun durationMillis(): Long? = player.duration.takeUnless { it == C.TIME_UNSET }

    override fun positionMillis(): Long = (currentItem()?.startMillis ?: 0L) + player.currentPosition

    // Each ayah file plays [repeatTimes] times: the player loops the current file while pass < repeatTimes, gaplessly, and the
    // pass is counted when it reports the loop. Only an ayah file or timed ayah slice is repeatable.
    private var repeatTimes = 1
    private var pass = 1

    override fun repeatEach(times: Int) {
        require(times > 0) { "Audio repeat count must be positive, got $times" }
        repeatTimes = times
        applyRepeat()
    }

    override fun setSpeed(speed: Float) = player.setPlaybackSpeed(speed)

    override fun setVolume(volume: Float) {
        player.volume = volume
    }

    private fun currentItem(): AudioItem? {
        val media = player.currentMediaItem ?: return null
        return checkNotNull(media.localConfiguration?.tag as? AudioItem) { "Audio media ${media.mediaId} has lost its source/clip contract" }
    }

    private fun applyRepeat() {
        player.repeatMode = if (repeatTimes > 1 && pass < repeatTimes && currentItem()?.repeatableAyah == true) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }

    // Explicitly enabled for device diagnostics; numbers and source file names only, never Quran text.
    private fun trace(message: () -> String) {
        if (Log.isLoggable(TRACE_TAG, Log.DEBUG)) Log.d(TRACE_TAG, message())
    }

    override fun stop() {
        player.stop()
        player.clearMediaItems()
        stopService()
    }

    // The title and the reciter are what the notification and the lock screen show.
    // Native clipping enforces the end with no UI timer. Engine seeks and positions remain in original-file milliseconds.
    private fun mediaItemOf(item: AudioItem): MediaItem {
        val metadata = MediaMetadata.Builder().setTitle(item.title).setArtist(item.subtitle).setAlbumTitle("Quran")
        val stream = item.stream
        val uri = if (stream == null) Uri.fromFile(File(item.file)) else Uri.parse(stream.url)
        val builder = MediaItem.Builder().setMediaId(item.file).setUri(uri).setMediaMetadata(metadata.build()).setTag(item)
        item.stream?.let { builder.setCustomCacheKey(it.cacheKey).setMimeType(it.mimeType) }
        item.clip?.let { clip -> builder.setClippingConfiguration(MediaItem.ClippingConfiguration.Builder().setStartPositionMs(clip.startMillis).setEndPositionMs(clip.endMillis ?: C.TIME_END_OF_SOURCE).build()) }
        return builder.build()
    }

    // The player's own events, turned into the engine's. Whether the sound is wanted (playWhenReady) is reported, not
    // whether it is coming out right now, so the button does not flicker while a file opens. The same events arrive when
    // the notification or a headset button pauses or skips, which is how the screens stay right.
    private inner class Reports : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            // A loop of the same file is not a new item: it only counts a pass, and the last pass is played without looping again.
            val looped = reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT
            pass = if (looped) pass + 1 else 1
            applyRepeat()
            trace { "item index=${player.currentMediaItemIndex} reason=$reason pass=$pass repeats=$repeatTimes file=${currentItem()?.file?.substringAfterLast('/')} clip=${currentItem()?.clip} sourcePosition=${positionMillis()}" }
            if (mediaItem != null && !looped) listener?.onItem(player.currentMediaItemIndex)
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            listener?.onPlayingChanged(playWhenReady)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            listener?.onBufferingChanged(playbackState == Player.STATE_BUFFERING)
            if (playbackState != Player.STATE_ENDED) return
            trace { "ended index=${player.currentMediaItemIndex} relativePosition=${player.currentPosition} duration=${player.duration} sourcePosition=${positionMillis()}" }
            listener?.onEnded()
            // The listener may have started the next recitation (the next surah, or this one again): then the player is no longer ended and keeps its service.
            if (player.playbackState != Player.STATE_ENDED) return
            // Nothing is left to play, so the notification and the service go.
            player.clearMediaItems()
            stopService()
        }

        override fun onPlayerError(error: PlaybackException) {
            Log.e(TRACE_TAG, "Native recitation playback failed", error)
            if (error.isNotAtSource() && (silence(player.currentMediaItemIndex) || player.currentMediaItemIndex + 1 in silenced)) return player.prepare()
            listener?.onFailure(player.currentMediaItemIndex, error.streamWords())
            stop()
        }
    }

    // The next file is fetched while the current one plays, so a file that is gone is known in time and is replaced before it is due.
    private inner class MissingAhead : AnalyticsListener {
        override fun onLoadError(eventTime: AnalyticsListener.EventTime, loadEventInfo: LoadEventInfo, mediaLoadData: MediaLoadData, error: IOException, wasCanceled: Boolean) {
            if (error.isNotAtSource() && eventTime.windowIndex > player.currentMediaItemIndex) silence(eventTime.windowIndex)
        }
    }

    private val silenced = mutableSetOf<Int>()

    /** Puts silence in the place of the item at [index] when the controller can go on without it. */
    private fun silence(index: Int): Boolean {
        if (index in silenced || listener?.onNotAtSource(index) != true) return false
        silenced += index
        player.replaceMediaItem(index, silentTurn(checkNotNull(player.getMediaItemAt(index).localConfiguration?.tag as? AudioItem) { "The missing item $index has lost its source contract" }))
        trace { "not at its source index=$index" }
        return true
    }

    private companion object {
        const val TRACE_TAG = "TatmainAudio"
    }
}

/**
 * The one player of the process. Recitation is speech: another app's notification pauses it instead of talking over it.
 * Every voice is brought to the same [loudness] on the way to the speaker.
 * Network wake mode also keeps Wi-Fi available during background streaming, using the existing WAKE_LOCK permission.
 */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
fun createExoPlayer(context: Context, streaming: DataSource.Factory, loudness: VoiceLoudness): ExoPlayer = ExoPlayer.Builder(context, LeveledSound(context, loudness))
    // A rejected cache/source must remain visible; only the reader's explicit retry may fetch it again.
    .setMediaSourceFactory(DefaultMediaSourceFactory(DefaultDataSource.Factory(context, streaming))
        .setLoadErrorHandlingPolicy(ExplicitPlaybackRetry))
    .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_SPEECH).build(), true)
    .setHandleAudioBecomingNoisy(true)
    .setWakeMode(C.WAKE_MODE_LOCAL)
    .build()

/** The usual parts of the player, with the sound path that levels each voice. */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
private class LeveledSound(context: Context, private val loudness: VoiceLoudness) : DefaultRenderersFactory(context) {
    override fun buildAudioSink(context: Context, enableFloatOutput: Boolean, enableAudioOutputPlaybackParams: Boolean): AudioSink =
        DefaultAudioSink.Builder(context).setAudioProcessors(arrayOf(LevelingProcessor(loudness))).build()
}
