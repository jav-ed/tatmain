package com.example.quran.feature.prayer.adhan.player.controls

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.prayer.adhan.AdhanVoice
import com.example.quran.core.prayer.adhan.adhanClock
import com.example.quran.core.prayer.call.PrayerTest
import com.example.quran.feature.prayer.adhan.AdhanWords
import com.example.quran.feature.prayer.adhan.player.Dusk

/** Leave the same room while listening and after completion so a tap never shifts the words. */
@Composable
internal fun CallControls(
    quiet: Boolean, compact: Boolean, test: Boolean, voice: AdhanVoice?, position: Int,
    onStop: () -> Unit, onReplay: (() -> Unit)?,
) {
    val type = QuranTheme.typography
    Box(Modifier.fillMaxWidth().heightIn(min = if (compact) Spacing.controlHeight else 112.dp),
        contentAlignment = Alignment.Center) {
        AnimatedVisibility(!quiet, enter = fadeIn(motionSpec()), exit = fadeOut(motionSpec(Motion.SLOW_MILLIS))) {
            if (onReplay != null) {
                Column(Modifier.clickable(role = Role.Button, onClick = onReplay),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    Box(Modifier.size(if (compact) Spacing.touchTarget else 76.dp).background(Dusk.gold, CircleShape),
                        contentAlignment = Alignment.Center) {
                        LucideIcon(LucideIcons.RefreshCw, Dusk.sky, size = IconSize.large)
                    }
                    QuranText("Replay", type.label, color = Dusk.ink)
                }
            } else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (voice != null && !compact) {
                    val length = if (test) minOf(voice.lengthMs, PrayerTest.SOUND_SECONDS * 1000) else voice.lengthMs
                    val at = position.coerceIn(0, length)
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(Modifier.fillMaxWidth().heightIn(min = Spacing.touchTarget),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalAlignment = Alignment.CenterVertically) {
                            QuranText(adhanClock(at), type.caption, color = Dusk.ink)
                            Box(Modifier.weight(1f)) {
                                Waveform(voice, Dusk.gold, Dusk.quiet, length) { at.toFloat() / length }
                            }
                            QuranText(adhanClock(length), type.caption, color = Dusk.ink)
                        }
                    }
                }
                Row(Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = onStop)
                    .heightIn(min = Spacing.touchTarget).padding(horizontal = Spacing.l, vertical = Spacing.s),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    Spacer(Modifier.size(Spacing.m).background(Dusk.gold, androidx.compose.foundation.shape.RoundedCornerShape(Spacing.xxs)))
                    QuranText(AdhanWords.STOP, type.body, color = Dusk.ink, textAlign = TextAlign.Center)
                }
            }
        }
    }
}
