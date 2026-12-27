package com.example.quran.adhan

import com.example.quran.core.language.words.PrayerCallNoticesText
import com.example.quran.core.language.words.SharedActionsText
import com.example.quran.core.prayer.model.PrayerNames
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.quran.MainActivity
import com.example.quran.OPEN_NOTICE_ACTION
import com.example.quran.R
import com.example.quran.START_ROUTE_EXTRA
import com.example.quran.call.CallNotifications
import com.example.quran.core.prayer.call.CallNotice

internal const val ADHAN_NOTICE_ID = 4201
internal const val ADHAN_ALERT_ID = 4202
private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

/** The channel adds no sound. Only a confirmed scheduled start can ask Android for a banner or a full screen. */
internal fun adhanNotification(
    context: Context, notice: CallNotice, token: Long, detail: String?,
    scheduled: Boolean = false, showLocked: Boolean = false, opened: Boolean = false,
): Notification {
    val prayer = notice.prayer
    require(!scheduled || (prayer != null && notice.voiceId != null)) { "Scheduled display needs a prayer and recording for ${notice.id}" }
    val alert = scheduled && !opened && !AdhanStatus.foreground
    val locked = scheduled && showLocked
    val open = if (scheduled) {
        context.playerIntent(token, locked)
    } else Intent(context, MainActivity::class.java).apply {
        if (prayer != null) setAction(OPEN_NOTICE_ACTION).putExtra(START_ROUTE_EXTRA, "prayer")
    }
    val player = PendingIntent.getActivity(context, token.toInt(), open, FLAGS)
    val stop = Intent(context, AdhanPlaybackService::class.java).setAction("stop").putExtra("token", token)
    val title = if (scheduled) PrayerCallNoticesText.adhanOf(PrayerNames.title(checkNotNull(prayer))) else notice.title
    return NotificationCompat.Builder(context, CallNotifications.ADHAN_CHANNEL)
        .setSmallIcon(R.drawable.ic_notice).setContentTitle(title).setContentText(detail)
        .setCategory(NotificationCompat.CATEGORY_ALARM).setPriority(NotificationCompat.PRIORITY_HIGH)
        .setOngoing(true).setOnlyAlertOnce(true).setContentIntent(player)
        .apply {
            if (!alert) setSilent(true)
            if (scheduled) {
                setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
                setColor(0xFF42BBA7.toInt())
                addAction(0, PrayerCallNoticesText.openPlayer, player)
            }
            if (alert && locked) setFullScreenIntent(player, true)
        }
        .addAction(0, SharedActionsText.stop, PendingIntent.getService(context, token.toInt(), stop, FLAGS))
        .build()
}
