package com.example.quran.feature.prayer.call.voices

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
import com.example.quran.core.design.components.controls.IconSymbolButton
import com.example.quran.core.design.components.downloads.PickBar
import com.example.quran.core.design.components.rows.PickRow
import com.example.quran.core.design.components.text.NameText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.model.joinedWithAnd
import com.example.quran.core.prayer.adhan.AdhanVoice
import com.example.quran.core.prayer.call.CallSettings
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.feature.prayer.PrayerNames

/**
 * The second step of choosing, on its own so listening and choosing stay apart: for which prayers a voice is used. Only the prayers the voice is reviewed for are listed, each with what it has now, so
 * nothing is replaced without being seen; a prayer that already uses the voice says so and stays as it is. Its square marks are the marks of a choice among many. What is ticked when the step opens
 * is the prayer in front of the reader, or every prayer the voice fits when the reader came without one, and "all" always means all it fits: no recording is reviewed for all five prayers.
 */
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
    val pickable = fits - usedNow.toSet()
    // The ticks are kept as the names of the prayers, so they survive a turn of the phone.
    var ticks by rememberSaveable(voice.id, context) { mutableStateOf(startingTicks(voice, context).filter { it in pickable }.joinToString(",") { it.name }) }
    val ticked = ticks.split(',').filter(String::isNotEmpty).map(Prayer::valueOf)
    fun toggle(prayer: Prayer) { ticks = pickable.filter { (it in ticked) != (it == prayer) }.joinToString(",") { it.name } }
    val allTicked = pickable.isNotEmpty() && pickable.all { it in ticked }
    // The voice is the title and the question is under it: "Use Adam-synagda for" in the title left "for" alone on a second line.
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconSymbolButton(LucideIcons.ArrowLeft, "Back to the voices", onBack)
        NameText(voice.name, typography.title, modifier = Modifier.weight(1f))
        IconSymbolButton(LucideIcons.X, "Close the adhan voices", onClose)
    }
    QuranText("Use it for which prayers?", typography.caption, color = colors.textSecondary)
    Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
        if (fits.size >= 2) {
            PickRow(
                "All ${fits.size} prayers it fits", fits.map { PrayerNames.title(it) }.joinedWithAnd(), picked = allTicked,
                onToggle = if (pickable.isEmpty()) null else { { ticks = if (allTicked) "" else pickable.joinToString(",") { it.name } } },
            )
            HairlineDivider()
        }
        fits.forEachIndexed { index, prayer ->
            val uses = prayer in usedNow
            PickRow(
                PrayerNames.title(prayer), if (uses) "Uses ${voice.name} now" else "Now: ${settings.nowWords(prayer, voices)}", picked = uses || prayer in ticked,
                onToggle = if (uses) null else { { toggle(prayer) } },
            )
            // The foot of the step has a hairline of its own, so the last row needs none.
            if (index < fits.lastIndex) HairlineDivider()
        }
        val without = CallSettings.CALLED - fits.toSet()
        if (without.isNotEmpty()) QuranText("${voice.name} is not for ${without.map { PrayerNames.title(it) }.joinedWithAnd()}.", typography.caption, color = colors.textSecondary, modifier = Modifier.padding(top = Spacing.m))
    }
    val (chosen, detail) = chosenWords(ticked, settings, voices)
    PickBar(chosen, detail, "Use", enabled = ticked.isNotEmpty(), onGet = { onUse(ticked) }, sidePadding = 0.dp)
}
