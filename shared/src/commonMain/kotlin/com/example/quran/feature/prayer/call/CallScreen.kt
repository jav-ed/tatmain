package com.example.quran.feature.prayer.call

import com.example.quran.feature.prayer.call.voices.DefaultVoiceRow
import com.example.quran.core.prayer.adhan.AdhanVoices
import com.example.quran.core.download.model.PackState
import com.example.quran.core.design.scene.window.SceneView
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.TextButton
import com.example.quran.core.design.components.controls.selection.UnderlineTabs
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.pages.PageSection
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.components.rows.SwitchRow
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.prayer.ClockStyle
import com.example.quran.core.prayer.schedule.PrayerOutlook
import com.example.quran.core.prayer.call.CallKind
import com.example.quran.core.prayer.call.CallOutlook
import com.example.quran.core.prayer.call.CallSettings
import com.example.quran.core.notifications.NoticeAnswer
import com.example.quran.core.prayer.adhan.AdhanVolume
import com.example.quran.core.prayer.call.callPlan
import com.example.quran.core.prayer.schedule.prayerOutlook
import com.example.quran.core.time.TimeText
import com.example.quran.core.time.rememberNowSeconds
import com.example.quran.feature.prayer.PrayerControl
import com.example.quran.feature.prayer.PrayerNames
import com.example.quran.feature.prayer.call.voices.CallStatusLine
import com.example.quran.feature.prayer.call.voices.SoundSheetLayers
import com.example.quran.feature.prayer.call.voices.rememberSoundSheets
import kotlinx.coroutines.launch

/**
 * The call to prayer (Z12/Z13): which prayers get a quiet notice or an installed voice, and how long before a prayer a quiet reminder comes. Under the choices the page says,
 * in words, what the phone still has to allow (notices, alarms at an exact minute), because a call that cannot come at the minute is never replaced by a late one, and
 * what the next call is. "Show a notice now" lets the reader see one and know the phone lets it through.
 */
