package com.example.quran.feature.prayer.adhan.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.controls.selection.ChoiceChip
import com.example.quran.core.design.components.rows.SwitchRow
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.prayer.adhan.AdhanVoice
import com.example.quran.core.prayer.adhan.AdhanVoices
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

/** The body of the sheet for one of the adhan's own tabs. [onSound] opens the sheet of the sounds (null: the adhan voices). */
@Composable
fun AdhanTabBody(tab: AdhanTab, control: AdhanLookControl, call: CallControl?, onSound: (Prayer?) -> Unit) {
    when (tab) {
        AdhanTab.Effects -> EffectsBody(control)
        AdhanTab.Words -> WordsBody(control)
        AdhanTab.Sound -> SoundBody(call, onSound)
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
private fun EffectsBody(control: AdhanLookControl) {
    Column(Modifier.padding(horizontal = Spacing.l)) {
        AdhanEffect.entries.filter { it.offeredOn(control.look.picture?.picture) }.forEach { effect ->
            SwitchRow(effect.label, effect in control.look.effects, { on -> control.change { it.withEffect(effect, on) } }, description = effect.line)
        }
    }
    if (LocalSystemReducesMotion.current) SheetLine(AdhanLookWords.STILL_EFFECTS)
}

@Composable
private fun WordsBody(control: AdhanLookControl) {
    Column(Modifier.padding(horizontal = Spacing.l)) {
        SwitchRow(AdhanLookWords.MEANING_TITLE, control.look.showMeaning, { on -> control.change { it.copy(showMeaning = on) } }, description = AdhanLookWords.MEANING_LINE)
    }
}

// The sound of each prayer that has a call, and the adhan voices, with the very lines and sheets of the page of the call, so the adhan's look and its sound are chosen in one place.
@Composable
private fun SoundBody(call: CallControl?, onSound: (Prayer?) -> Unit) {
    if (call?.audio == null || call.downloads == null) {
        SheetLine(AdhanLookWords.NO_SOUND_HERE)
        return
    }
    val installed by call.downloads.states.collectAsState()
    val voices by produceState<List<AdhanVoice>?>(null) { value = AdhanVoices.load() }
    val called = CallSettings.CALLED.filter { call.settings.kindOf(it) != CallKind.Off }
    Column(Modifier.padding(horizontal = Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        AdhanVoicesRow(call) { onSound(null) }
        called.forEach { prayer -> PrayerSoundLine(prayer, call, voices, installed) { onSound(prayer) } }
    }
    if (called.isEmpty()) SheetLine(AdhanLookWords.NO_CALL_ON)
}

/** The five prayers to try the screen in, under the light: each in the sky of its own time today ([tried] is the one shown). Trying changes nothing that is kept. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrayerTry(tried: Prayer, hasTimes: Boolean, onTry: (Prayer) -> Unit) {
    SheetLine(AdhanLookWords.TRY_TITLE)
    FlowRow(Modifier.padding(horizontal = Spacing.l), horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        CallSettings.CALLED.forEach { prayer -> ChoiceChip(PrayerNames.title(prayer), selected = prayer == tried, onClick = { onTry(prayer) }) }
    }
    SheetLine(if (hasTimes) AdhanLookWords.TRY_LINE else AdhanLookWords.NO_TIMES_LINE)
}

private fun AdhanLook.withEffect(effect: AdhanEffect, on: Boolean) = copy(effects = if (on) effects + effect else effects - effect)
