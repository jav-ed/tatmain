package com.example.quran.feature.prayer.call.voices

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.controls.buttons.PlayRing
import com.example.quran.core.design.components.controls.buttons.PrimaryButton
import com.example.quran.core.design.components.text.NameText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.language.words.PrayerCallPageText
import com.example.quran.core.prayer.adhan.AdhanPlayback
import com.example.quran.core.prayer.adhan.AdhanPlayer
import com.example.quran.core.prayer.adhan.AdhanVoice
import com.example.quran.core.prayer.adhan.adhanClock
import com.example.quran.core.prayer.adhan.recordingId
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.design.scene.web.Dusk
import com.example.quran.feature.prayer.adhan.player.ListeningScreen
import com.example.quran.feature.prayer.adhan.player.controls.VoiceTrack

/** One preview and one clock. Expanding it never restarts audio or moves the library. */
@Composable
internal fun VoicePlayerBar(
    voice: AdhanVoice,
    context: Prayer?,
    playback: AdhanPlayback,
    player: AdhanPlayer,
    downloads: DownloadCenter,
    call: com.example.quran.feature.prayer.call.CallControl,
    sky: com.example.quran.core.design.scene.SkyNow,
    expanded: Boolean,
    onExpand: (Boolean) -> Unit,
    favourite: Boolean,
    onFavourite: () -> Unit,
    onToggle: () -> Unit,
    onSeek: (Int) -> Unit,
    canAssign: Boolean,
    onChoosePrayers: () -> Unit,
) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val failed = playback is AdhanPlayback.Failed && playback.voiceId == voice.id
    // Both players open the same picker. Only confirmation there can change a prayer.
    val action: @Composable () -> Unit = {
        if (canAssign) {
            PrimaryButton(
                PrayerCallPageText.useThis, onChoosePrayers, Modifier.fillMaxWidth(), enabled = !failed,
                containerColor = if (expanded) Dusk.ink.copy(alpha = .12f) else colors.foot,
                contentColor = if (expanded) Dusk.gold else colors.onFoot,
            )
        } else {
            QuranText(PrayerCallPageText.usedForAll, typography.label,
                color = if (expanded) Dusk.quiet else colors.textSecondary)
        }
    }
    if (expanded) {
        ListeningScreen(voice, context, player, playback, downloads, call, sky, favourite, onFavourite,
            onToggle, onSeek, action, onCollapse = { onExpand(false) })
        return
    }
    // What the reader hears runs from the reviewed opening to the end; before the player has said where it is, the bar stands at the start of the length the catalogue gives.
    // Collect here so position ticks never rebuild the voice list or its download controls.
    val progress = if (playback.recordingId == voice.id) player.progress.collectAsState().value else null
    val length = progress?.lengthMs ?: voice.lengthMs
    val shown = progress?.positionMs ?: 0
    val ring = ringOf(voice.id, playback)
    val canSeek = playback.recordingId == voice.id && (playback is AdhanPlayback.Playing || playback is AdhanPlayback.Paused)
    val toggle = Modifier.semantics { contentDescription = ringWords(voice, ring) }.clickable(role = Role.Button, onClick = onToggle)
    val heart: @Composable () -> Unit = {
        IconSymbolButton(if (favourite) LucideIcons.HeartFilled else LucideIcons.Heart,
            if (favourite) PrayerCallPageText.unsave(voice.name) else PrayerCallPageText.saveVoice(voice.name), onFavourite,
            tint = if (favourite) colors.accent else colors.textSecondary)
    }
    val fit = fitWords(voice, context)
    HairlineDivider()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        PlayRing(ring, toggle)
        Column(Modifier.weight(1f).clickable(role = Role.Button, onClickLabel = PrayerCallPageText.openPlayer) { onExpand(true) }
            .heightIn(min = Spacing.touchTarget).padding(horizontal = Spacing.s), verticalArrangement = Arrangement.Center) {
            NameText(voice.name, typography.entry)
            val line = when {
                failed -> PrayerCallPageText.couldNotPlay
                playback is AdhanPlayback.Loading -> PrayerCallPageText.preparing
                else -> "${adhanClock(shown)} / ${adhanClock(length)}"
            }
            QuranText(line, typography.caption, color = colors.textSecondary)
        }
        heart()
        FullScreenButton { onExpand(true) }
    }
    if (canSeek) VoiceTrack(voice, { shown }, length, colors.accent, colors.textSecondary, {}, onSeek)
    if (voice.optionalForFajr(context)) QuranText(fit, typography.caption, color = colors.textSecondary)
    action()
}

/** A single lift on entry. Progress ticks and pause/resume never replay the hint. */
@Composable
private fun FullScreenButton(open: () -> Unit) {
    val colors = QuranTheme.colors
    val cue = remember { Animatable(0f) }
    val spec = motionSpec<Float>(Motion.SLOW_MILLIS)
    LaunchedEffect(spec) {
        cue.animateTo(1f, spec)
        cue.animateTo(0f, spec)
    }
    androidx.compose.foundation.layout.Box(Modifier.heightIn(min = Spacing.touchTarget).clip(CircleShape)
        .semantics { contentDescription = PrayerCallPageText.openPlayer }.clickable(role = Role.Button, onClick = open),
        contentAlignment = Alignment.Center) {
        Row(Modifier.background(colors.accent.copy(alpha = .11f), CircleShape).padding(horizontal = Spacing.s, vertical = Spacing.s),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
            LucideIcon(LucideIcons.Maximize2, colors.accent, Modifier.graphicsLayer {
                translationY = -3.dp.toPx() * cue.value
            }, size = IconSize.inline)
            QuranText(PrayerCallPageText.fullScreen, QuranTheme.typography.caption, color = colors.accent)
        }
    }
}
