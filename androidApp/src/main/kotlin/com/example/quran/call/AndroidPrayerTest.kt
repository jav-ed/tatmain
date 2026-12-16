package com.example.quran.call

import android.util.Log
import com.example.quran.QuranApplication
import com.example.quran.adhan.AdhanPlaybackService
import com.example.quran.core.prayer.adhan.AdhanPlayback
import com.example.quran.core.prayer.adhan.AdhanVolume
import com.example.quran.core.prayer.call.CallNotice
import com.example.quran.core.prayer.call.PrayerTest
import com.example.quran.core.prayer.call.PrayerTestControl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/** Activity and receiver share one main-thread owner. The saved ticket survives process death, never a weekly rearm. */
internal class AndroidPrayerTest(private val app: QuranApplication) : PrayerTestControl {
    private val store = CallStore(app)
    private val alarms = CallAlarms(app)
    private val notifications = CallNotifications(app)
    private val current = MutableStateFlow<PrayerTest>(store.pendingTest()?.let { (notice, due) ->
        PrayerTest.Pending(notice.id, due, notice.voiceId, notice.volume)
    } ?: PrayerTest.Idle)
    override val state = current.asStateFlow()

    override fun start(voiceId: String?, volume: AdhanVolume, scheduled: Boolean) {
        if (current.value is PrayerTest.Pending) return
        val due = System.currentTimeMillis() + if (scheduled) PrayerTest.DELAY_SECONDS * 1000L else 0L
        val id = PrayerTest.PREFIX + UUID.randomUUID()
        val notice = PrayerTest.notification(id, due, voiceId, volume, scheduled)
        // Immediate tests exercise the normal delivery path without an alarm or a saved ticket.
        if (!scheduled) return deliver(notice, scheduled = false)
        val pending = PrayerTest.Pending(id, due, voiceId, volume)
        if (!allowed(voiceId, scheduled)) return
        store.saveTest(notice, due)
        try {
            alarms.armOnce(id, due)
            current.value = pending
        } catch (failure: SecurityException) {
            store.saveTest(null)
            Log.w("PrayerTest", "Exact alarm refused for $id", failure)
            current.value = PrayerTest.Failed("The phone refused the test. Check Alarms & reminders.")
        }
    }

    override fun cancel(id: String) {
        if ((current.value as? PrayerTest.Pending)?.id != id) return
        // Remove the ticket before cancelling. An already queued broadcast must do nothing.
        store.saveTest(null)
        alarms.cancelOne(id)
        current.value = PrayerTest.Idle
    }

    override fun refresh() {
        val pending = current.value as? PrayerTest.Pending ?: return
        if (pending.expired(System.currentTimeMillis()) || !notifications.permissions(alarms).permitsTest(pending.voiceId)) {
            cancel(pending.id)
            current.value = PrayerTest.Failed("The test didn’t arrive. Check the permissions and try again.")
        }
    }

    private fun allowed(voiceId: String?, scheduled: Boolean): Boolean {
        val audio = app.adhanPlayer.state.value
        val reason = when {
            !notifications.permissions(alarms).permitsTest(voiceId, scheduled) -> "Check the phone’s permissions and try again."
            voiceId != null && audio != AdhanPlayback.Idle && audio !is AdhanPlayback.Failed && audio !is AdhanPlayback.Finished ->
                "Finish the current adhan before testing sound."
            else -> return true
        }
        current.value = PrayerTest.Failed(reason)
        return false
    }

    fun receive(id: String) {
        val pending = current.value as? PrayerTest.Pending ?: return
        if (pending.id != id) return
        val notice = checkNotNull(store.pendingTest()).first
        check(notice.id == id) { "Prayer test alarm $id differs from stored ticket ${notice.id}" }
        store.saveTest(null)
        if (!pending.accepts(id, System.currentTimeMillis())) {
            current.value = PrayerTest.Failed("The test arrived outside its time window. Try again.")
            return
        }
        deliver(notice, scheduled = true)
    }

    private fun deliver(notice: CallNotice, scheduled: Boolean) {
        if (!allowed(notice.voiceId, scheduled)) return
        try {
            // Repeated tests replace the previous sample in the shade, never a real prayer notice.
            if (notice.voiceId == null) notifications.show(notice.copy(id = PrayerTest.SAMPLE_ID))
            else AdhanPlaybackService.begin(app, notice)
            current.value = PrayerTest.Sent(notice.voiceId != null, scheduled)
        } catch (failure: SecurityException) {
            Log.w("PrayerTest", "Notification refused for ${notice.id}", failure)
            current.value = PrayerTest.Failed("The phone blocked the test notification.")
        }
    }
}
