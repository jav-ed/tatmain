package com.example.quran.feature.prayer.call.setup

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.example.quran.core.design.components.cards.NoticeCard
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.language.words.PrayerCallPermissionsText
import com.example.quran.core.language.words.PrayerTimesText
import com.example.quran.core.notifications.NoticeAnswer
import com.example.quran.core.prayer.call.CallKind
import com.example.quran.core.prayer.call.CallPermissions
import com.example.quran.core.prayer.call.CallSettings

internal enum class SetupAction { Place, Ask, Notifications, Alarms, Playback }

internal data class CallSetup(val action: SetupAction, val title: String, val detail: String, val button: String, val summary: String)

// A switch remembers intent. Only the first unmet requirement belongs above the switches.
// Android reports all channels as unavailable when notifications for the whole app are off.
internal fun CallSettings.nextSetup(
    hasPlace: Boolean, permissions: CallPermissions, answer: NoticeAnswer?,
): CallSetup? = when {
    !anyOn -> null
    !hasPlace -> CallSetup(SetupAction.Place, PrayerCallPermissionsText.placeFirst,
        PrayerCallPermissionsText.placeWhy, PrayerTimesText.choosePlace, PrayerTimesText.choosePlace)
    else -> deliveryIssue(permissions, answer)
}

// Check the whole saved schedule, even when the next prayer is off or uses a quiet notice.
internal fun CallSettings.deliveryIssue(permissions: CallPermissions, answer: NoticeAnswer? = null): CallSetup? =
    if (anyOn) permissionSetup(permissions, answer, CallKind.Adhan in kinds.values) else null

// A test has no place or enabled-prayer requirement. Share every Android permission decision with setup.
internal fun permissionSetup(permissions: CallPermissions, answer: NoticeAnswer?, sound: Boolean): CallSetup? = when {
    !permissions.noticesAllowed && permissions.blockedCategory != null ->
        CallSetup(SetupAction.Notifications, PrayerCallPermissionsText.paused,
            PrayerCallPermissionsText.turnOnCategory(permissions.blockedCategory), PrayerCallPermissionsText.openNotifications,
            PrayerCallPermissionsText.categoryOff(permissions.blockedCategory))
    !permissions.noticesAllowed && answer == NoticeAnswer.Blocked ->
        CallSetup(SetupAction.Notifications, PrayerCallPermissionsText.paused,
            PrayerCallPermissionsText.turnOnApp, PrayerCallPermissionsText.openNotifications,
            PrayerCallPermissionsText.notificationsOff)
    !permissions.noticesAllowed -> CallSetup(SetupAction.Ask, PrayerCallPermissionsText.paused, when {
        answer == NoticeAnswer.Denied -> PrayerCallPermissionsText.whenReady
        !permissions.exactAlarmsAllowed -> PrayerCallPermissionsText.bothNeeded
        else -> PrayerCallPermissionsText.noticesNeeded
    }, PrayerCallPermissionsText.allowNotices, PrayerCallPermissionsText.notificationsOff)
    !permissions.exactAlarmsAllowed -> CallSetup(SetupAction.Alarms, PrayerCallPermissionsText.paused,
        PrayerCallPermissionsText.alarmsNeeded, PrayerCallPermissionsText.allowAlarms,
        PrayerCallPermissionsText.alarmsOff)
    !permissions.adhanAllowed && sound -> CallSetup(SetupAction.Playback, PrayerCallPermissionsText.playbackPaused,
        PrayerCallPermissionsText.playbackNeeded, PrayerCallPermissionsText.openPlayback,
        PrayerCallPermissionsText.playbackOff)
    else -> null
}

internal val CallSetup.icon
    get() = when (action) {
        SetupAction.Place -> LucideIcons.MapPin
        SetupAction.Ask, SetupAction.Notifications -> LucideIcons.Bell
        SetupAction.Alarms -> LucideIcons.Clock
        SetupAction.Playback -> LucideIcons.Volume2
    }

@Composable
internal fun CallSetupCard(setup: CallSetup, onAction: () -> Unit) {
    NoticeCard(setup.icon, setup.title, setup.detail, Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        TextButton(setup.button, onAction, atStart = true)
    }
}
