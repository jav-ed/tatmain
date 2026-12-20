package com.example.quran.call

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.example.quran.core.prayer.call.CallNotice

/**
 * The system's alarms for the calls to prayer. Each call is its own alarm: the intent's address (`quran-call:<id>`) tells the alarms apart, so setting a call again replaces
 * it and never doubles it. It sets exact alarms that also fire in battery saving (`setExactAndAllowWhileIdle`) and never an inexact one in their place: when the phone does not
 * allow exact alarms, nothing is set and the page says why (Project_Manag/Docs/Azan/Adhan/notifications_And_Alarms.md).
 */
class CallAlarms(context: Context) {
    private val context = context.applicationContext
    private val manager = checkNotNull(this.context.getSystemService(AlarmManager::class.java)) { "This phone has no alarm service at all" }

    // Android 12 asks for exact alarms in its settings. Before that the permission in the manifest is enough.
    fun canSetExact(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()

    /** A visual refresh can wait for the screen to wake and never uses a call's idle wake-up quota. */
    internal fun scheduleRedraw(pending: PendingIntent, utcSeconds: Long?) {
        when {
            utcSeconds == null -> manager.cancel(pending)
            canSetExact() -> manager.setExact(AlarmManager.RTC, utcSeconds * MILLIS, pending)
            else -> manager.setWindow(AlarmManager.RTC, utcSeconds * MILLIS, INEXACT_WINDOW_MILLIS, pending)
        }
    }

    /** Sets the calls that are still to come. A moment that has passed is not set: a call is never played late, and the app says nothing about it afterwards. */
    fun arm(notices: List<CallNotice>, nowMillis: Long): List<CallNotice> {
        check(canSetExact()) { "The phone does not allow exact alarms, so no call can be set (the page asks the reader to allow them)" }
        val coming = notices.filter { it.utcSeconds * MILLIS > nowMillis }
        coming.forEach { armOnce(it.id, it.utcSeconds * MILLIS) }
        return coming
    }

    fun armOnce(id: String, dueMillis: Long) {
        manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, dueMillis, pendingIntent(id, PendingIntent.FLAG_UPDATE_CURRENT)!!)
    }

    /** Takes the alarms of these calls away. One that is not set is skipped: the intent is only looked up, never made. */
    fun cancel(notices: List<CallNotice>) {
        notices.forEach { cancelOne(it.id) }
    }

    fun cancelOne(id: String) {
        pendingIntent(id, PendingIntent.FLAG_NO_CREATE)?.let { manager.cancel(it); it.cancel() }
    }

    private fun pendingIntent(id: String, flag: Int): PendingIntent? {
        val intent = Intent(context, CallReceiver::class.java).setData(Uri.fromParts(SCHEME, id, null))
        return PendingIntent.getBroadcast(context, 0, intent, flag or PendingIntent.FLAG_IMMUTABLE)
    }

    companion object {
        const val SCHEME = "quran-call"
        private const val INEXACT_WINDOW_MILLIS = 60_000L
        private const val MILLIS = 1000L
    }
}
