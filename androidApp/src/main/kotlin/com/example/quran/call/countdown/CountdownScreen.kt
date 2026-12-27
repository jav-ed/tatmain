package com.example.quran.call.countdown

import com.example.quran.core.language.words.PrayerCallCountdownText
import com.example.quran.core.prayer.model.PrayerNames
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
import com.example.quran.notifications.NoticeAccess
import kotlinx.coroutines.launch

internal val COUNTDOWN_TITLE: String get() = PrayerCallCountdownText.title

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
        SwitchRow(PrayerCallCountdownText.show, saved.enabled, { enabled -> owner.change { it.copy(enabled = enabled) } },
            description = when {
                model.active && saved.enabled && model.issue == null ->
                    PrayerCallCountdownText.countingTo(checkNotNull(model.next).name)
                model.next != null && saved.enabled && model.issue == null ->
                    PrayerCallCountdownText.starts(model.next.startLabel)
                else -> PrayerCallCountdownText.where
            })
        when {
            model.missingPlace -> PrimaryButton(PrayerCallCountdownText.choosePlace, { CallNotifications(context).opensPrayerTimes().send() })
            saved.prayers.isEmpty() -> QuranText(PrayerCallCountdownText.chooseOne, type.body)
            model.next == null -> QuranText(PrayerCallCountdownText.noTimes, type.body)
            saved.enabled && model.issue != null -> CountdownSetup(model.issue, access, exactSettings)
        }
        HairlineDivider()
        QuranText(PrayerCallCountdownText.style, type.entry)
        SegmentedTabs(CountdownStyle.entries.map { it.title }, saved.style.ordinal, { index ->
            owner.change { it.copy(style = CountdownStyle.entries[index]) }
        })
        QuranText(PrayerCallCountdownText.minutesBefore, type.entry)
        val windows = CountdownChoices.windows
        SegmentedTabs(windows.map { it.toString() }, windows.indexOf(saved.minutes), { index ->
            owner.change { it.copy(minutes = windows[index]) }
        })
        QuranText(PrayerCallCountdownText.prayers, type.entry)
        Column {
            for (prayer in CallSettings.CALLED) {
                SwitchRow(PrayerNames.title(prayer), prayer in saved.prayers, { checked ->
                    owner.change { it.copy(prayers = if (checked) it.prayers + prayer else it.prayers - prayer) }
                })
            }
        }
        QuranText(PrayerCallCountdownText.unpinLine,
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
        CountdownIssue.Unsupported -> PrayerCallCountdownText.unsupported
        CountdownIssue.Notifications -> PrayerCallCountdownText.allowNotices
        CountdownIssue.Channel -> PrayerCallCountdownText.enableChannel
        CountdownIssue.Promotion -> PrayerCallCountdownText.allowLive
        CountdownIssue.Alarms -> PrayerCallCountdownText.allowAlarms
    }
    QuranText(message, QuranTheme.typography.body)
    if (issue == CountdownIssue.Unsupported) return
    if (unavailable) {
        QuranText(PrayerCallCountdownText.noShortcut,
            QuranTheme.typography.caption)
        return
    }
    PrimaryButton(if (issue == CountdownIssue.Notifications) PrayerCallCountdownText.allow else PrayerCallCountdownText.openSettings, {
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
