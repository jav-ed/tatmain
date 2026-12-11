package com.example.quran.calendar.notices

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.quran.core.calendar.notices.CalendarNotice
import com.example.quran.core.calendar.notices.CalendarNoticeOutlook
import com.example.quran.core.calendar.notices.DELIVERY_WINDOW_SECONDS
import com.example.quran.core.calendar.notices.calendarNoticePlan
import com.example.quran.core.calendar.notices.pendingCalendarNotices
import com.example.quran.core.settings.SettingsStore
import com.example.quran.core.time.JavaZonedClock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** One process-owned worker follows persisted choices; an activity or composition is never needed for renewal. */
class CalendarNoticeDelivery(context: Context, private val settings: SettingsStore) {
    private val context = context.applicationContext
    private val file = CalendarNoticeFile(this.context)
    private val notifications = CalendarNoticeNotifications(this.context)
    private val alarms = checkNotNull(this.context.getSystemService(AlarmManager::class.java)) { "This phone has no alarm service for calendar notices" }
    private val clock = JavaZonedClock()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val requests = Channel<CompletableDeferred<Unit>>(Channel.UNLIMITED)
    private val lock = Any()

    init {
        scope.launch {
            for (completion in requests) {
                try { rebuild(); completion.complete(Unit) }
                catch (failure: Exception) { completion.completeExceptionally(failure); throw failure }
            }
        }
        scope.launch { combine(settings.calendar.observe(), settings.calendarNotices.observe()) { _, _ -> Unit }.collect { refresh() } }
    }

    fun allowed() = notifications.allowed()

    fun refresh(): CompletableDeferred<Unit> = CompletableDeferred<Unit>().also {
        check(requests.trySend(it).isSuccess) { "The calendar notice worker is closed; cannot refresh scheduled dates" }
    }

    fun preview(notice: CalendarNotice) = notifications.show(notice, sample = true)

    private suspend fun rebuild() {
        val calendar = settings.calendar.load()
        val choices = settings.calendarNotices.load()
        val now = clock.nowUtcSeconds()
        val plan = calendarNoticePlan(calendar, choices, clock, now, includeDue = true)
        synchronized(lock) {
            val old = file.load()
            val notices = if (allowed() && plan is CalendarNoticeOutlook.Planned) pendingCalendarNotices(plan.notices, old, clock, now) else emptyList()
            old.filter { before -> notices.none { it.id == before.id } }.forEach { before ->
                pending(before.id, PendingIntent.FLAG_NO_CREATE)?.let { alarms.cancel(it); it.cancel() }
            }
            // Store first: a receiver always reads the current words/choice, including when an alarm is already in flight.
            file.save(notices)
            notices.filter { it.utcSeconds > now }.forEach {
                // Explicit approximate, non-wakeup calendar reminders. Exact prayer alarms and their idle quota stay untouched.
                alarms.setWindow(AlarmManager.RTC, it.utcSeconds * 1000, DELIVERY_WINDOW_SECONDS * 1000,
                    checkNotNull(pending(it.id, PendingIntent.FLAG_UPDATE_CURRENT)))
            }
        }
    }

    suspend fun deliver(id: String) {
        // A preference save can precede its queued rebuild. Check that saved intent again before posting.
        val calendar = settings.calendar.load()
        val choices = settings.calendarNotices.load()
        val plan = calendarNoticePlan(calendar, choices, clock, includeDue = true)
        synchronized(lock) {
            val all = file.load()
            val notice = all.singleOrNull { it.id == id } ?: return
            val current = (plan as? CalendarNoticeOutlook.Planned)?.notices?.singleOrNull { it.id == id }
            if (current == notice && allowed() && notice.mayDeliver(clock, clock.nowUtcSeconds())) notifications.show(notice)
            file.save(all - notice)
        }
    }

    private fun pending(id: String, flags: Int): PendingIntent? {
        val intent = Intent(context, CalendarNoticeReceiver::class.java).setData(Uri.fromParts(SCHEME, id, null))
        return PendingIntent.getBroadcast(context, 0, intent, flags or PendingIntent.FLAG_IMMUTABLE)
    }

    companion object { const val SCHEME = "quran-calendar" }
}
