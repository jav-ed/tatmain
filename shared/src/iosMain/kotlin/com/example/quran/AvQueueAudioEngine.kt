package com.example.quran

import com.example.quran.core.audio.engine.AudioEngine
import com.example.quran.core.audio.engine.AudioItem
import kotlinx.cinterop.ExperimentalForeignApi
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.AVAudioSessionInterruptionNotification
import platform.AVFAudio.AVAudioSessionInterruptionOptionKey
import platform.AVFAudio.AVAudioSessionInterruptionOptionShouldResume
import platform.AVFAudio.AVAudioSessionInterruptionTypeBegan
import platform.AVFAudio.AVAudioSessionInterruptionTypeEnded
import platform.AVFAudio.AVAudioSessionInterruptionTypeKey
import platform.AVFAudio.AVAudioSessionRouteChangeNotification
import platform.AVFAudio.AVAudioSessionRouteChangeReasonKey
import platform.AVFAudio.AVAudioSessionRouteChangeReasonOldDeviceUnavailable
import platform.AVFAudio.setActive
import platform.AVFoundation.AVPlayerItem
import platform.AVFoundation.AVPlayerItemDidPlayToEndTimeNotification
import platform.AVFoundation.AVQueuePlayer
import platform.AVFoundation.addPeriodicTimeObserverForInterval
import platform.AVFoundation.currentTime
import platform.AVFoundation.duration
import platform.AVFoundation.forwardPlaybackEndTime
import platform.AVFoundation.pause
import platform.AVFoundation.play
import platform.AVFoundation.rate
import platform.AVFoundation.seekToTime
import platform.AVFoundation.volume
import platform.CoreMedia.CMTimeGetSeconds
import platform.CoreMedia.CMTimeMakeWithSeconds
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSNumber
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSURL

/**
 * Plays unchanged mp3 files with AVQueuePlayer. It builds, but has not played on an iPhone yet: its native end notifications and seeks are still to be checked there
 * (Project_Manag/Live_Working/open_Issues.md).
 *
 * AVQueuePlayer cannot jump inside its queue. One current item is prepared at a time, and native item-end notifications
 * advance or repeat it. A clipped item ends through forwardPlaybackEndTime, including with the screen off; the periodic
 * observer reports state only and never decides a playback boundary. Every public position is in source-file milliseconds.
 */
@OptIn(ExperimentalForeignApi::class)
class AvQueueAudioEngine : AudioEngine {
    override var listener: AudioEngine.Listener? = null

    private val player = AVQueuePlayer()
    private val notifications = NSNotificationCenter.defaultCenter
    private var items: List<AudioItem> = emptyList()
    private var index = 0
    private var activeItem: AVPlayerItem? = null
    private var endObserver: Any? = null
    private var generation = 0
    private var wanted = false
    private var interrupted = false
    private var seeking = false
    private var seekGeneration = 0
    private var seekPosition = 0L
    private var lastReportedPlaying = false
    private var repeatTimes = 1
    private var pass = 1
    private var speed = 1f

    init {
        // Recitation goes on with the silent switch on and uses a playback session for the system.
        AVAudioSession.sharedInstance().setCategory(AVAudioSessionCategoryPlayback, error = null)
        // iOS pauses the player by itself for a call or when the headphones are pulled out. The app has to say the same, or it would show a recitation that nobody hears.
        whenever(AVAudioSessionInterruptionNotification) { about ->
            when ((about[AVAudioSessionInterruptionTypeKey] as NSNumber).unsignedIntegerValue) {
                AVAudioSessionInterruptionTypeBegan -> if (wanted) { interrupted = true; pause() }
                AVAudioSessionInterruptionTypeEnded -> {
                    val options = (about[AVAudioSessionInterruptionOptionKey] as? NSNumber)?.unsignedIntegerValue ?: 0uL
                    val goesOn = interrupted && options and AVAudioSessionInterruptionOptionShouldResume != 0uL
                    interrupted = false
                    if (goesOn && items.isNotEmpty()) resume()
                }
            }
        }
        whenever(AVAudioSessionRouteChangeNotification) { about ->
            val reason = (about[AVAudioSessionRouteChangeReasonKey] as NSNumber).unsignedIntegerValue
            if (reason == AVAudioSessionRouteChangeReasonOldDeviceUnavailable && wanted) pause()
        }
        player.addPeriodicTimeObserverForInterval(CMTimeMakeWithSeconds(POLL_SECONDS, TIMESCALE), queue = null) { _ -> report() }
    }

    override fun play(items: List<AudioItem>, startIndex: Int, startMillis: Long, playWhenReady: Boolean) {
        require(startIndex in items.indices) { "Audio queue starts at $startIndex but has ${items.size} items" }
        items[startIndex].requirePosition(startMillis)
        this.items = items
        wanted = playWhenReady
        pass = 1
        queueItem(startIndex, startMillis)
    }

    override fun pause() {
        wanted = false
        player.pause()
        report()
    }

    override fun resume() {
        wanted = true
        if (!seeking) playAtSpeed()
        report()
    }

