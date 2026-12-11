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
        manager.createNotificationChannel(channel(CALL_CHANNEL, NotificationManagerCompat.IMPORTANCE_HIGH, "Call to prayer", "A notice at the time of each prayer you turned on."))
        manager.createNotificationChannel(channel(REMINDER_CHANNEL, NotificationManagerCompat.IMPORTANCE_LOW, "Reminder before the prayer", "A notice some minutes before a prayer, if you chose a reminder."))
        manager.createNotificationChannel(channel(ADHAN_CHANNEL, NotificationManagerCompat.IMPORTANCE_HIGH, "Adhan playback", "The selected adhan recording with a Stop action. Volume follows your app choice."))
    }

    /**
     * Whether the phone lets the calls show: notices are on for the app, and the reader did not switch off one of its two channels in the phone's settings (a call the phone
     * hides is no call, and the page then sends the reader to the phone's notice settings, where it is switched on again).
     */
    fun allowed(): Boolean {
        if (!manager.areNotificationsEnabled()) return false
        return listOf(CALL_CHANNEL, REMINDER_CHANNEL).none { manager.getNotificationChannelCompat(it)?.importance == NotificationManagerCompat.IMPORTANCE_NONE }
    }

    fun adhanAllowed(): Boolean = allowed() && manager.getNotificationChannelCompat(ADHAN_CHANNEL)?.importance != NotificationManagerCompat.IMPORTANCE_NONE

    // Called by the receiver and by "Show a notice now". When the reader has switched notices off since, the phone drops the notice, and the page says so the next time it is opened.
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
    private fun opensPrayerTimes(): PendingIntent {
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
