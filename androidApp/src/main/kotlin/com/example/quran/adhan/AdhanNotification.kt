package com.example.quran.adhan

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

internal fun adhanNotification(context: Context, notice: CallNotice, token: Long, detail: String): Notification {
    // A hearing returns to its existing controls. A scheduled call resolves against live playback on arrival.
    val open = Intent(context, MainActivity::class.java).apply {
        if (notice.prayer != null) setAction(OPEN_NOTICE_ACTION).putExtra(START_ROUTE_EXTRA, "prayer")
    }
    val stop = Intent(context, AdhanPlaybackService::class.java).setAction("stop").putExtra("token", token)
    return NotificationCompat.Builder(context, CallNotifications.ADHAN_CHANNEL)
        .setSmallIcon(R.drawable.ic_notice).setContentTitle(notice.title).setContentText(detail)
        .setCategory(NotificationCompat.CATEGORY_ALARM).setPriority(NotificationCompat.PRIORITY_HIGH)
        .setOngoing(true).setOnlyAlertOnce(true).setSilent(true)
        .setContentIntent(PendingIntent.getActivity(context, 4201, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
        .addAction(0, "Stop", PendingIntent.getService(context, token.toInt(), stop, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
        .build()
}
