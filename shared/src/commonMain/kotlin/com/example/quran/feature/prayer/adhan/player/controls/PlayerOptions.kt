package com.example.quran.feature.prayer.adhan.player.controls

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.buttons.SymbolButton
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.tatmain.TatmainDrop
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.scene.web.Dusk
import com.example.quran.core.language.words.PrayerAdhanPlayerText
import com.example.quran.core.language.words.SharedStatesText

/** Tatmain Web's phone layout. Anchor the drop, unfold toward the start edge and keep each target full size. */
@Composable
internal fun PlayerOptions(
    open: Boolean, toggle: () -> Unit, backgrounds: (() -> Unit)?, phrases: (() -> Unit)?,
    saved: Boolean, saveLabel: String, onSave: () -> Unit, modifier: Modifier,
) {
    PlayerDock(open, toggle, modifier) {
        val ink = Dusk.ink
        SymbolButton(saveLabel, onSave, Modifier.size(Spacing.touchTarget)) {
            LucideIcon(if (saved) LucideIcons.HeartFilled else LucideIcons.Heart, Dusk.gold, size = IconSize.action)
        }
        if (phrases != null) SymbolButton(PrayerAdhanPlayerText.phrases, phrases, Modifier.size(Spacing.touchTarget)) {
            LucideIcon(LucideIcons.ListChecks, ink, size = IconSize.action)
        }
        if (backgrounds != null) SymbolButton(PrayerAdhanPlayerText.backgrounds, backgrounds, Modifier.size(Spacing.touchTarget)) {
            LucideIcon(LucideIcons.Image, ink, size = IconSize.action)
        }
    }
}

@Composable
internal fun PlayerDock(open: Boolean, toggle: () -> Unit, modifier: Modifier, tools: @Composable RowScope.() -> Unit) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        AnimatedVisibility(open,
            enter = expandHorizontally(motionSpec(Motion.SLOW_MILLIS), expandFrom = Alignment.End) + fadeIn(motionSpec()),
            exit = shrinkHorizontally(motionSpec(), shrinkTowards = Alignment.End) + fadeOut(motionSpec(Motion.QUICK_MILLIS))) {
            Row(Modifier.background(Dusk.lake.copy(alpha = .73f), CircleShape), content = tools)
        }
        SymbolButton(PrayerAdhanPlayerText.options, toggle, Modifier.size(Spacing.touchTarget)
            .semantics { stateDescription = if (open) SharedStatesText.expanded else SharedStatesText.collapsed }) {
            TatmainDrop(Dusk.gold, Modifier.size(24.dp))
        }
    }
}
