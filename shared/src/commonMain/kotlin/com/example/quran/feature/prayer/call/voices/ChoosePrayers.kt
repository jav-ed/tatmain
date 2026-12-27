package com.example.quran.feature.prayer.call.voices

import com.example.quran.core.prayer.model.PrayerNames
import com.example.quran.core.language.words.PrayerCallPageText
import com.example.quran.feature.prayer.call.CallPageWords
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.downloads.pick.PickBar
import com.example.quran.core.design.components.downloads.pick.PickRow
import com.example.quran.core.design.components.text.NameText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.model.joinedWithAnd
import com.example.quran.core.prayer.adhan.AdhanVoice
import com.example.quran.core.prayer.call.CallSettings
import com.example.quran.core.prayer.model.Prayer

/** Show each current choice before replacing it. The group shortcut never ticks or clears an optional Fajr. */
@Composable
internal fun ColumnScope.ChoosePrayersStep(
    settings: CallSettings,
    voice: AdhanVoice,
    voices: List<AdhanVoice>,
    context: Prayer?,
    onBack: () -> Unit,
    onUse: (List<Prayer>) -> Unit,
    onClose: () -> Unit,
) {
    val typography = QuranTheme.typography
    val colors = QuranTheme.colors
    val fits = voice.fits()
    val usedNow = settings.usingVoice(voice)
    val pickable = settings.availablePrayers(voice)
    // The ticks are kept as the names of the prayers, so they survive a turn of the phone.
    var ticks by rememberSaveable(voice.id, context) { mutableStateOf(startingTicks(voice, context).filter { it in pickable }.joinToString(",") { it.name }) }
    val ticked = ticks.split(',').filter(String::isNotEmpty).map(Prayer::valueOf)
    fun toggle(prayer: Prayer) { ticks = pickable.filter { (it in ticked) != (it == prayer) }.joinToString(",") { it.name } }
    val group = voice.reviewedPrayers()
    val remaining = group - usedNow.toSet()
    val allTicked = remaining.isNotEmpty() && remaining.all { it in ticked }
    // The voice is the title and the question is under it: "Use Adam-synagda for" in the title left "for" alone on a second line.
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconSymbolButton(LucideIcons.ArrowLeft, PrayerCallPageText.backToVoices, onBack)
        NameText(voice.name, typography.title, modifier = Modifier.weight(1f))
        IconSymbolButton(LucideIcons.X, PrayerCallPageText.closeVoices, onClose)
    }
    QuranText(PrayerCallPageText.useForWhich, typography.caption, color = colors.textSecondary)
    Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
        if (group.size >= 2) {
            PickRow(
                if (group.size < fits.size) PrayerCallPageText.allButFajr else PrayerCallPageText.allItFits(group.size),
                group.map { PrayerNames.title(it) }.joinedWithAnd(), picked = allTicked,
                onToggle = if (remaining.isEmpty()) null else ({
                    ticks = pickable.filter { if (it in remaining) !allTicked else it in ticked }.joinToString(",") { it.name }
                }),
            )
            HairlineDivider()
        }
        fits.forEachIndexed { index, prayer ->
            val uses = prayer in usedNow
            val current = if (uses) PrayerCallPageText.usesNow(voice.name) else PrayerCallPageText.now(settings.nowWords(prayer, voices))
            PickRow(
                PrayerNames.title(prayer), if (voice.optionalForFajr(prayer)) "${CallPageWords.FAJR_NOTE}\n$current" else current,
                picked = uses || prayer in ticked,
                onToggle = if (uses) null else { { toggle(prayer) } },
            )
            // The foot of the step has a hairline of its own, so the last row needs none.
            if (index < fits.lastIndex) HairlineDivider()
        }
        val without = CallSettings.CALLED - fits.toSet()
        if (without.isNotEmpty()) QuranText(PrayerCallPageText.notFor(voice.name, without.map { PrayerNames.title(it) }.joinedWithAnd()), typography.caption, color = colors.textSecondary, modifier = Modifier.padding(top = Spacing.m))
    }
    val (chosen, detail) = chosenWords(ticked, settings, voices)
    PickBar(chosen, detail, if (ticked.size > 1) PrayerCallPageText.useFor(ticked.size) else PrayerCallPageText.use, enabled = ticked.isNotEmpty(), onGet = { onUse(ticked) }, sidePadding = 0.dp)
}
