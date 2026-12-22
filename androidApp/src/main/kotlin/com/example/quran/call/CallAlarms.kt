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

    /**
     * The next redraw of a widget or the timetable notice. It never wakes the phone, but it must come in Battery saver: Android holds a plain setExact or setWindow alarm there
     * until the mode ends or the app is opened, and the home screen keeps yesterday's date and a prayer that has passed (seen on a Samsung, 2026-12-22).
     * [redraw] is the broadcast that draws, [slot] keeps the alarms of one receiver apart. Setting it again, or null, replaces what was set before.
     */
    internal fun scheduleRedraw(redraw: Intent, slot: Int, utcSeconds: Long?) {
        val pending = broadcast(redraw, slot)
        // The action makes it a second alarm beside the first; no receiver of a redraw reads it.
        val inSaver = broadcast(Intent(redraw).setAction(IN_SAVER), slot)
        manager.cancel(pending)
        manager.cancel(inSaver)
        if (utcSeconds == null) return
        val millis = utcSeconds * MILLIS
        when {
            // Without exact alarms, two: the window comes within ten minutes but is held in Battery saver, the other comes there too but up to an hour late (Android delivers
            // it at the end of its leeway, measured 2026-12-22). The first to come draws, and that drawing replaces both. No call is set either, so there is no quota to protect.
            !canSetExact() -> {
                manager.setWindow(AlarmManager.RTC, millis, INEXACT_WINDOW_MILLIS, pending)
                manager.setAndAllowWhileIdle(AlarmManager.RTC, millis, inSaver)
            }
            redrawMayUseIdleSlot(utcSeconds, CallStore(context).load().map { it.utcSeconds }) ->
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC, millis, pending)
            // Android 11 and older beside a call: the call keeps the slot, and CallReceiver redraws when it comes.
            else -> manager.setExact(AlarmManager.RTC, millis, pending)
        }
    }

    /**
     * One small step of a picture that is still right, like the line of the day in the prayer times widget. It never wakes the phone and gives way to everything else: where an
     * idle alarm could cost a call its place (Android 11 and older, or no exact alarms) it is a plain one, which waits while Battery saver is on.
     */
    internal fun scheduleStep(step: Intent, slot: Int, utcSeconds: Long?) {
        val pending = broadcast(step, slot)
        manager.cancel(pending)
        if (utcSeconds == null) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && canSetExact()) manager.setExactAndAllowWhileIdle(AlarmManager.RTC, utcSeconds * MILLIS, pending)
        else manager.set(AlarmManager.RTC, utcSeconds * MILLIS, pending)
    }

    private fun broadcast(intent: Intent, slot: Int): PendingIntent =
        PendingIntent.getBroadcast(context, slot, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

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
        private const val IN_SAVER = "com.example.quran.REDRAW_IN_SAVER"
        private const val INEXACT_WINDOW_MILLIS = 60_000L
        private const val MILLIS = 1000L
    }
}

// Android can restrict idle alarms to one every nine minutes. Preserve the same margin as CallSettings.
internal fun mayUseIdleSlot(start: Long, calls: List<Long>): Boolean =
    calls.none { kotlin.math.abs(it - start) < 10 * 60L }

// Android 12 counts instead: 72 idle alarms an hour for an app with exact alarms (allow_while_idle_quota in `dumpsys alarm`). A redraw cannot hold a call back there, and
// must not wait for one: midnight can fall minutes after Isha.
internal fun redrawMayUseIdleSlot(due: Long, calls: List<Long>, sdk: Int = Build.VERSION.SDK_INT): Boolean =
    sdk >= Build.VERSION_CODES.S || mayUseIdleSlot(due, calls)
