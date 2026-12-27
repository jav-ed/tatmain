package com.example.quran.call.countdown

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import androidx.annotation.RequiresApi
import com.example.quran.R
import com.example.quran.call.CallAlarms
import com.example.quran.call.CallNotifications
import com.example.quran.core.language.words.PrayerCallCountdownText
import com.example.quran.core.language.words.SharedPagesText

internal enum class CountdownIssue { Notifications, Channel, Promotion, Alarms, Unsupported }

@RequiresApi(36)
internal class CountdownNotification(private val context: Context) {
    private val manager = checkNotNull(context.getSystemService(NotificationManager::class.java))
    private val alarms = CallAlarms(context)
    private val open by lazy { CallNotifications(context).opensPrayerTimes() }

    fun issue(window: PrayerWindow?, style: CountdownStyle): CountdownIssue? {
        val channel = manager.getNotificationChannel(CHANNEL) ?: createChannel()
        return when {
            !manager.areNotificationsEnabled() -> CountdownIssue.Notifications
            channel.importance <= NotificationManager.IMPORTANCE_MIN -> CountdownIssue.Channel
            !manager.canPostPromotedNotifications() -> CountdownIssue.Promotion
            !alarms.canSetExact() -> CountdownIssue.Alarms
            window != null && !build(window, style, window.start * 1000).hasPromotableCharacteristics() ->
                CountdownIssue.Unsupported
            else -> null
        }
    }

    private fun createChannel(): NotificationChannel =
        NotificationChannel(CHANNEL, PrayerCallCountdownText.title, NotificationManager.IMPORTANCE_LOW).apply {
            description = PrayerCallCountdownText.channelLine
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }.also(manager::createNotificationChannel)

    fun clear() = manager.cancel(CHANNEL, ID)

    fun show(window: PrayerWindow, style: CountdownStyle, nowMillis: Long): Boolean {
        val notification = build(window, style, nowMillis)
        // Early Android 16 builds require colorization, which newer Live Updates forbid.
        if (!notification.hasPromotableCharacteristics()) return false
        manager.notify(CHANNEL, ID, notification)
        return true
    }

    internal fun build(window: PrayerWindow, style: CountdownStyle, nowMillis: Long): Notification {
        val remaining = window.end * 1000 - nowMillis
        check(remaining in 1..window.duration * 1000L) { "Countdown ${window.id} is outside its window with $remaining ms left" }
        val unpin = PendingIntent.getBroadcast(context, ID, Intent(context, CountdownReceiver::class.java)
            .setAction(UNPIN).setData(Uri.fromParts(CHANNEL, window.id, null)), PendingIntent.FLAG_IMMUTABLE)
        val saving = checkNotNull(context.getSystemService(PowerManager::class.java)).isPowerSaveMode
        val seconds = style != CountdownStyle.Progress || remaining <= 60_000 || saving
        // One UI puts its chronometer directly against the last glyph of the title.
        val gap = if (seconds) "\u2002" else ""
        val builder = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_countdown)
            .setContentTitle(PrayerCallCountdownText.nameAt(window.name, window.time) + gap)
            .setContentIntent(open)
            .setDeleteIntent(unpin)
            .setColor(style.tint)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setWhen(window.end * 1000)
            .setShowWhen(seconds)
            .setTimeoutAfter(remaining)
            .addAction(Notification.Action.Builder(null, SharedPagesText.prayerTimes, open).build())
            .addAction(Notification.Action.Builder(null, PrayerCallCountdownText.unpin, unpin).build())
            // Android 16 uses the extras key. The platform builder method arrived in Android 17.
            .addExtras(Bundle().apply { putBoolean(Notification.EXTRA_REQUEST_PROMOTED_ONGOING, true) })

        builder.setUsesChronometer(seconds).setChronometerCountDown(seconds)
        when (style) {
            CountdownStyle.Timer -> builder.setContentTitle(PrayerCallCountdownText.countdownTo(window.name) + gap)
                .setContentText(PrayerCallCountdownText.at(window.time))
            CountdownStyle.PrayerTime -> {
                builder.setShortCriticalText(window.time.replace(" ", ""))
                window.following?.let { builder.setContentText(PrayerCallCountdownText.next(it)) }
            }
            CountdownStyle.Progress -> {
                val elapsed = window.duration - ((remaining + 999) / 1000).toInt()
                val track = Notification.ProgressStyle().setStyledByProgress(true)
                    .addProgressSegment(Notification.ProgressStyle.Segment(window.duration).setColor(style.tint))
                    .setProgress(elapsed)
                builder.setStyle(track)
                if (!seconds) {
                    val minutes = (remaining + 59_999) / 60_000
                    builder.setShortCriticalText(PrayerCallCountdownText.minutes(minutes)).setContentText(PrayerCallCountdownText.minutesLeft(minutes))
                }
            }
        }
        return builder.build()
    }

    companion object {
        const val CHANNEL = "live-prayer"
        const val UNPIN = "com.example.quran.countdown.UNPIN"
        private const val ID = 4701
    }
}
