package com.example.quran.feature.prayer.call.setup

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.example.quran.core.design.components.cards.NoticeCard
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.icons.LucideIcons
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
    !hasPlace -> CallSetup(SetupAction.Place, "Choose your place first",
        "Tatmain needs your location to work out prayer times.", "Choose your place", "Choose your place")
    else -> deliveryIssue(permissions, answer)
}

// Check the whole saved schedule, even when the next prayer is off or uses a quiet notice.
internal fun CallSettings.deliveryIssue(permissions: CallPermissions, answer: NoticeAnswer? = null): CallSetup? =
    if (anyOn) permissionSetup(permissions, answer, CallKind.Adhan in kinds.values) else null

// A test has no place or enabled-prayer requirement. Share every Android permission decision with setup.
internal fun permissionSetup(permissions: CallPermissions, answer: NoticeAnswer?, sound: Boolean): CallSetup? = when {
    !permissions.noticesAllowed && permissions.blockedCategory != null ->
        CallSetup(SetupAction.Notifications, "Prayer calls are paused",
            "Turn on “${permissions.blockedCategory}” in your notification settings.", "Open notification settings",
            "“${permissions.blockedCategory}” notifications are off")
    !permissions.noticesAllowed && answer == NoticeAnswer.Blocked ->
        CallSetup(SetupAction.Notifications, "Prayer calls are paused",
            "Turn on notifications for Tatmain in your phone’s settings. Your choices are saved.", "Open notification settings",
            "Notifications are off")
    !permissions.noticesAllowed -> CallSetup(SetupAction.Ask, "Prayer calls are paused", when {
        answer == NoticeAnswer.Denied -> "Your choices are saved. Allow notifications when you’re ready to receive prayer calls."
        !permissions.exactAlarmsAllowed -> "First allow notifications, then allow alarms so calls arrive on time."
        else -> "Allow notifications so Tatmain can let you know when it’s time to pray."
    }, "Allow notifications", "Notifications are off")
    !permissions.exactAlarmsAllowed -> CallSetup(SetupAction.Alarms, "Prayer calls are paused",
        "Turn on “Alarms & reminders” for Tatmain so calls arrive at the prayer time.", "Allow alarms",
        "Alarms & reminders disabled")
    !permissions.adhanAllowed && sound -> CallSetup(SetupAction.Playback, "Adhan playback is paused",
        "Turn on “Adhan playback” so you can stop the adhan from its notification.", "Open playback settings",
        "Playback notifications are off")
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
