package com.example.quran.call

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.ComponentActivity
import com.example.quran.core.prayer.call.CallNotice
import com.example.quran.core.prayer.call.CallPermissions
import com.example.quran.core.prayer.call.CallScheduler
import com.example.quran.core.notifications.NoticeAnswer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The calls to prayer on Android (feature Z12), made with the system's own alarms and notices: no library. The page of the call asks [permissions] what the phone allows (notices,
 * and alarms at an exact minute) and [refresh] reads them again whenever the app comes back to the front, which is how the page follows the reader back from the phone's settings.
 * Its shared NoticeAccess is made while the activity is being created, because the activity wants the permission result handler before it starts.
 */
class AndroidCallScheduler(private val activity: ComponentActivity, private val access: com.example.quran.notifications.NoticeAccess) : CallScheduler {
    private val alarms = CallAlarms(activity)
    private val store = CallStore(activity)
    private val notifications = CallNotifications(activity)

    private val state = MutableStateFlow(read())
    override val permissions: StateFlow<CallPermissions> = state.asStateFlow()

    init { access.onResult(::refresh) }

    override fun refresh() {
        state.value = read()
    }

    override suspend fun askNotices(): NoticeAnswer = access.ask(notifications::allowed).also { refresh() }

    override fun openNoticeSettings() {
        // Open the affected category only after Android allows notifications for the app.
        val channel = when {
            notifications.allowed() && !notifications.adhanAllowed() -> CallNotifications.ADHAN_CHANNEL
            else -> notifications.blockedCategory()?.id
        }
        if (channel == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return access.openSettings()
        activity.startActivity(Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, activity.packageName)
            .putExtra(Settings.EXTRA_CHANNEL_ID, channel))
    }

    override fun openExactAlarmSettings() {
        check(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) { "Android before 12 never asks for exact alarms, so there is no setting to open" }
        activity.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.fromParts("package", activity.packageName, null)))
    }

    override fun replace(notices: List<CallNotice>) {
        refresh()
        check(notices.isEmpty() || state.value.all) { "The phone does not allow ${state.value}, so no call can be set" }
        // The new list is set first: a call that stays has the same address, so its alarm is replaced and never doubled, and only the ones that went are cancelled after.
        val before = store.load()
        val armed = if (notices.isEmpty()) emptyList() else alarms.arm(notices, System.currentTimeMillis())
        alarms.cancel(before.filter { old -> armed.none { it.id == old.id } })
        store.save(armed)
    }

    override fun showNow(notice: CallNotice) {
        check(state.value.noticesAllowed) { "The phone does not allow notices, so none can be shown" }
        notifications.show(notice)
    }

    private fun read() = CallPermissions(noticesAllowed = notifications.allowed(), exactAlarmsAllowed = alarms.canSetExact(), adhanAllowed = notifications.adhanAllowed(),
        blockedCategory = notifications.blockedCategory()?.name?.toString())

}
