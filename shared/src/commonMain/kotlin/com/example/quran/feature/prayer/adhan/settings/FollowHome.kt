package com.example.quran.feature.prayer.adhan.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.scene.web.Dusk
import com.example.quran.core.design.theme.QuranTheme

/** Linking is a choice in the gallery, so the preview keeps all its room for the scene. */
@Composable
internal fun FollowHome(linked: Boolean, dark: Boolean = false, link: () -> Unit) {
    val ink = if (dark) Dusk.ink else QuranTheme.colors.text
    val accent = if (dark) Dusk.gold else QuranTheme.colors.ornamentText
    Row(Modifier.fillMaxWidth().clip(ControlStyle.standard)
        .selectable(linked, role = Role.RadioButton, onClick = link).heightIn(min = Spacing.touchTarget),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
        LucideIcon(LucideIcons.House, ink, size = IconSize.regular)
        QuranText(AdhanLookWords.FOLLOW_HOME, QuranTheme.typography.label, Modifier.weight(1f), color = ink)
        if (linked) LucideIcon(LucideIcons.Check, accent, size = IconSize.regular)
    }
}
