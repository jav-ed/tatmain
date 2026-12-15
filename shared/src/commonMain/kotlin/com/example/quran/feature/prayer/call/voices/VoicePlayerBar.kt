package com.example.quran.feature.prayer.call.voices

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.scene.window.SceneWindow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.components.controls.IconSymbolButton
import com.example.quran.core.design.scene.window.SceneView
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.PlayRing
import com.example.quran.core.design.components.controls.PrimaryButton
import com.example.quran.core.design.components.controls.seek.bar.SeekBar
import com.example.quran.core.design.components.controls.TextButton
import com.example.quran.core.design.components.text.NameText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.prayer.adhan.AdhanPlayback
import com.example.quran.core.prayer.adhan.AdhanProgress
import com.example.quran.core.prayer.adhan.AdhanVoice
import com.example.quran.core.prayer.adhan.adhanClock
import com.example.quran.core.prayer.adhan.recordingId
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.feature.prayer.PrayerNames
import kotlinx.coroutines.flow.StateFlow

/** One preview and one clock. Expanding it never restarts audio or moves the library. */
@Composable
internal fun VoicePlayerBar(
    voice: AdhanVoice,
    context: Prayer?,
    use: BarUse,
    playback: AdhanPlayback,
    position: StateFlow<AdhanProgress?>,
    window: SceneView,
    expanded: Boolean,
    onExpand: (Boolean) -> Unit,
    favourite: Boolean,
    onFavourite: () -> Unit,
    onToggle: () -> Unit,
    onSeek: (Int) -> Unit,
    onUse: () -> Unit,
    onOtherPrayers: () -> Unit,
) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    // What the reader hears runs from the reviewed opening to the end; before the player has said where it is, the bar stands at the start of the length the catalogue gives.
    // Collect here so position ticks never rebuild the voice list or its download controls.
    val progress = if (playback.recordingId == voice.id) position.collectAsState().value else null
    val length = progress?.lengthMs ?: voice.lengthMs
    val shown = progress?.positionMs ?: 0
    var dragged by remember(voice.id) { mutableStateOf<Int?>(null) }
    val failed = playback is AdhanPlayback.Failed && playback.voiceId == voice.id
    val ring = ringOf(voice.id, playback)
    val canSeek = playback.recordingId == voice.id && (playback is AdhanPlayback.Playing || playback is AdhanPlayback.Paused)
    val toggle = Modifier.semantics { contentDescription = ringWords(voice, ring) }.clickable(role = Role.Button, onClick = onToggle)
    val heart: @Composable () -> Unit = {
        IconSymbolButton(if (favourite) LucideIcons.HeartFilled else LucideIcons.Heart,
            if (favourite) "Remove ${voice.name} from saved voices" else "Save ${voice.name}", onFavourite,
            tint = if (favourite) colors.accent else colors.textSecondary)
    }
    val fit = fitWords(voice, context)
    val action: @Composable () -> Unit = {
        when (use) {
            is BarUse.InUse -> QuranText("In use for ${PrayerNames.title(use.prayer)}", typography.label, color = colors.accent)
            is BarUse.Offer -> PrimaryButton("Use for ${PrayerNames.title(use.prayer)}", onUse, Modifier.fillMaxWidth(), enabled = !failed)
            BarUse.Ask -> PrimaryButton("Choose prayers", onOtherPrayers, Modifier.fillMaxWidth(), enabled = !failed)
        }
        if (voice.fits().size > 1 && ((expanded && use !is BarUse.Ask) || use is BarUse.InUse)) {
            TextButton("Other prayers", onOtherPrayers)
        }
    }
    if (!expanded) {
        HairlineDivider()
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            PlayRing(ring, toggle)
            Column(Modifier.weight(1f).clickable(role = Role.Button, onClickLabel = "Open player") { onExpand(true) }
                .heightIn(min = Spacing.touchTarget).padding(horizontal = Spacing.s), verticalArrangement = Arrangement.Center) {
                NameText(voice.name, typography.entry)
                val line = when {
                    failed -> "Could not play · Try again"
                    playback is AdhanPlayback.Loading -> "Preparing…"
                    else -> "${adhanClock(shown)} / ${adhanClock(length)}"
                }
                QuranText(line, typography.caption, color = colors.textSecondary)
            }
            heart()
            IconSymbolButton(LucideIcons.ChevronUp, "Open player", { onExpand(true) })
        }
        if (voice.optionalForFajr(context)) QuranText(fit, typography.caption, color = colors.textSecondary)
        action()
        return
    }

    val controls: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            QuranText(voice.name, typography.title, textAlign = TextAlign.Center)
            QuranText(fit, typography.caption, color = colors.textSecondary, textAlign = TextAlign.Center)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            PlayRing(ring, toggle)
            Column(Modifier.weight(1f)) {
                if (canSeek) {
                    SeekBar(
                        value = shown.coerceIn(0, length), min = 0, max = length, onSeek = onSeek,
                        description = "Move through ${voice.name}", stateText = { "${adhanClock(it)} of ${adhanClock(length)}" },
                        onDrag = { dragged = it },
                    )
                }
                Row(Modifier.fillMaxWidth()) {
                    val status = when {
                        failed -> "Could not play · Try again"
                        playback is AdhanPlayback.Loading -> "Preparing…"
                        else -> adhanClock(dragged ?: shown)
                    }
                    QuranText(status, typography.caption, color = colors.textSecondary, modifier = Modifier.weight(1f))
                    QuranText(adhanClock(length), typography.caption, color = colors.textSecondary)
                }
            }
        }
        action()
    }
    // A wide, short window keeps the playback controls beside the scene, always within reach.
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val artHeight = maxHeight * .42f
        val short = maxHeight < 460.dp
        val beside = short && maxWidth >= 500.dp && !isLargeText()
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconSymbolButton(LucideIcons.ChevronDown, "Back to voices", { onExpand(false) })
                QuranText("Listening", typography.title, Modifier.weight(1f))
                heart()
            }
            if (beside) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
                    SceneWindow(window, Modifier.weight(.42f))
                    Column(Modifier.weight(.58f), verticalArrangement = Arrangement.spacedBy(Spacing.s)) { controls() }
                }
            } else {
                if (!short) SceneWindow(window, Modifier.heightIn(max = artHeight))
                controls()
            }
        }
    }
}