    override fun skipTo(index: Int, play: Boolean) {
        require(index in items.indices) { "Audio skip $index is outside ${items.size} items" }
        wanted = play
        pass = 1
        queueItem(index, items[index].startMillis)
    }

    override fun seekTo(millis: Long) {
        check(items.isNotEmpty()) { "Cannot seek audio to $millis ms without a queue" }
        items[index].requirePosition(millis)
        seek(millis, generation)
    }

    override fun repeatEach(times: Int) {
        require(times > 0) { "Audio repeat count must be positive, got $times" }
        repeatTimes = times
    }

    override fun setSpeed(speed: Float) {
        this.speed = speed
        // AVPlayer's rate is both its speed and its play button: a paused or pending seek must stay paused.
        if (wanted && !seeking && player.rate > 0f) player.rate = speed
    }

    override fun setVolume(volume: Float) {
        player.volume = volume
    }

    private fun whenever(name: String?, then: (about: Map<Any?, *>) -> Unit) {
        notifications.addObserverForName(name, `object` = null, queue = NSOperationQueue.mainQueue) { note ->
            then(checkNotNull(note?.userInfo) { "iOS sent $name without saying what happened" })
        }
    }

    private fun playAtSpeed() {
        // Asked for only when something is heard: it silences the music of other apps.
        AVAudioSession.sharedInstance().setActive(true, error = null)
        player.play()
        player.rate = speed
    }

    override fun durationMillis(): Long? {
        val item = activeItem ?: return null
        val seconds = CMTimeGetSeconds(item.duration)
        // AVPlayer reports an indefinite time while it prepares the item.
        return if (seconds.isFinite()) (seconds * MILLIS_PER_SECOND).toLong() else null
    }

    override fun positionMillis(): Long {
        if (items.isEmpty()) return 0L
        if (seeking) return seekPosition
        val seconds = CMTimeGetSeconds(player.currentTime())
        check(seconds.isFinite() && seconds >= 0) { "AVPlayer returned an invalid source time $seconds for item $index" }
        return (seconds * MILLIS_PER_SECOND).toLong()
    }

    override fun stop() {
        generation++
        wanted = false
        seeking = false
        clearObserver()
        player.pause()
        player.removeAllItems()
        items = emptyList()
        activeItem = null
    }

    private fun clearObserver() {
        endObserver?.let { notifications.removeObserver(it) }
        endObserver = null
    }

    private fun queueItem(next: Int, from: Long) {
        val mine = ++generation
        clearObserver()
        player.pause()
        player.removeAllItems()
        index = next
        val source = items[next]
        val item = AVPlayerItem(uRL = NSURL.fileURLWithPath(source.file))
        source.clip?.endMillis?.let { item.forwardPlaybackEndTime = CMTimeMakeWithSeconds(it / MILLIS_PER_SECOND, TIMESCALE) }
        activeItem = item
        player.insertItem(item, afterItem = null)
        endObserver = notifications.addObserverForName(
            AVPlayerItemDidPlayToEndTimeNotification, `object` = item, queue = NSOperationQueue.mainQueue,
        ) { _ -> if (generation == mine && activeItem === item) ended() }
        listener?.onItem(next)
        // An exact seek completes before playback starts, so no word before the selected ayah leaks out.
        seek(from, mine)
    }

    private fun seek(millis: Long, mine: Int) {
        val seekMine = ++seekGeneration
        seeking = true
        seekPosition = millis
        player.pause()
        val zero = CMTimeMakeWithSeconds(0.0, TIMESCALE)
        player.seekToTime(CMTimeMakeWithSeconds(millis / MILLIS_PER_SECOND, TIMESCALE), toleranceBefore = zero, toleranceAfter = zero) { finished ->
            if (mine != generation || seekMine != seekGeneration) return@seekToTime
            seeking = false
            if (!finished) {
                failed("AVPlayer did not complete the requested seek to $millis ms")
                return@seekToTime
            }
            if (wanted) playAtSpeed()
            report()
        }
    }

    private fun ended() {
        val source = items[index]
        if (source.repeatableAyah && pass < repeatTimes) {
            pass++
            queueItem(index, source.startMillis)
            return
        }
        if (index < items.lastIndex) {
            pass = 1
            queueItem(index + 1, items[index + 1].startMillis)
            return
        }
        clearObserver()
        items = emptyList()
        activeItem = null
        wanted = false
        // The listener may start another span part or surah. Do not clear or pause its new item afterwards.
        listener?.onEnded()
    }

    private fun failed(reason: String) {
        val failedIndex = index
        stop()
        listener?.onFailure(failedIndex, reason)
    }

    private fun report() {
        if (items.isEmpty()) return
        activeItem?.error?.let { failed(it.localizedDescription); return }
        if (wanted != lastReportedPlaying) {
            lastReportedPlaying = wanted
            listener?.onPlayingChanged(wanted)
        }
    }

    private companion object {
        const val POLL_SECONDS = 0.25
        const val TIMESCALE = 1000
        const val MILLIS_PER_SECOND = 1000.0
    }
}
