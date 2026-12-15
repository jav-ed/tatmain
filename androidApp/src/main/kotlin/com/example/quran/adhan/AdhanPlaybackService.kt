package com.example.quran.adhan

import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import com.example.quran.QuranApplication
import com.example.quran.call.CallNotifications
import com.example.quran.call.readCallNotice
import com.example.quran.call.writeCallNotice
import com.example.quran.core.prayer.adhan.AdhanPlayback
import com.example.quran.core.prayer.adhan.AdhanProgress
import com.example.quran.core.prayer.adhan.AdhanVoices
import com.example.quran.core.prayer.call.CallNotice
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** Exact-alarm/user-started media playback; never downloads, restarts a killed call or substitutes another recording. */
class AdhanPlaybackService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var work: Job? = null
    private var player: MediaPlayer? = null
    private var source: ByteAudio? = null
    private var focus: AdhanFocus? = null
    private var playingVoice: String? = null
    // Where the recording the reader hears begins (its reviewed opening), and the job that tells the screen where it is while a preview plays.
    private var openingMs = 0
    private var ticker: Job? = null
    private var token = -1L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "stop") {
            if (intent.getLongExtra("token", -2) == token) stopCurrent(startId)
            else if (player == null && work == null) stopSelfResult(startId)
            return START_NOT_STICKY
        }
        if (intent != null && intent.action in PREVIEW_COMMANDS) {
            control(intent, startId)
            return START_NOT_STICKY
        }
        checkNotNull(intent) { "Adhan service must have an explicit request; sticky restarts are not supported" }
        val notice = readCallNotice(JSONObject(checkNotNull(intent.getStringExtra("notice")) { "Adhan playback intent has no notice" }))
        val preview = intent.getBooleanExtra("preview", false)
        val requestedToken = intent.getLongExtra("token", -1)
        if (requestedToken != AdhanStatus.generation) {
            if (player == null && work == null) stopSelfResult(startId)
            return START_NOT_STICKY
        }
        cleanup()
        token = requestedToken
        // The foreground deadline also covers validation. No sound starts until the exact installed bytes are proved.
        try {
            startForeground(ADHAN_NOTICE_ID, adhanNotification(this, notice, token, "Preparing the recording · Stop is available"))
        } catch (problem: RuntimeException) {
            fail(notice, "The phone refused foreground adhan playback: ${problem.message ?: problem::class.simpleName}", startId, requestedToken)
            return START_NOT_STICKY
        }
        work = scope.launch {
            val voiceId = checkNotNull(notice.voiceId) { "Adhan request '${notice.id}' has no selected voice" }
            try {
                // A call at prayer time sounds while the phone is in a pocket or on a table, so its Stop must be reachable from the lock screen: it needs the notices. A preview is a press on
                // the open screen, whose own Stop button is right there, and Android asks no notice permission to run a foreground service (its notice then shows in the Task Manager only).
                if (!preview) check(CallNotifications(this@AdhanPlaybackService).adhanAllowed()) { "Allow Adhan playback notices in this app's phone settings so the Stop action stays available." }
                if (!preview) com.example.quran.core.prayer.adhan.requireTimelyAdhan(notice.utcSeconds, System.currentTimeMillis() / 1000)
                val voice = AdhanVoices.byId(voiceId)
                check(preview || voice.canChooseFor(checkNotNull(notice.prayer))) { "Adhan '$voiceId' is not verified for ${notice.prayer}" }
                val volume = if (preview) com.example.quran.core.prayer.adhan.AdhanVolume.Media else {
                    val current = (application as QuranApplication).settingsStore.call.load()
                    val prayer = checkNotNull(notice.prayer)
                    check(current.kindOf(prayer) == com.example.quran.core.prayer.call.CallKind.Adhan && current.voiceIds[prayer] == voiceId) {
                        "The sound choice for $prayer changed before delivery; the old adhan was not played."
                    }
                    current.volume
                }
                check(voice.pack.bytes in 1..8_000_000) { "Adhan '$voiceId' exceeds the bounded playback input: ${voice.pack.bytes} bytes" }
                val bytes = withContext(Dispatchers.IO) {
                    val store = (application as QuranApplication).downloads.store
                    check(store.isReady(voice.pack)) { "The recording for ${voice.name} is not installed. Download it again in Call to prayer." }
                    store.readVerified(voice.pack, voice.pack.files.single())
                }
                if (token != AdhanStatus.generation) { stopSelfResult(startId); return@launch }
                val audioFocus = AdhanFocus(this@AdhanPlaybackService, volume) {
                    if (token == requestedToken && AdhanStatus.generation == requestedToken) stopCurrent(startId)
                }
                focus = audioFocus
                check(audioFocus.acquire()) { "The phone did not give the adhan audio focus. Another call or app may be using sound." }
                source = ByteAudio(bytes)
                val media = MediaPlayer()
                player = media
                media.setAudioAttributes(audioFocus.attributes)
                media.setWakeMode(this@AdhanPlaybackService, PowerManager.PARTIAL_WAKE_LOCK)
                media.setDataSource(checkNotNull(source))
                fun startReady(ready: MediaPlayer) {
                    if (requestedToken != token || requestedToken != AdhanStatus.generation || ready !== player) return
                    try {
                        com.example.quran.core.prayer.adhan.requireAdhanStartPosition(voice.startMs, ready.currentPosition, ready.duration)
                        if (!preview) com.example.quran.core.prayer.adhan.requireTimelyAdhan(notice.utcSeconds, System.currentTimeMillis() / 1000)
                        Log.i("AdhanPlayback", "Starting $voiceId: reviewed=${voice.startMs}ms, reached=${ready.currentPosition}ms, duration=${ready.duration}ms")
                        ready.start()
                        playingVoice = voiceId
                        openingMs = voice.startMs
                        AdhanStatus.state.value = AdhanPlayback.Playing(voiceId, notice.prayer)
                        if (preview) {
                            // From here on a seek only moves the place; the screen is told where it landed, also while the preview waits.
                            ready.setOnSeekCompleteListener { publishProgress(it) }
                            ticker = scope.launch { while (true) { publishProgress(ready); delay(PROGRESS_MILLIS) } }
                        }
                        NotificationManagerCompat.from(this@AdhanPlaybackService).notify(ADHAN_NOTICE_ID,
                            adhanNotification(this@AdhanPlaybackService, notice, token, "${voice.name} · ${notice.text}"))
                    } catch (problem: Exception) {
                        fail(notice, "Adhan '$voiceId' could not start playback: ${problem.message ?: problem::class.simpleName}", startId, requestedToken)
                    }
                }
                media.setOnSeekCompleteListener { startReady(it) }
                media.setOnPreparedListener {
                    if (requestedToken != token || requestedToken != AdhanStatus.generation || it !== player) return@setOnPreparedListener
                    try {
                        check(voice.startMs < it.duration) { "Adhan '$voiceId' start ${voice.startMs}ms is outside its ${it.duration}ms duration" }
                        if (voice.startMs == 0) startReady(it)
                        // Seek while prepared, before any sound. API 24/25 use their only seek API; both paths must pass the same position check.
                        else if (Build.VERSION.SDK_INT >= 26) it.seekTo(voice.startMs.toLong(), MediaPlayer.SEEK_CLOSEST)
                        else it.seekTo(voice.startMs)
                    } catch (problem: Exception) {
                        fail(notice, "Adhan '$voiceId' could not reach its reviewed opening: ${problem.message ?: problem::class.simpleName}", startId, requestedToken)
                    }
                }
                media.setOnCompletionListener { if (requestedToken == token) stopCurrent(startId) }
                media.setOnErrorListener { _, what, extra -> fail(notice, "The phone could not decode adhan '$voiceId' (player=$what, detail=$extra). Download it again or choose another voice.", startId, requestedToken); true }
                media.prepareAsync()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (problem: Exception) {
                fail(notice, "Adhan '$voiceId' could not play: ${problem.message ?: problem::class.simpleName}", startId, requestedToken)
            }
        }
        return START_NOT_STICKY
    }

    private fun publishProgress(media: MediaPlayer) {
        val length = media.duration - openingMs
        AdhanStatus.progress.value = AdhanProgress((media.currentPosition - openingMs).coerceIn(0, length), length)
    }

    // The commands of the open screen over a preview: pause, go on, move to a place. A press for a recording that is gone is dropped.
    private fun control(intent: Intent, startId: Int) {
        val media = player
        val voiceId = playingVoice
        if (intent.getLongExtra("token", -2) != token || media == null || voiceId == null) {
            if (player == null && work == null) stopSelfResult(startId)
            return
        }
        when (intent.action) {
            "pause" -> if (media.isPlaying) {
                media.pause()
                AdhanStatus.state.value = AdhanPlayback.Paused(voiceId)
            }
            "resume" -> if (AdhanStatus.state.value is AdhanPlayback.Paused) {
                media.start()
                AdhanStatus.state.value = AdhanPlayback.Playing(voiceId)
            }
            "seek" -> {
                val position = intent.getIntExtra("position", -1)
                val length = media.duration - openingMs
                check(position in 0..length) { "Adhan '$voiceId' cannot move to ${position}ms of its ${length}ms" }
                if (Build.VERSION.SDK_INT >= 26) media.seekTo((openingMs + position).toLong(), MediaPlayer.SEEK_CLOSEST) else media.seekTo(openingMs + position)
            }
        }
    }

    private fun fail(notice: CallNotice, reason: String, startId: Int, requestedToken: Long) {
        if (requestedToken != token || token != AdhanStatus.generation) return
        Log.e("AdhanPlayback", reason)
        AdhanStatus.state.value = AdhanPlayback.Failed(checkNotNull(notice.voiceId), reason)
        CallNotifications(this).show(notice.copy(id = "adhan-failed-${notice.id}", title = "Adhan could not play", text = reason, voiceId = null))
        cleanup()
        stopSelfResult(startId)
    }

    private fun stopCurrent(startId: Int) {
        if (token != AdhanStatus.generation) return
        AdhanStatus.generation++
        cleanup()
        AdhanStatus.state.value = AdhanPlayback.Idle
        stopSelfResult(startId)
    }

    private fun cleanup() {
        val previousWork = work
        work = null
        previousWork?.cancel()
        ticker?.cancel()
        ticker = null
        AdhanStatus.progress.value = null
        val previousPlayer = player
        player = null
        val voiceId = playingVoice
        playingVoice = null
        if (previousPlayer != null && voiceId != null && AdhanStatus.state.value !is AdhanPlayback.Failed && Log.isLoggable("AdhanPlayback", Log.DEBUG)) {
            Log.d("AdhanPlayback", "Releasing $voiceId: position=${previousPlayer.currentPosition}ms, playing=${previousPlayer.isPlaying}")
        }
        previousPlayer?.release()
        source?.close()
        source = null
        val previousFocus = focus
        focus = null
        previousFocus?.release()
    }

    override fun onDestroy() {
        cleanup()
        scope.cancel()
        if (token == AdhanStatus.generation && AdhanStatus.state.value !is AdhanPlayback.Failed) AdhanStatus.state.value = AdhanPlayback.Idle
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    companion object {
        private val PREVIEW_COMMANDS = setOf("pause", "resume", "seek")
        // Four times a second moves the thumb of the seek bar smoothly and costs the phone next to nothing.
        private const val PROGRESS_MILLIS = 250L

        fun begin(context: Context, notice: CallNotice, preview: Boolean = false) {
            require(preview == (notice.id == "preview")) { "Adhan preview flag does not match request '${notice.id}'" }
            val voice = checkNotNull(notice.voiceId) { "Cannot start an adhan without a voice: ${notice.id}" }
            val generation = ++AdhanStatus.generation
            require(preview == (notice.prayer == null)) { "Only a scheduled adhan may name a prayer: ${notice.id}" }
            AdhanStatus.state.value = AdhanPlayback.Loading(voice, notice.prayer)
            val intent = Intent(context, AdhanPlaybackService::class.java).putExtra("notice", writeCallNotice(notice).toString())
                .putExtra("preview", preview).putExtra("token", generation)
            try {
                if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(intent) else context.startService(intent)
            } catch (problem: RuntimeException) {
                val reason = "The phone refused to start adhan '$voice': ${problem.message}"
                Log.e("AdhanPlayback", reason, problem)
                AdhanStatus.state.value = AdhanPlayback.Failed(voice, reason)
                CallNotifications(context).show(notice.copy(id = "adhan-start-failed-${notice.id}", title = "Adhan could not start", text = reason, voiceId = null))
            }
        }
    }
}
