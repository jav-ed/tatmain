package com.example.quran.audio

import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.quran.QuranApplication
import com.example.quran.R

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

    override fun onCreate() {
        super.onCreate()
        val app = application as QuranApplication
        val player = app.exoPlayer
        // A tap on the notification brings the app back as the launcher does: the task that is there, not a second one.
        val launch = checkNotNull(packageManager.getLaunchIntentForPackage(packageName)) { "The app has no launcher activity" }
        val openApp = PendingIntent.getActivity(this, 0, launch, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val mediaSession = MediaSession.Builder(this, SessionPlayer(player, app.player)).setSessionActivity(openApp).build()
        session = mediaSession
        // Nothing binds to this service, the engine only starts it, so no controller ever asks for the session. Adding it
        // here is what makes the service post the media notification and run in the foreground while the player plays.
        addSession(mediaSession)
        setMediaNotificationProvider(DefaultMediaNotificationProvider.Builder(this).setChannelName(R.string.player_channel_name).build())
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
        session?.release()
        session = null
        super.onDestroy()
    }
}
