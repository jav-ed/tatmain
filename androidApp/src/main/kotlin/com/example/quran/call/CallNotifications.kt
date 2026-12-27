package com.example.quran.call

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.quran.MainActivity
import com.example.quran.R
import com.example.quran.START_ROUTE_EXTRA
import com.example.quran.OPEN_NOTICE_ACTION
import com.example.quran.core.language.words.PrayerCallNoticesText
import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.prayer.call.CallNotice

/**
 * Quiet prayer/reminder notices and the independent adhan playback channel. The service owns audio; all channels are silent to avoid a second sound.
 * Only the reader can change an existing channel's importance in the phone's settings.
 */
class CallNotifications(context: Context) {
    private val context = context.applicationContext
    private val manager = NotificationManagerCompat.from(this.context)

    init {
        // Idempotent: the phone keeps the channel it already has, so this is safe at every start and in a receiver that runs in a fresh process.
        manager.createNotificationChannel(channel(CALL_CHANNEL, NotificationManagerCompat.IMPORTANCE_HIGH, SharedPagesText.callToPrayer, PrayerCallNoticesText.callChannelLine))
        manager.createNotificationChannel(channel(REMINDER_CHANNEL, NotificationManagerCompat.IMPORTANCE_LOW, PrayerCallNoticesText.reminderChannel, PrayerCallNoticesText.reminderChannelLine))
        manager.createNotificationChannel(channel(ADHAN_CHANNEL, NotificationManagerCompat.IMPORTANCE_HIGH, PrayerCallNoticesText.playbackChannel, PrayerCallNoticesText.playbackChannelLine))
    }

    fun blockedCategory(): NotificationChannelCompat? {
        if (!manager.areNotificationsEnabled()) return null
        return listOf(CALL_CHANNEL, REMINDER_CHANNEL).mapNotNull { manager.getNotificationChannelCompat(it) }
            .firstOrNull { it.importance == NotificationManagerCompat.IMPORTANCE_NONE }
    }

    fun allowed(): Boolean = manager.areNotificationsEnabled() && blockedCategory() == null

    fun adhanAllowed(): Boolean = allowed() && manager.getNotificationChannelCompat(ADHAN_CHANNEL)?.importance != NotificationManagerCompat.IMPORTANCE_NONE

    internal fun permissions(alarms: CallAlarms) = com.example.quran.core.prayer.call.CallPermissions(
        noticesAllowed = allowed(), exactAlarmsAllowed = alarms.canSetExact(), adhanAllowed = adhanAllowed(),
        blockedCategory = blockedCategory()?.name?.toString(),
    )

    // Called by the receiver and by "Test now". When the reader has switched notices off since, the phone drops the notice, and the page says so the next time it is opened.
    @android.annotation.SuppressLint("MissingPermission")
    fun show(notice: CallNotice) {
        val channel = if (notice.reminder) REMINDER_CHANNEL else CALL_CHANNEL
        val built = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notice)
            .setContentTitle(notice.title)
            .setContentText(notice.text)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(if (notice.reminder) NotificationCompat.PRIORITY_LOW else NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(opensPrayerTimes())
            .build()
        manager.notify(notice.id.hashCode(), built)
    }

    // A tap opens the prayer times with the main menu under them, the stack that the start route "prayer" makes.
    internal fun opensPrayerTimes(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).setAction(OPEN_NOTICE_ACTION).putExtra(START_ROUTE_EXTRA, "prayer").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    // The adhan service owns sound and volume; a notification never starts another sound or vibration.
    private fun channel(id: String, importance: Int, name: String, description: String) = NotificationChannelCompat.Builder(id, importance)
        .setName(name)
        .setDescription(description)
        .setSound(null, null)
        .setVibrationEnabled(false)
        .build()

    companion object {
        const val ADHAN_CHANNEL = "adhan_playback"
        const val CALL_CHANNEL = "call_to_prayer"
        const val REMINDER_CHANNEL = "prayer_reminder"
    }
}
