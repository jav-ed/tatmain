package com.example.quran.audio

import android.app.PendingIntent
import android.app.NotificationManager
import android.app.NotificationChannel
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.quran.core.language.words.PlayerControlsText
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.quran.QuranApplication
import com.example.quran.R
import com.example.quran.audio.panel.PanelPicture
import com.example.quran.widget.player.PLAYER_COMMAND
import com.example.quran.core.audio.PlayerState
import com.example.quran.adhan.AdhanButtons
import com.example.quran.launcher.openTatmain
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Puts the process's player behind a media session. Android then shows the media notification with play or pause, previous
 * and next, shows the player on the lock screen, answers the headset buttons, and keeps the app's process alive as a
 * foreground service while the recitation plays, so it goes on with the screen off and after the app is closed.
 * [ExoPlayerAudioEngine] starts and stops this service, the player itself is made once in [QuranApplication]. The session shows
 * it through [SessionPlayer].
 */
// The notification provider of Media3 is still marked unstable. It is the supported way to name the channel, so the use is opted in here and nowhere else.
@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
    private var session: MediaSession? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var shown: SessionPlayer? = null

    override fun onCreate() {
        super.onCreate()
        val app = application as QuranApplication
        val player = app.exoPlayer
        // A tap on the notification brings the app back as the launcher does: the task that is there, not a second one.
        val launch = openTatmain(this)
        val openApp = PendingIntent.getActivity(this, 0, launch, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val shownPlayer = SessionPlayer(player, app.player)
        shown = shownPlayer
        val mediaSession = MediaSession.Builder(this, shownPlayer).setSessionActivity(openApp).setCallback(AdhanFirst).build()
        followPicture(app, shownPlayer)
        session = mediaSession
        // Nothing binds to this service, the engine only starts it, so no controller ever asks for the session. Adding it
        // here is what makes the service post the media notification and run in the foreground while the player plays.
        addSession(mediaSession)
        setMediaNotificationProvider(DefaultMediaNotificationProvider.Builder(this).setChannelName(R.string.player_channel_name).build())
    }

    // Widget taps target this private service directly, including when the app has no activity.
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action != PLAYER_COMMAND) return super.onStartCommand(intent, flags, startId)
        val app = application as QuranApplication
        if (Build.VERSION.SDK_INT >= 26) enterForeground()
        scope.launch {
            app.widgetPlayback.dispatch(intent)
            // Clearing the previous queue during timing preparation must not tear down the new service.
            val state = app.player.state.first { it !is PlayerState.Preparing }
            if (state !is PlayerState.Playing) stopSelfResult(startId)
            else if (!state.isPlaying) stopForeground(STOP_FOREGROUND_DETACH)
        }
        return START_NOT_STICKY
    }

    // Promote immediately, before the first network or metadata read. Media3 takes over the same notification.
    @androidx.annotation.RequiresApi(26)
    private fun enterForeground() {
        val manager = getSystemService(NotificationManager::class.java)
        val id = DefaultMediaNotificationProvider.DEFAULT_NOTIFICATION_ID
        val channel = DefaultMediaNotificationProvider.DEFAULT_CHANNEL_ID
        val current = manager.activeNotifications.firstOrNull { it.id == id }
        val notice = current?.notification ?: run {
            manager.createNotificationChannel(NotificationChannel(channel,
                getString(R.string.player_channel_name), NotificationManager.IMPORTANCE_LOW))
            NotificationCompat.Builder(this, channel).setSmallIcon(R.drawable.ic_notice)
                .setContentTitle(getString(R.string.player_channel_name))
                .setContentText(PlayerControlsText.preparing + "…").setOnlyAlertOnce(true)
                .setContentIntent(session?.sessionActivity).setSilent(true).build()
        }
        startForeground(id, notice)
    }

    // While an adhan sounds the headphone buttons are its own: a press here would start the recitation, which takes the sound and ends the
    // adhan. The adhan has a session of its own, but Android leaves alarm sound out when it picks the session for a press (AdhanButtons).
    private object AdhanFirst : MediaSession.Callback {
        override fun onMediaButtonEvent(session: MediaSession, controllerInfo: MediaSession.ControllerInfo, intent: Intent): Boolean =
            AdhanButtons.takeOver(intent)
    }

    // Another voice brings another photograph. Each surah and each start of the recitation asks too, so the light of the hour and a scene chosen meanwhile show; the picture is made again only when it changed.
    private fun followPicture(app: QuranApplication, shown: SessionPlayer) {
        val picture = PanelPicture(app)
        scope.launch {
            app.player.state.filterIsInstance<PlayerState.Playing>()
                .distinctUntilChanged { old, new -> old.reciter == new.reciter && old.heard.aloneVoice == new.heard.aloneVoice && old.ayah.surah == new.ayah.surah && old.isPlaying == new.isPlaying }
                .collectLatest { shown.showPicture(withContext(Dispatchers.IO) { picture.load(it.reciter.takeIf { _ -> it.heard.aloneVoice == null }) }) }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    // Swiping the app away must not stop a recitation that is playing, that is the point of this service. A paused one
    // has nothing to keep alive, so the service ends with the task.
    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = session?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) stopSelf()
    }

    // The session ends with the service. The player does not: it belongs to the process and the next recitation uses it again.
    override fun onDestroy() {
        scope.cancel()
        session?.release()
        session = null
        shown?.stopFollowing()
        shown = null
        super.onDestroy()
    }
}
