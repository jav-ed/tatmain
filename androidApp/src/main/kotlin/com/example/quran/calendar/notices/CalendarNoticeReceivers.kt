package com.example.quran.calendar.notices

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.quran.QuranApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** A missing id was cancelled while its alarm was in flight; stale/late/other-zone notices are deliberately dropped. */
class CalendarNoticeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = checkNotNull(intent.data?.takeIf { it.scheme == CalendarNoticeDelivery.SCHEME }?.schemeSpecificPart) { "Calendar alarm has no valid notice address: ${intent.data}" }
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val delivery = (context.applicationContext as QuranApplication).calendarNotices
                delivery.deliver(id)
                delivery.refresh().await()
            } finally { pending.finish() }
        }
    }
}

/** Recalculate from saved choices after boot/update/clock or zone changes; never reuse an old zone's UTC plan. */
class CalendarNoticeRestoreReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try { (context.applicationContext as QuranApplication).calendarNotices.refresh().await() }
            finally { pending.finish() }
        }
    }
}
