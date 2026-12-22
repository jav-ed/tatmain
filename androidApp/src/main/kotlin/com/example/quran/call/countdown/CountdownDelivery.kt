package com.example.quran.call.countdown

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import com.example.quran.call.CallStore
import com.example.quran.call.mayUseIdleSlot
import androidx.annotation.RequiresApi
import com.example.quran.QuranApplication
import com.example.quran.core.time.deviceZonedClock
import com.example.quran.core.time.dayAt
import com.example.quran.core.time.midnightAfter
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal data class CountdownState(
    val choices: CountdownChoices, val next: PrayerWindow?, val missingPlace: Boolean,
    val issue: CountdownIssue?, val active: Boolean,
)

/** One process owner serializes the settings screen, alarm delivery and notification actions. */
@RequiresApi(36)
internal class CountdownDelivery(private val app: QuranApplication) {
    private val store = CountdownStore(app)
    private val notices = CountdownNotification(app)
    private val alarms = checkNotNull(app.getSystemService(AlarmManager::class.java))
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private val current = MutableStateFlow<CountdownState?>(null)
    val state = current.asStateFlow()

    private var tick: Job? = null
    private fun alarm(slot: Int = 0) = PendingIntent.getBroadcast(app, slot,
        Intent(app, CountdownReceiver::class.java), PendingIntent.FLAG_IMMUTABLE)

    private fun cancelCountdown() {
        notices.clear()
        alarms.cancel(alarm())
        alarms.cancel(alarm(1))
    }

    private fun scheduleStart(at: Long) {
        // Keep idle quota for reminders and the call itself. The countdown never wakes the device.
        if (mayUseIdleSlot(at, CallStore(app).load().map { it.utcSeconds })) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC, at * 1000, alarm())
        } else alarms.setExact(AlarmManager.RTC, at * 1000, alarm())
    }

    fun refresh(inspect: Boolean = false): Job = scope.launch { update(inspect = inspect) }
    fun change(edit: (CountdownChoices) -> CountdownChoices) = scope.launch(start = CoroutineStart.UNDISPATCHED) {
        update(edit = edit)
    }

    suspend fun update(inspect: Boolean = false, dismissed: String? = null,
                       edit: ((CountdownChoices) -> CountdownChoices)? = null): Unit = mutex.withLock {
        withContext(Dispatchers.IO) {
            val visible = deliver(inspect, dismissed, edit)
            app.timetable.countdownChanged(visible)
        }
    }

    private suspend fun deliver(inspect: Boolean, dismissed: String?,
                                edit: ((CountdownChoices) -> CountdownChoices)?): Boolean {
        val previous = store.load()
        val choices = edit?.invoke(previous) ?: previous
        if (choices != previous) {
            store.save(choices)
            if (!previous.enabled && choices.enabled) store.dismissed = null
        }
        if (!choices.enabled && !inspect && current.subscriptionCount.value == 0 && edit == null) return false
        val settings = app.settingsStore.prayer.load(app.personalData.prayerPlaces)
        val clock = deviceZonedClock()
        val now = clock.nowUtcSeconds()
        var next = nextWindow(settings, clock, now, choices, store.dismissed)
        // A delayed tap belonging to the previous prayer must never unpin its successor.
        if (dismissed != null && dismissed == next?.id && next.active(now)) {
            store.dismissed = dismissed
            next = nextWindow(settings, clock, now, choices, dismissed)
        }
        val issue = notices.issue(next, choices.style)
        val place = settings.place
        current.value = CountdownState(choices, next, place == null, issue, next?.active(now) == true)
        tick?.cancel()
        tick = null
        if (!choices.enabled || issue != null || place == null || choices.prayers.isEmpty()) {
            cancelCountdown()
            return false
        }
        // The next start must survive even if Power saving defers all intermediate redraws.
        val active = next?.takeIf { it.active(now) }
        val upcoming = if (active == null) next else nextWindow(settings, clock, active.end, choices)
        val renewal = upcoming?.start ?: clock.midnightAfter(clock.dayAt(place.zoneId, now), place.zoneId, now)
        scheduleStart(maxOf(renewal, active?.end ?: now + 1))
        if (active == null) {
            notices.clear()
            alarms.cancel(alarm(1))
            return false
        }
        val due = active.nextUpdate(now, choices.style)
        alarms.setExact(AlarmManager.RTC, due * 1000, alarm(1))
        val millis = System.currentTimeMillis()
        if (!active.active(millis / 1000)) {
            notices.clear()
            return false
        }
        if (!notices.show(active, choices.style, millis)) {
            cancelCountdown()
            current.value = CountdownState(choices, next, false, CountdownIssue.Unsupported, false)
            return false
        }
        // A sleeping process is never kept alive for artwork. Android owns the clock and expiry.
        if (checkNotNull(app.getSystemService(PowerManager::class.java)).isPowerSaveMode) {
            tick = scope.launch {
                delay((due * 1000 - millis).coerceAtLeast(1))
                refresh()
            }
        }
        return true
    }
}

class CountdownReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (Build.VERSION.SDK_INT < 36) return
        val delivery = (context.applicationContext as QuranApplication).countdown
        val dismissed = if (intent.action == CountdownNotification.UNPIN) {
            checkNotNull(intent.data?.takeIf { it.scheme == CountdownNotification.CHANNEL }?.schemeSpecificPart) {
                "Missing prayer identity in countdown unpin request"
            }
        } else null
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try { delivery.update(dismissed = dismissed) } finally { result.finish() }
        }
    }
}
