package com.example.quran.feature.prayer.adhan.settings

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
import com.example.quran.core.design.components.controls.selection.ChoiceChip
import com.example.quran.core.design.components.controls.selection.ChoiceChips
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.components.rows.SwitchRow
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.model.PackState
import com.example.quran.core.prayer.adhan.AdhanVoice
import com.example.quran.core.prayer.adhan.AdhanVoices
import com.example.quran.core.prayer.adhan.isCall
import com.example.quran.core.prayer.adhan.look.AdhanEffect
import com.example.quran.core.prayer.adhan.look.AdhanLook
import com.example.quran.core.prayer.call.CallKind
import com.example.quran.core.prayer.call.CallSettings
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.feature.prayer.PrayerNames
import com.example.quran.feature.prayer.adhan.AdhanLookControl
import com.example.quran.feature.prayer.call.AdhanVoicesRow
import com.example.quran.feature.prayer.call.CallControl
import com.example.quran.feature.prayer.call.PrayerSoundLine
import com.example.quran.feature.prayer.call.voices.SoundSheets

@Composable
internal fun AdhanTabBody(
    tab: AdhanTab, control: AdhanLookControl, call: CallControl?, sheets: SoundSheets,
    tried: Prayer, voice: AdhanVoice?, custom: Boolean, animatedArt: Boolean, hasWords: Boolean,
) {
    when (tab) {
        AdhanTab.Display -> {
            if (hasWords) WordsBody(control)
            EffectsBody(control, custom, animatedArt)
        }
        AdhanTab.Sound -> SoundBody(call, sheets, tried, voice)
    }
}

/** The line under a choice, quiet, on the margin of the sheet (as the home's tabs write theirs). */
@Composable
fun SheetLine(text: String) {
    QuranText(text, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary, modifier = Modifier.padding(horizontal = Spacing.l))
}

// Every effect on its own switch, so they are chosen apart and combined (owner, 2026-12-03); each says what it does, because a still cannot show light that moves. An effect of one picture
// (the drawn places') is offered only while the adhan stands on such a picture, so no switch does nothing.
@Composable
private fun EffectsBody(control: AdhanLookControl, custom: Boolean, animatedArt: Boolean) {
    Column(Modifier.padding(horizontal = Spacing.l)) {
        if (animatedArt) SwitchRow("Animate landscape", control.look.animatePresets, { on ->
            control.change { it.copy(animatePresets = on) }
        })
        AdhanEffect.entries.filter { it.offeredOn(control.look.picture?.picture.takeIf { custom }) }.forEach { effect ->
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
            val context = if (assigned) PrayerNames.title(tried) else "Default voice"
            MenuRow(if (present) "Preview adhan" else "Get voice to preview", "${voice.name} · $context",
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
fun PrayerTry(tried: Prayer, hasTimes: Boolean, onTry: (Prayer) -> Unit) {
    if (!hasTimes) return SheetLine(AdhanLookWords.NO_TIMES_LINE)
    ChoiceChips(Modifier.padding(horizontal = Spacing.l)) {
        CallSettings.CALLED.forEach { prayer -> ChoiceChip(PrayerNames.title(prayer), selected = prayer == tried, onClick = { onTry(prayer) }) }
    }
}

private fun AdhanLook.withEffect(effect: AdhanEffect, on: Boolean) = copy(effects = if (on) effects + effect else effects - effect)
