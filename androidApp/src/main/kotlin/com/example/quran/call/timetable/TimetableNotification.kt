package com.example.quran.call.timetable

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import com.example.quran.R
import com.example.quran.call.CallNotifications
import com.example.quran.call.countdown.CountdownNotification
import com.example.quran.core.language.words.PrayerCallTimetableText
import com.example.quran.core.language.words.SharedPagesText

internal enum class TimetableIssue { Notifications, Channel }

internal class TimetableNotification(private val context: Context) {
    private val manager = checkNotNull(context.getSystemService(NotificationManager::class.java))
    val drawing = TimetableDrawing(context)
    private val open by lazy { CallNotifications(context).opensPrayerTimes() }

    fun issue(): TimetableIssue? {
        if (!manager.areNotificationsEnabled()) return TimetableIssue.Notifications
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = manager.getNotificationChannel(CHANNEL)
            if (channel == null) {
                manager.createNotificationChannel(NotificationChannel(CHANNEL, PrayerCallTimetableText.title, NotificationManager.IMPORTANCE_LOW).apply {
                    description = PrayerCallTimetableText.channelLine
                    setSound(null, null)
                    enableVibration(false)
                    setShowBadge(false)
                })
            } else if (channel.importance == NotificationManager.IMPORTANCE_NONE) return TimetableIssue.Channel
        }
        return null
    }

    fun countdownVisible() = Build.VERSION.SDK_INT >= 36 &&
        manager.activeNotifications.any { it.tag == CountdownNotification.CHANNEL }

    private data class Face(val plan: TimetablePlan, val panorama: Bitmap?, val config: Configuration)
    private var rendered: Face? = null

    fun clear() {
        rendered = null
        manager.cancel(CHANNEL, ID)
    }

    @android.annotation.SuppressLint("MissingPermission")
    fun show(plan: TimetablePlan, panorama: Bitmap? = null) {
        // An unchanged timetable should not redraw four bitmaps or reorder the shade on resume.
        val face = Face(plan, panorama, Configuration(Resources.getSystem().configuration))
        if (rendered == face && manager.activeNotifications.any { it.tag == CHANNEL && it.id == ID }) return
        manager.notify(CHANNEL, ID, build(plan, panorama))
        rendered = face
    }

    internal fun build(plan: TimetablePlan, panorama: Bitmap? = null): Notification {
        // The shade follows the phone's theme even when the reader chose a different one in Tatmain.
        val config = Resources.getSystem().configuration
        val dark = config.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        fun face(expanded: Boolean) = RemoteViews(context.packageName, R.layout.prayer_timetable).apply {
            fun art(night: Boolean) = drawing.draw(plan, expanded, night, config.screenWidthDp, config.fontScale, panorama)
            if (Build.VERSION.SDK_INT >= 31) {
                // Let System UI choose the ink again when the device changes theme while Tatmain is asleep.
                fun icon(night: Boolean) = Icon.createWithBitmap(art(night).asShared())
                setIcon(R.id.timetable, "setImageIcon", icon(false), icon(true))
            } else setImageViewBitmap(R.id.timetable, art(dark))
            setContentDescription(R.id.timetable, if (expanded || plan.choices.design == TimetableDesign.AllSix) plan.spoken else plan.summary)
        }
        val hide = Intent(context, TimetableReceiver::class.java).setAction(DISMISS)
            .setData(Uri.fromParts(CHANNEL, plan.redrawAtUtcSeconds.toString(), null))
        return NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notice)
            .setContentTitle(SharedPagesText.prayerTimes).setContentText(plan.summary)
            .setSubText(plan.date)
            .setContentIntent(open)
            .setDeleteIntent(PendingIntent.getBroadcast(context, ID, hide, PendingIntent.FLAG_IMMUTABLE))
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(face(false)).setCustomBigContentView(face(true))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setShowWhen(false).setOnlyAlertOnce(true).setOngoing(true).setSilent(true).build()
    }

    companion object {
        const val CHANNEL = "prayer-timetable"
        const val DISMISS = "com.example.quran.timetable.DISMISS"
        const val ID = 4702
    }
}
