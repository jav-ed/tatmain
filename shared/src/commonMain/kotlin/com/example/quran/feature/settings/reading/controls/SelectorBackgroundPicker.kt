package com.example.quran.feature.settings.reading.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.seek.selector.SelectorArtwork
import com.example.quran.core.design.components.controls.seek.selector.SelectorBackground
import com.example.quran.core.design.components.controls.seek.selector.SelectorChoice
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.DownloadsKindsText

@Composable
internal fun SelectorBackgroundPicker(choice: SelectorChoice, select: (SelectorBackground) -> Unit) {
    val type = QuranTheme.typography
    val colors = QuranTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            QuranText(DownloadsKindsText.background, type.compactEntry, Modifier.weight(1f))
            QuranText(choice.background.title, type.body, color = colors.ornamentText)
        }
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            for (picture in SelectorBackground.entries) {
                val selected = picture == choice.background
                val ring = if (selected) Modifier.border(2.dp, colors.ornamentText, ControlStyle.standard) else Modifier
                Box(Modifier.weight(1f).height(Spacing.controlHeight).clip(ControlStyle.standard)
                    .selectable(selected, role = Role.RadioButton) { select(picture) }
                    .semantics { contentDescription = picture.title }
                    .then(ring).padding(Spacing.xs).clip(ControlStyle.inline)) {
                    SelectorArtwork(picture, choice.style, Modifier.matchParentSize(), swatch = true)
                    if (selected) {
                        LucideIcon(LucideIcons.Check, colors.onAccent, Modifier.align(Alignment.BottomEnd)
                            .padding(Spacing.xxs).background(colors.accent, CircleShape).padding(Spacing.xxs),
                            size = IconSize.small)
                    }
                }
            }
        }
    }
}