@Composable
fun CallScreen(prayer: PrayerControl, call: CallControl, window: SceneView, onOpenPlace: () -> Unit, onOpenAdhanLook: () -> Unit, onBack: () -> Unit) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val scheduler = call.scheduler
    val permissions by scheduler.permissions.collectAsState()
    val installed = call.downloads?.states?.collectAsState()?.value
    val now by rememberNowSeconds(prayer.clock)
    val scope = rememberCoroutineScope()
    // The last answer of the phone's question: it decides whether the page offers the question again or the phone's settings.
    var answer by remember { mutableStateOf<NoticeAnswer?>(null) }
    val outlook = remember(prayer.settings, prayer.calendar, now) { prayerOutlook(prayer.settings, prayer.clock, now, prayer.calendar) }
    val plan = remember(prayer.settings, call.settings, now) { callPlan(prayer.settings, call.settings, prayer.clock, now) }
    val use24 = prayer.settings.clock == ClockStyle.Hours24
    val sheets = rememberSoundSheets()
    val voices by produceState<List<com.example.quran.core.prayer.adhan.AdhanVoice>?>(null) { value = com.example.quran.core.prayer.adhan.AdhanVoices.load() }

    val setup = call.settings.nextSetup(prayer.settings.place != null, permissions, answer)
    Box {
    // When the first choice is far down the page, bring its next step into view.
    PageScaffold(title = CallPageWords.TITLE, onBack = onBack, panelKey = setup?.action) {
        if (setup != null) {
            CallSetupCard(setup) {
                when (setup.action) {
                    SetupAction.Place -> onOpenPlace()
                    SetupAction.Ask -> scope.launch { answer = scheduler.askNotices() }
                    SetupAction.Notifications, SetupAction.Playback -> scheduler.openNoticeSettings()
                    SetupAction.Alarms -> scheduler.openExactAlarmSettings()
                }
            }
        } else {
            QuranText(CallPageWords.INTRO, typography.caption, color = colors.textSecondary)
        }

        val hasVoices = call.audio != null && call.downloads != null
        if (hasVoices) DefaultVoiceRow(call, sheets::chooseDefault)
        PageSection("Prayers") {
            CallSettings.CALLED.forEach { called ->
                val today = (outlook as? PrayerOutlook.Ready)?.let { TimeText.clockText(it.timeOf(called).secondOfDay, use24) }
                SwitchRow(
                    title = PrayerNames.title(called),
                    checked = call.settings.kindOf(called) != CallKind.Off,
                    onCheckedChange = { on ->
                        if (on && hasVoices && call.settings.needsSoundChoice(called)) {
                            val id = call.settings.initialVoice(called)
                            val pack = if (id == null) null else voices?.let { AdhanVoices.defaultVoice(id, it).pack.id }
                            // Ask first for Fajr or a missing file. Opening the sheet does not enable a call.
                            if (id == null || pack == null || installed?.get(pack) != PackState.Ready ||
                                pack in call.downloads.removalState.value?.ids.orEmpty()) {
                                sheets.show(called)
                                return@SwitchRow
                            }
                            call.change { it.withVoice(called, id) }
                        } else {
                            call.change { it.withEnabled(called, on) }
                        }
                        // The first call that is turned on asks the phone for notices, once and in the phone's own words.
                        if (on && !call.settings.anyOn && prayer.settings.place != null && !permissions.noticesAllowed &&
                            permissions.blockedCategory == null && answer == null) scope.launch { answer = scheduler.askNotices() }
                    },
                    description = CallPageWords.prayerLine(today),
                )
                if (call.audio != null && call.downloads != null && call.settings.kindOf(called) != CallKind.Off) PrayerSoundLine(called, call, voices, installed) { sheets.show(called) }
            }
        }

        if (call.audio != null && call.downloads != null) {
            AdhanVoicesRow(call) { sheets.show(null) }
            MenuRow(CallPageWords.LOOK_TITLE, CallPageWords.LOOK_LINE, onOpenAdhanLook, icon = LucideIcons.Palette)
            if (!sheets.open && sheets.pack == null && !sheets.asking) CallStatusLine(call.audio, withFailure = true)
            if (call.settings.kinds.values.any { it == CallKind.Adhan }) PageSection("Adhan volume") {
                UnderlineTabs(
                    AdhanVolume.entries.map { it.label }, call.settings.volume.ordinal,
                    { index -> call.change { it.copy(volume = AdhanVolume.entries[index]) } })
                QuranText("Previews use media volume. Prayer-time playback uses the volume you choose here. Silent mode and Do Not Disturb still follow your phone's rules.", typography.caption, color = colors.textSecondary)
            }
        }

        PageSection("Reminder before the prayer") {
            // The five minutes in one line, as chips the "30 min" was left alone on a second line. The settings hold only one of these (their init requires it), so the chosen one is always found.
            UnderlineTabs(
                labels = CallSettings.REMINDER_CHOICES.map { CallPageWords.reminderChoice(it) },
                selected = CallSettings.REMINDER_CHOICES.indexOf(call.settings.reminderMinutes),
                onSelect = { call.change { s -> s.copy(reminderMinutes = CallSettings.REMINDER_CHOICES[it]) } },
            )
            val preview = plan.reminderPreview(prayer.clock, prayer.settings.place?.zoneId, now, use24)
            if (preview == null) QuranText(CallPageWords.REMINDER_NOTE, typography.caption, color = colors.textSecondary)
            else ReminderTimeline(preview, allowed = permissions.all)
        }

        if (call.settings.anyOn) {
            when (plan) {
                is CallOutlook.NotSet, is CallOutlook.NothingOn -> Unit
                is CallOutlook.Planned -> {
                    if (permissions.all) {
                        plan.calls.firstOrNull { it.voiceId == null || (permissions.adhanAllowed && installed?.get("adhan:${it.voiceId}") == com.example.quran.core.download.model.PackState.Ready) }?.let { QuranText("Next: ${CallWords.title(it)}, ${CallWords.text(it, prayer.settings.clock)}, ${TimeText.timeLeftText(it.utcSeconds - now)}.", typography.body) }
                        if (plan.daysWithoutTimes.isNotEmpty()) QuranText(CallPageWords.daysWithoutTimes(plan.daysWithoutTimes.size), typography.caption, color = colors.textSecondary)
                        QuranText(CallPageWords.SET_NOTE, typography.caption, color = colors.textSecondary)
                    }
                }
            }
        }

        if (permissions.noticesAllowed) {
            HairlineDivider()
            plan.let { (it as? CallOutlook.Planned)?.calls?.firstOrNull() }?.let { next ->
                TextButton("Show a notice now", { scheduler.showNow(CallWords.notice(next, prayer.settings.clock).copy(id = SAMPLE_ID, voiceId = null)) }, atStart = true)
            }
        }
    }
    if (call.audio != null && call.downloads != null) SoundSheetLayers(call, sheets, window)
    }
}

// A notice that was asked for by hand has an id of its own, so it never replaces a call that is set.
private const val SAMPLE_ID = "sample"
