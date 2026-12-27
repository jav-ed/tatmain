package com.example.quran.calendar.notices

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
import com.example.quran.core.calendar.notices.CalendarNotice
import com.example.quran.core.language.words.CalendarNoticesText

internal class CalendarNoticeNotifications(context: Context) {
    private val context = context.applicationContext
    private val manager = NotificationManagerCompat.from(this.context)

    init {
        manager.createNotificationChannel(NotificationChannelCompat.Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_LOW)
            .setName(CalendarNoticesText.channel).setDescription(CalendarNoticesText.channelLine)
            .setSound(null, null).setVibrationEnabled(false).build())
    }

    fun allowed() = manager.areNotificationsEnabled() && manager.getNotificationChannelCompat(CHANNEL)?.importance != NotificationManagerCompat.IMPORTANCE_NONE

    @android.annotation.SuppressLint("MissingPermission")
    fun show(notice: CalendarNotice, sample: Boolean = false) {
        check(allowed()) { "The phone or Calendar notices channel does not allow a calendar notification" }
        val intent = Intent(context, MainActivity::class.java).setAction(OPEN_NOTICE_ACTION).putExtra(START_ROUTE_EXTRA, "calendar").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        // A request code separate from prayer's makes their PendingIntents independent without adding an external reader link.
        val open = PendingIntent.getActivity(context, OPEN_CALENDAR_REQUEST, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val built = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notice)
            .setContentTitle(if (sample) CalendarNoticesText.preview else notice.title)
            .setContentText(notice.text).setStyle(NotificationCompat.BigTextStyle().bigText(notice.text))
            .setCategory(NotificationCompat.CATEGORY_REMINDER).setPriority(NotificationCompat.PRIORITY_LOW)
            .setTimeoutAfter(if (sample) 60_000 else (notice.expiresUtcSeconds * 1000 - System.currentTimeMillis()).coerceAtLeast(1))
            .setSilent(true).setAutoCancel(true).setContentIntent(open).build()
        manager.notify(if (sample) "calendar-preview" else notice.id, 0, built)
    }

    private companion object {
        const val CHANNEL = "calendar_notices_v1"
        const val OPEN_CALENDAR_REQUEST = 4101
    }
}
