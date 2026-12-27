package com.example.quran.feature.prayer.call.setup

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import com.example.quran.core.design.components.controls.ActionPair
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.controls.buttons.PrimaryButton
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.sheets.SheetHost
import com.example.quran.core.design.components.sheets.SheetSurface
import com.example.quran.core.design.components.rows.SwitchRow
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.model.PackState
import com.example.quran.core.language.words.PrayerCallPermissionsText
import com.example.quran.core.language.words.PrayerCallTestText
import com.example.quran.core.language.words.SharedActionsText
import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.language.words.SharedStatesText
import com.example.quran.core.notifications.NoticeAnswer
import com.example.quran.core.prayer.adhan.AdhanPlayback
import com.example.quran.core.prayer.adhan.AdhanVoice
import com.example.quran.core.prayer.adhan.AdhanVoices
import com.example.quran.core.prayer.call.PrayerTest
import com.example.quran.core.prayer.call.PrayerTestControl
import com.example.quran.feature.prayer.call.CallControl
import kotlinx.coroutines.delay
import kotlin.time.Clock

internal val TEST_TITLE: String get() = PrayerCallTestText.title

@Composable
internal fun BoxScope.PrayerTestSheet(
    open: Boolean, call: CallControl, voices: List<AdhanVoice>?, answer: NoticeAnswer?,
    resolve: (SetupAction) -> Unit, onClose: () -> Unit, onVoices: () -> Unit,
) {
    SheetHost(open, onDismiss = onClose) {
        val test = call.scheduler.test
        val status by test.state.collectAsState()
        val playback = call.audio?.state?.collectAsState()?.value
        // Cap tall content rather than padding outside the paper, where the sheet grip would be left behind.
        BoxWithConstraints {
            val top = with(LocalDensity.current) { WindowInsets.safeDrawing.getTop(this).toDp() }
            val room = (maxHeight - top).coerceAtLeast(Spacing.touchTarget)
            SheetSurface(Modifier.heightIn(max = room).semantics { paneTitle = TEST_TITLE }) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    QuranText(TEST_TITLE, QuranTheme.typography.title, Modifier.weight(1f).semantics { heading() })
                    IconSymbolButton(LucideIcons.X, SharedPagesText.close, onClose)
                }
                val pending = status as? PrayerTest.Pending
                when {
                    pending != null -> Countdown(pending, test)
                    // The full-screen player owns Stop while a sound check is playing.
                    playback?.testing == true -> Result(PrayerCallTestText.testing)
                    else -> Options(call, voices, answer, status, playback, resolve, onVoices)
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.Options(
    call: CallControl, voices: List<AdhanVoice>?, answer: NoticeAnswer?, status: PrayerTest,
    playback: AdhanPlayback?, resolve: (SetupAction) -> Unit, onVoices: () -> Unit,
) {
    val scheduler = call.scheduler
    val permissions by scheduler.permissions.collectAsState()
    val colors = QuranTheme.colors
    val type = QuranTheme.typography
    val voice = voices?.let { AdhanVoices.defaultVoice(call.settings.defaultVoiceId, it) }
    val installed = call.downloads?.states?.collectAsState()?.value
    val removing = call.downloads?.removalState?.collectAsState()?.value
    val ready = voice != null && installed?.get(voice.pack.id) == PackState.Ready && voice.pack.id !in removing?.ids.orEmpty()
    // Sound is explicit for each attempt, including after a cancelled countdown.
    var sound by rememberSaveable { mutableStateOf(false) }
    val setup = permissionSetup(permissions, answer, sound)
    val busy = playback != null && playback !is AdhanPlayback.Failed && playback !is AdhanPlayback.Finished && playback != AdhanPlayback.Idle
    when {
        status is PrayerTest.Failed -> Result(status.message)
        status is PrayerTest.Sent && status.sound && playback is AdhanPlayback.Failed -> Result(playback.reason)
        status is PrayerTest.Sent && status.sound -> Result(PrayerCallTestText.soundFinished)
        status is PrayerTest.Sent && !status.scheduled -> Result(PrayerCallTestText.noticeSent)
        status is PrayerTest.Sent -> Result(PrayerCallTestText.alarmReceived)
        else -> QuranText(PrayerCallTestText.callsStay, type.body, color = colors.textSecondary)
    }
    Spacer(Modifier.height(Spacing.xs))
    PermissionLine(LucideIcons.Bell, permissions.blockedCategory ?: PrayerCallPermissionsText.notifications, permissions.noticesAllowed)
    PermissionLine(LucideIcons.Clock, PrayerCallPermissionsText.alarms, permissions.exactAlarmsAllowed)
    if (call.audio != null && call.downloads != null) {
        HairlineDivider()
        SwitchRow(PrayerCallTestText.withSound, sound, { sound = it },
            description = if (sound && voice != null) PrayerCallTestText.soundLine(voice.name, PrayerTest.SOUND_SECONDS, call.settings.volume.label) else null)
        if (sound) PermissionLine(LucideIcons.Volume2, PrayerCallPermissionsText.playback, permissions.adhanAllowed)
    }
    fun send(scheduled: Boolean) {
        scheduler.refresh()
        scheduler.test.start(if (sound) checkNotNull(voice).id else null, call.settings.volume, scheduled)
    }
    when {
        setup != null -> {
            QuranText(setup.detail, type.caption, color = colors.textSecondary)
            PrimaryButton(setup.button, { resolve(setup.action) }, Modifier.fillMaxWidth())
            // An immediate test needs no alarm grant. Keep permission recovery prominent here.
            if (permissions.noticesAllowed && (!sound || (permissions.adhanAllowed && ready && !busy))) {
                TextButton(nowLabel(sound), { send(scheduled = false) }, Modifier.align(Alignment.CenterHorizontally))
            }
        }
        sound && !ready -> {
            QuranText(PrayerCallTestText.getDefault, type.caption)
            PrimaryButton(PrayerCallTestText.openVoices, onVoices, Modifier.fillMaxWidth())
        }
        sound && busy -> Result(PrayerCallTestText.finishFirst)
        else -> TestActions(sound, PrayerCallTestText.inSeconds(PrayerTest.DELAY_SECONDS),
            onSecondary = { send(scheduled = true) }, onNow = { send(scheduled = false) })
    }
}

private fun nowLabel(sound: Boolean) = if (sound) PrayerCallTestText.playNow else PrayerCallTestText.testNow

@Composable
private fun TestActions(sound: Boolean, secondary: String, onSecondary: () -> Unit, onNow: () -> Unit) {
    ActionPair(secondary, onSecondary, nowLabel(sound), onNow,
        primaryIcon = if (sound) LucideIcons.PlayFilled else LucideIcons.BellRing)
}

@Composable
private fun PermissionLine(icon: ImageVector, label: String, allowed: Boolean) {
    val colors = QuranTheme.colors
    val type = QuranTheme.typography
    Row(Modifier.fillMaxWidth().heightIn(min = Spacing.compactTarget).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
        LucideIcon(icon, colors.textSecondary)
        val status = if (allowed) PrayerCallPermissionsText.allowed else SharedStatesText.off
        val ink = if (allowed) colors.accent else colors.textSecondary
        if (isLargeText()) Column(Modifier.weight(1f)) {
            QuranText(label, type.body)
            QuranText(status, type.label, color = ink)
        } else {
            QuranText(label, type.body, Modifier.weight(1f))
            QuranText(status, type.label, color = ink)
        }
    }
}

@Composable
private fun Countdown(pending: PrayerTest.Pending, test: PrayerTestControl) {
    val left by produceState(pending.secondsLeft(Clock.System.now().toEpochMilliseconds()), pending) {
        while (true) {
            val now = Clock.System.now().toEpochMilliseconds()
            value = pending.secondsLeft(now)
            if (pending.expired(now)) {
                test.refresh()
                break
            }
            delay(250)
        }
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        QuranText(if (left == 0) PrayerCallTestText.waiting else PrayerCallTestText.left(left),
            QuranTheme.typography.title, color = QuranTheme.colors.accent, textAlign = TextAlign.Center)
        QuranText(if (pending.voiceId == null) PrayerCallTestText.silent else PrayerCallTestText.soundSeconds(PrayerTest.SOUND_SECONDS),
            QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
        Spacer(Modifier.height(Spacing.l))
        TestActions(pending.voiceId != null, SharedActionsText.cancel,
            onSecondary = { test.cancel(pending.id) }, onNow = { test.runNow(pending.id) })
    }
}

@Composable
private fun Result(text: String) {
    QuranText(text, QuranTheme.typography.body, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
}
