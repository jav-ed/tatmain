package com.example.quran.adhan

import android.app.Application
import android.app.Notification
import com.example.quran.core.prayer.call.CallNotice
import com.example.quran.core.prayer.model.Prayer
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class AdhanNotificationTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val call = CallNotice("call", 1, "Prayer", "Now", false, voiceId = "voice", prayer = Prayer.MAGHRIB)

    @Test fun scheduledPlaybackHasPrivateOpenAndSessionScopedStop() {
        val first = adhanNotification(context, call, 3, "Voice", scheduled = true, showLocked = true)
        val next = adhanNotification(context, call, 4, "Voice", scheduled = true, showLocked = true)
        assertEquals("Maghrib Adhan", first.extras.getString(Notification.EXTRA_TITLE))
        assertEquals(listOf("Open player", "Stop"), first.actions.map { it.title.toString() })
        assertEquals(first.contentIntent, first.fullScreenIntent)
        val open = shadowOf(first.actions.first().actionIntent).savedIntent
        assertEquals(AdhanLockActivity::class.java.name, open.component?.className)
        assertEquals(3L, open.getLongExtra("token", -1))
        assertNotEquals(first.actions.last().actionIntent, next.actions.last().actionIntent)
        assertEquals(3L, shadowOf(first.actions.last().actionIntent).savedIntent.getLongExtra("token", -1))
    }

    @Test fun permissionAloneNeverWakesForReplayPreparationOrPreview() {
        val preview = call.copy(id = "preview", prayer = null)
        for (request in listOf(call, preview)) {
            val notice = adhanNotification(context, request, 6, "Voice", showLocked = true)
            assertNull(notice.fullScreenIntent)
            assertEquals("Stop", notice.actions.single().title.toString())
        }
        assertNull(adhanNotification(context, call, 7, "Voice", scheduled = true).fullScreenIntent)
        assertNull(adhanNotification(context, call, 9, null, scheduled = true, showLocked = true, opened = true).fullScreenIntent)
        AdhanStatus.foreground = true
        try {
            assertNull(adhanNotification(context, call, 8, "Voice", true, true).fullScreenIntent)
        } finally {
            AdhanStatus.foreground = false
        }
    }
}
