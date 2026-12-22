package com.example.quran.call

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.quran.QuranApplication
import com.example.quran.widget.redraw.WidgetRedraw
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * An alarm has come: consumes its saved request, then shows a quiet notice or starts the explicit adhan foreground service. The intent carries the id and nothing else,
 * so the words are the ones the app last set. An id the store does not know is a call that was taken away while its alarm was already on its way (the reader turned it off a
 * moment before): it is cancelled, so nothing is shown.
 */
class CallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = checkNotNull(intent.data?.takeIf { it.scheme == CallAlarms.SCHEME }?.schemeSpecificPart) { "A call alarm came without the address of its notice: ${intent.data}" }
        if (id.startsWith(com.example.quran.core.prayer.call.PrayerTest.PREFIX)) {
            (context.applicationContext as QuranApplication).prayerTest.receive(id)
            return
        }
        val store = CallStore(context)
        val notices = store.load()
        val notice = notices.firstOrNull { it.id == id } ?: return
        store.save(notices - notice)
        if (notice.voiceId == null) CallNotifications(context).show(notice)
        else com.example.quran.adhan.AdhanPlaybackService.begin(context, notice, scheduled = true)
        val app = context.applicationContext as QuranApplication
        val result = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                // Android 11 and older: the redraw beside a call left it the idle slot (redrawMayUseIdleSlot), so the call brings the redraw along.
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                    WidgetRedraw.all(app)
                    app.timetable.refresh().join()
                }
                // A reminder may coincide with a countdown whose own non-waking alarm was deferred.
                if (Build.VERSION.SDK_INT >= 36) app.countdown.refresh().join()
            } finally {
                result.finish()
            }
        }
    }
}

/**
 * Sets the calls that are still to come again. The system drops every alarm on a restart, and the app can only be sure to run on a restart through this receiver; an update of
 * the app and the reader allowing exact alarms again in the phone's settings are the other two moments (the system drops the alarms when the permission goes). When the phone still
 * does not allow exact alarms, nothing is set and the page says so the next time the app is opened: no inexact alarm is set in its place.
 */
class CallRestoreReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val alarms = CallAlarms(context)
        if (!alarms.canSetExact()) return
        val store = CallStore(context)
        // What passed while the phone was off is not played late: arm() leaves it out and the store forgets it.
        store.save(alarms.arm(store.load(), System.currentTimeMillis()))
    }
}
