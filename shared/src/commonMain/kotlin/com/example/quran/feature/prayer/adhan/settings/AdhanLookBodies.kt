package com.example.quran.feature.prayer.adhan.settings

import com.example.quran.core.prayer.model.PrayerNames
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.scene.choice.PreviewTime
import com.example.quran.core.design.scene.choice.PreviewTimes
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.components.rows.SwitchRow
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.model.PackState
import com.example.quran.core.language.words.PrayerAdhanLookText
import com.example.quran.core.prayer.adhan.AdhanVoice
import com.example.quran.core.prayer.adhan.AdhanVoices
import com.example.quran.core.prayer.adhan.isCall
import com.example.quran.core.prayer.adhan.look.AdhanEffect
import com.example.quran.core.prayer.adhan.look.AdhanLook
import com.example.quran.core.prayer.call.CallKind
import com.example.quran.core.prayer.call.CallSettings
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.feature.prayer.adhan.AdhanLookControl
import com.example.quran.feature.prayer.call.AdhanVoicesRow
import com.example.quran.feature.prayer.call.CallControl
import com.example.quran.feature.prayer.call.PrayerSoundLine
import com.example.quran.feature.prayer.call.voices.SoundSheets

@Composable
internal fun AdhanTabBody(
    tab: AdhanTab, control: AdhanLookControl, call: CallControl?, sheets: SoundSheets,
    tried: Prayer, voice: AdhanVoice?, hasWords: Boolean,
) {
    when (tab) {
        AdhanTab.Display -> {
            call?.scheduler?.displayAccess?.let { access ->
                val allowed by access.allowed.collectAsState()
                val display = control.look.display
                Column(Modifier.padding(horizontal = Spacing.l)) {
                    SwitchRow(PrayerAdhanLookText.lockScreen, display.locked, { on ->
                        control.change { it.copy(display = it.display.copy(locked = on)) }
                    }, description = PrayerAdhanLookText.lockScreenAbout)
                    if (display.locked && !allowed.locked) MenuRow(PrayerAdhanLookText.allowFullScreen,
                        PrayerAdhanLookText.fullScreenAbout, access::openLockSettings)
                    SwitchRow(PrayerAdhanLookText.overApps, display.overApps, { on ->
                        control.change { it.copy(display = it.display.copy(overApps = on)) }
                    }, description = PrayerAdhanLookText.overAppsAbout)
                    if (display.overApps && !allowed.overApps) MenuRow(PrayerAdhanLookText.allowOverApps,
                        PrayerAdhanLookText.allowOverAppsAbout,
                        access::openOverAppsSettings)
                }
            }
            if (hasWords) WordsBody(control)
            EffectsBody(control)
        }
        AdhanTab.Sound -> SoundBody(call, sheets, tried, voice)
    }
}

/** The line under a choice, quiet, on the margin of the sheet (as the home's tabs write theirs). */
@Composable
fun SheetLine(text: String) {
    QuranText(text, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary, modifier = Modifier.padding(horizontal = Spacing.l))
}

// Every effect on its own switch, so they are chosen apart and combined (owner, 2026-12-03); each says what it does, because a still cannot show light that moves. Whether the
// background moves is its Motion tab, as on the home (the "Animate landscape" switch of the old presets went with them, 2026-12-18).
@Composable
private fun EffectsBody(control: AdhanLookControl) {
    Column(Modifier.padding(horizontal = Spacing.l)) {
        AdhanEffect.entries.forEach { effect ->
            SwitchRow(effect.label, effect in control.look.effects, { on -> control.change { it.withEffect(effect, on) } }, description = effect.line)
        }
    }
    if (LocalSystemReducesMotion.current) SheetLine(AdhanLookWords.STILL_EFFECTS)
}

@Composable
private fun WordsBody(control: AdhanLookControl) {
    Column(Modifier.padding(horizontal = Spacing.l)) {
        SwitchRow(AdhanLookWords.MEANING_TITLE, control.look.showMeaning, { on -> control.change { it.copy(showMeaning = on) } })
    }
}

// The sound of each prayer that has a call, and the adhan voices, with the very lines and sheets of the page of the call, so the adhan's look and its sound are chosen in one place.
@Composable
private fun SoundBody(call: CallControl?, sheets: SoundSheets, tried: Prayer, voice: AdhanVoice?) {
    if (call?.audio == null || call.downloads == null) {
        SheetLine(AdhanLookWords.NO_SOUND_HERE)
        return
    }
    val installed by call.downloads.states.collectAsState()
    val voices by produceState<List<AdhanVoice>?>(null) { value = AdhanVoices.load() }
    val called = CallSettings.CALLED.filter { call.settings.kindOf(it) != CallKind.Off }
    Column(Modifier.padding(horizontal = Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        val playback by call.audio.state.collectAsState()
        if (voice != null && !playback.isCall) {
            val present = installed[voice.pack.id] == PackState.Ready
            val assigned = call.settings.kindOf(tried) == CallKind.Adhan
            val context = if (assigned) PrayerNames.title(tried) else PrayerAdhanLookText.defaultVoice
            MenuRow(if (present) PrayerAdhanLookText.previewAdhan else PrayerAdhanLookText.getToPreview, "${voice.name} · $context",
                { sheets.listen(voice, call) }, icon = LucideIcons.PlayFilled, titleStyle = if (com.example.quran.core.design.layout.isLargeText()) QuranTheme.typography.body else QuranTheme.typography.entry)
            HairlineDivider()
        }
        AdhanVoicesRow(call) { sheets.show(null) }
        called.forEach { prayer -> PrayerSoundLine(prayer, call, voices, installed) { sheets.show(prayer) } }
    }
}

/** The five prayers to try the screen in, under the light: each in the sky of its own time today ([tried] is the one shown). Trying changes nothing that is kept. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrayerTry(tried: Prayer, onTry: (Prayer) -> Unit) {
    PreviewTimes {
        CallSettings.CALLED.forEach { prayer -> PreviewTime(PrayerNames.title(prayer), prayer == tried) { onTry(prayer) } }
    }
}

private fun AdhanLook.withEffect(effect: AdhanEffect, on: Boolean) = copy(effects = if (on) effects + effect else effects - effect)
