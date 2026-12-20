package com.example.quran.call.timetable

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import com.example.quran.QuranApplication
import com.example.quran.adhan.AdhanStatus
import com.example.quran.call.CallAlarms
import com.example.quran.core.prayer.adhan.AdhanPlayback
import com.example.quran.core.scene.web.WebPlace
import com.example.quran.core.time.deviceZonedClock
import com.example.quran.feature.prayer.widget.PrayerWidgetState
import com.example.quran.feature.prayer.widget.prayerWidgetState
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal data class TimetableState(
    val choices: TimetableChoices,
    val day: PrayerWidgetState,
    val issue: TimetableIssue?,
    val dismissed: Boolean,
    val waiting: Boolean,
    val panorama: Bitmap?,
)

/** One quiet notice and one non-waking redraw alarm. The prayer scheduler owns the wake-up quota. */
internal class TimetableDelivery(private val app: QuranApplication) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private val store = TimetableStore(app)
    private val notice = TimetableNotification(app)
    val drawing get() = notice.drawing
    private val current = MutableStateFlow<TimetableState?>(null)
    val state = current.asStateFlow()
    private val alarms = CallAlarms(app)
    private val redraw by lazy {
        PendingIntent.getBroadcast(app, 0, Intent(app, TimetableReceiver::class.java), PendingIntent.FLAG_IMMUTABLE)
    }

    fun change(edit: (TimetableChoices) -> TimetableChoices) = scope.launch(start = CoroutineStart.UNDISPATCHED) {
        update(edit = edit)
    }

    fun refresh(inspect: Boolean = false, dismissed: Long? = null) = scope.launch {
        update(inspect = inspect, dismissed = dismissed)
    }

    // Only the countdown's appearance or disappearance affects the timetable, never its minute ticks.
    private var countdown: Boolean? = null
    suspend fun countdownChanged(visible: Boolean) = mutex.withLock {
        if (countdown == visible) return@withLock
        countdown = visible
        val choices = store.load()
        if (choices.enabled && choices.visibility == Visibility.Alternate) publish(choices)
    }

    private suspend fun update(inspect: Boolean = false, dismissed: Long? = null,
                               edit: ((TimetableChoices) -> TimetableChoices)? = null) = mutex.withLock {
        withContext(Dispatchers.IO) {
            val saved = store.load()
            val choices = edit?.invoke(saved) ?: saved
            if (edit != null) store.save(choices)
            if (!choices.enabled && !inspect && edit == null && current.subscriptionCount.value == 0) return@withContext
            publish(choices, dismissed)
        }
    }

    private suspend fun publish(choices: TimetableChoices, dismissed: Long? = null) {
        val settings = app.settingsStore
        val clock = deviceZonedClock()
        val now = clock.nowUtcSeconds()
        val result = prayerWidgetState(settings.prayer.load(app.personalData.prayerPlaces), settings.calendar.load(), clock, now)
        val issue = if (choices.enabled) notice.issue() else null
        val due = result.redrawAtUtcSeconds
        if (choices.enabled && dismissed != null && dismissed == due) store.dismissed = dismissed
        val hidden = due != null && store.dismissed == due
        val playing = AdhanStatus.state.value as? AdhanPlayback.Playing
        val waiting = choices.enabled && !choices.visible {
            playing?.activePrayer != null || (countdown ?: notice.countdownVisible())
        }
        val panorama = if (choices.design == TimetableDesign.Horizon) {
            current.value?.panorama ?: app.widgetDrawing.paintings.panorama(WebPlace.Dusk)?.let {
                Bitmap.createScaledBitmap(it, 840, 840 * it.height / it.width, true)
            }
        } else null
        current.value = TimetableState(choices, result, issue, hidden, waiting, panorama)
        if (!choices.enabled || issue != null || due == null) {
            notice.clear()
            alarms.scheduleRedraw(redraw, null)
            return
        }
        alarms.scheduleRedraw(redraw, due)
        if (hidden || waiting || result !is PrayerWidgetState.Ready) notice.clear()
        else notice.show(TimetablePlan(result, choices), panorama)
    }
}

class TimetableReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val dismissal = if (intent.action == TimetableNotification.DISMISS) {
            requireNotNull(intent.data?.takeIf { it.scheme == TimetableNotification.CHANNEL }?.schemeSpecificPart?.toLongOrNull()) {
                "Prayer timetable dismissal has no interval identity"
            }
        } else null
        val pending = goAsync()
        (context.applicationContext as QuranApplication).timetable.refresh(dismissed = dismissal)
            .invokeOnCompletion { pending.finish() }
    }
}
