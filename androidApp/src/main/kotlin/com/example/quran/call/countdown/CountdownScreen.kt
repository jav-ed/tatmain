package com.example.quran.call.countdown

import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.quran.QuranApplication
import com.example.quran.call.CallNotifications
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.buttons.PrimaryButton
import com.example.quran.core.design.components.controls.selection.SegmentedTabs
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.rows.SwitchRow
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.core.notifications.NoticeAnswer
import com.example.quran.core.prayer.call.CallSettings
import com.example.quran.feature.prayer.PrayerNames
import com.example.quran.notifications.NoticeAccess
import kotlinx.coroutines.launch

internal const val COUNTDOWN_TITLE = "Live prayer countdown"

@RequiresApi(36)
@Composable
internal fun CountdownScreen(access: NoticeAccess, exactSettings: () -> Unit, sky: SkyNow, back: () -> Unit) {
    val context = LocalContext.current
    val owner = (context.applicationContext as QuranApplication).countdown
    val state by owner.state.collectAsState()
    LaunchedEffect(owner) { owner.refresh(inspect = true) }
    val type = QuranTheme.typography
    val colors = QuranTheme.colors
    PageScaffold(COUNTDOWN_TITLE, back) {
        val model = state ?: return@PageScaffold
        val saved = model.choices
        if (model.next != null) CountdownPreview(model.next, saved.style, sky, saved.enabled && model.issue == null)
        SwitchRow("Show countdown", saved.enabled, { enabled -> owner.change { it.copy(enabled = enabled) } },
            description = when {
                model.active && saved.enabled && model.issue == null ->
                    "Counting down to ${checkNotNull(model.next).name}. Your adhan and reminders stay the same."
                model.next != null && saved.enabled && model.issue == null ->
                    "Starts ${model.next.startLabel}. Your adhan and reminders stay the same."
                else -> "On your status bar and lock screen. Your adhan and reminders stay the same."
            })
        when {
            model.missingPlace -> PrimaryButton("Choose a prayer location", { CallNotifications(context).opensPrayerTimes().send() })
            saved.prayers.isEmpty() -> QuranText("Choose at least one prayer below.", type.body)
            model.next == null -> QuranText("No prayer times available for the next seven days.", type.body)
            saved.enabled && model.issue != null -> CountdownSetup(model.issue, access, exactSettings)
        }
        HairlineDivider()
        QuranText("Style", type.entry)
        SegmentedTabs(CountdownStyle.entries.map { it.title }, saved.style.ordinal, { index ->
            owner.change { it.copy(style = CountdownStyle.entries[index]) }
        })
        QuranText("Minutes before prayer", type.entry)
        val windows = CountdownChoices.windows
        SegmentedTabs(windows.map { it.toString() }, windows.indexOf(saved.minutes), { index ->
            owner.change { it.copy(minutes = windows[index]) }
        })
        QuranText("Prayers", type.entry)
        Column {
            for (prayer in CallSettings.CALLED) {
                SwitchRow(PrayerNames.title(prayer), prayer in saved.prayers, { checked ->
                    owner.change { it.copy(prayers = if (checked) it.prayers + prayer else it.prayers - prayer) }
                })
            }
        }
        QuranText("Unpin hides just this countdown. Android controls where it appears and may delay it while your phone sleeps.",
            type.caption, color = colors.textSecondary)
    }
}

@RequiresApi(36)
@Composable
private fun CountdownSetup(issue: CountdownIssue, access: NoticeAccess, exactSettings: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val owner = (context.applicationContext as QuranApplication).countdown
    var unavailable by rememberSaveable(issue) { mutableStateOf(false) }
    val message = when (issue) {
        CountdownIssue.Unsupported -> "This version of Android cannot show live countdowns. Check for a system update."
        CountdownIssue.Notifications -> "Allow Tatmain to show notifications for the countdown."
        CountdownIssue.Channel -> "Enable the Live prayer countdown notification category above minimum importance."
        CountdownIssue.Promotion -> "Allow live notifications for Tatmain to show the countdown."
        CountdownIssue.Alarms -> "Allow Alarms & reminders so the countdown starts at the time you chose."
    }
    QuranText(message, QuranTheme.typography.body)
    if (issue == CountdownIssue.Unsupported) return
    if (unavailable) {
        QuranText("This phone has no shortcut to that setting. Open Tatmain notifications in Android settings.",
            QuranTheme.typography.caption)
        return
    }
    PrimaryButton(if (issue == CountdownIssue.Notifications) "Allow notifications" else "Open settings", {
        when (issue) {
            CountdownIssue.Alarms -> exactSettings()
            CountdownIssue.Notifications -> scope.launch {
                val manager = checkNotNull(context.getSystemService(NotificationManager::class.java))
                if (access.ask { manager.areNotificationsEnabled() } == NoticeAnswer.Blocked) access.openSettings()
                owner.refresh(inspect = true)
            }
            else -> {
                val intent = if (issue == CountdownIssue.Promotion) Intent(Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS)
                else Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_CHANNEL_ID, CountdownNotification.CHANNEL)
                try {
                    context.startActivity(intent.putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
                } catch (_: ActivityNotFoundException) {
                    unavailable = true
                }
            }
        }
    })
}
