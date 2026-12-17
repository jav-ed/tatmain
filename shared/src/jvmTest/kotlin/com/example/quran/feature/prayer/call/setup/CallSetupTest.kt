package com.example.quran.feature.prayer.call.setup

import com.example.quran.core.notifications.NoticeAnswer
import com.example.quran.core.prayer.call.CallKind
import com.example.quran.core.prayer.call.CallPermissions
import com.example.quran.core.prayer.call.CallSettings
import com.example.quran.core.prayer.model.Prayer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CallSetupTest {
    private val none = CallPermissions(false, false, false)
    private val quiet = CallSettings().with(Prayer.ASR, CallKind.Notice)
    private val mixed = quiet.withVoice(Prayer.DHUHR, "atcovi")

    @Test
    fun askOnlyWhenNeededAndInOrder() {
        assertNull(CallSettings().nextSetup(false, none, null))
        assertEquals(SetupAction.Place, mixed.nextSetup(false, none, null)?.action)
        assertEquals(SetupAction.Ask, mixed.nextSetup(true, none, NoticeAnswer.Denied)?.action)
        assertEquals(SetupAction.Notifications, mixed.nextSetup(true, none, NoticeAnswer.Blocked)?.action)
        assertEquals(SetupAction.Alarms, mixed.nextSetup(true, CallPermissions(true, false, false), null)?.action)
        val silent = CallPermissions(true, true, false)
        assertEquals(SetupAction.Playback, mixed.nextSetup(true, silent, null)?.action)
        assertNull(quiet.nextSetup(true, silent, null))
        assertNull(mixed.nextSetup(true, CallPermissions(true, true), NoticeAnswer.Blocked))
    }

    @Test
    fun onlyAffectedSchedulesShowAReviewAction() {
        assertNull(CallSettings().deliveryIssue(none))
        assertEquals("Notifications are off", quiet.deliveryIssue(none)?.summary)
        assertEquals("Alarms & reminders disabled", mixed.deliveryIssue(CallPermissions(true, false, false))?.summary)
        val quietOnly = CallPermissions(true, true, false)
        assertNull(quiet.deliveryIssue(quietOnly))
        assertEquals("Playback notifications are off", mixed.deliveryIssue(quietOnly)?.summary)
        assertEquals("“Reminder before the prayer” notifications are off",
            quiet.deliveryIssue(none.copy(blockedCategory = "Reminder before the prayer"))?.summary)
        assertNull(mixed.deliveryIssue(CallPermissions(true, true, true)))
    }

    @Test
    fun disabledCategoryGoesStraightToItsOwnSetting() {
        val step = checkNotNull(quiet.nextSetup(true, none.copy(blockedCategory = "Call to prayer"), null))
        assertEquals(SetupAction.Notifications, step.action)
        assertTrue(step.detail.contains("Call to prayer"))
    }
}
