package com.example.quran.call

import android.app.AlarmManager
import android.app.Application
import android.content.Intent
import com.example.quran.core.prayer.call.CallNotice
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class CallAlarmsTest {
    private val due = 1_900_000_000L

    @Test fun idleSlotsProtectBothSidesOfEveryReminderAndCall() {
        assertTrue(mayUseIdleSlot(due, emptyList()))
        assertTrue(mayUseIdleSlot(due, listOf(due - 600, due + 600)))
        for (gap in listOf(-599, -300, 0, 300, 599)) {
            assertFalse(mayUseIdleSlot(due, listOf(due - 1200, due + gap, due + 1200)))
        }
    }

    @Test fun onlyOldAndroidLeavesTheSlotToACallBesideARedraw() {
        val call = listOf(due)
        assertFalse(redrawMayUseIdleSlot(due, call, sdk = 30))
        assertTrue(redrawMayUseIdleSlot(due, emptyList(), sdk = 30))
        assertTrue(redrawMayUseIdleSlot(due, call, sdk = 31))
    }

    // Battery saver holds any alarm without the idle flag, which left yesterday's date on the home screen (2026-12-22).
    @Test fun aRedrawIsNeverHeldByBatterySaver() {
        val app = RuntimeEnvironment.getApplication()
        val manager = checkNotNull(app.getSystemService(AlarmManager::class.java))
        val redraw = Intent("redraw")
        CallStore(app).save(listOf(CallNotice("isha", due - 300, "Isha", "", reminder = false)))
        // The second round finds the pair of the first: a permission that was granted leaves no alarm behind.
        for (exact in listOf(false, true)) {
            ShadowAlarmManager.setCanScheduleExactAlarms(exact)
            CallAlarms(app).scheduleRedraw(redraw, 7, due)
            val alarms = shadowOf(manager).scheduledAlarms
            assertEquals("exact=$exact", if (exact) 1 else 2, alarms.size)
            assertEquals("exact=$exact", 1, alarms.count { it.isAllowWhileIdle })
            assertTrue(alarms.all { it.type == AlarmManager.RTC && it.triggerAtMs == due * 1000 })
        }
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        CallAlarms(app).scheduleRedraw(redraw, 7, due)
        CallAlarms(app).scheduleRedraw(redraw, 7, null)
        assertTrue(shadowOf(manager).scheduledAlarms.isEmpty())
    }

    // The line of the prayer times widget moves by steps. Losing one costs nothing, taking the redraw's or a call's place would.
    @Test fun aStepStandsBesideTheRedrawAndNeverSpendsAnIdleSlotItCannotSpare() {
        val app = RuntimeEnvironment.getApplication()
        val manager = checkNotNull(app.getSystemService(AlarmManager::class.java))
        for (exact in listOf(true, false)) {
            ShadowAlarmManager.setCanScheduleExactAlarms(exact)
            CallAlarms(app).scheduleRedraw(Intent("redraw"), 7, due)
            val redraws = shadowOf(manager).scheduledAlarms.size
            CallAlarms(app).scheduleStep(Intent("step"), 7, due - 600)
            val alarms = shadowOf(manager).scheduledAlarms
            assertEquals(redraws + 1, alarms.size)
            assertEquals("exact=$exact", exact, alarms.single { it.triggerAtMs == (due - 600) * 1000 }.isAllowWhileIdle)
            CallAlarms(app).scheduleStep(Intent("step"), 7, null)
            assertEquals(redraws, shadowOf(manager).scheduledAlarms.size)
        }
    }
}
