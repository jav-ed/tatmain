package com.example.quran.feature.calendar.month.sky

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.AtMostTextScale
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.CalendarSettingsText
import com.example.quran.core.language.words.SharedPagesText

/**
 * The bar over the sky: the way back, the name of the page, the way back to today while another day is selected ([onToday]) and the choices behind the dates. It stays while the page scrolls:
 * as soon as something comes under it ([scrolled], in pixels, read while drawing) it has a ground of its own, the sky's as long as it is [overSky] and the page's after that.
 */
@Composable
internal fun SkyBar(scrolled: () -> Int, overSky: Boolean, onBack: () -> Unit, onToday: (() -> Unit)?, onOpenSettings: () -> Unit) {
    val colors = QuranTheme.colors
    val spec = motionSpec<Color>(Motion.STANDARD_MILLIS)
    val ink by animateColorAsState(if (overSky) SkyInk.text else colors.text, spec, label = "bar ink")
    val accent by animateColorAsState(if (overSky) SkyInk.gold else colors.accent, spec, label = "bar accent")
    val ground by animateColorAsState(if (overSky) SKY_TOP else colors.background, spec, label = "bar ground")
    Box(
        Modifier.fillMaxWidth().drawBehind { drawRect(ground, alpha = (scrolled() / GROUND_AFTER.toPx()).coerceAtMost(1f)) }
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
        contentAlignment = Alignment.Center,
    ) {
        Row(Modifier.widthIn(max = Spacing.readingColumn).fillMaxWidth().height(SKY_BAR).padding(horizontal = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
            IconSymbolButton(LucideIcons.ChevronLeft, SharedPagesText.back, onBack, tint = ink)
            // The title, "Today" and two symbols share one line, so their text grows only this much.
            AtMostTextScale(BAR_MAX_TEXT_SCALE) {
                QuranText(SharedPagesText.calendar, QuranTheme.typography.barTitle, Modifier.weight(1f).padding(horizontal = Spacing.s).semantics { heading() }, color = ink, maxLines = 1)
                if (onToday != null) Box(Modifier.clickable(role = Role.Button, onClick = onToday).heightIn(min = Spacing.compactTarget).padding(horizontal = Spacing.m), contentAlignment = Alignment.Center) {
                    QuranText(SharedPagesText.today, QuranTheme.typography.label, color = accent)
                }
            }
            IconSymbolButton(LucideIcons.SlidersHorizontal, CalendarSettingsText.title, onOpenSettings, tint = ink)
        }
    }
}

private const val BAR_MAX_TEXT_SCALE = 1.3f
private val GROUND_AFTER = 24.dp
