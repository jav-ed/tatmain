package com.example.quran.core.design.components.rows

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntSize
import com.example.quran.core.design.components.rows.parts.RowLabels
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SharedControlsText
import com.example.quran.core.language.words.SharedStatesText

/** The header stays one button. Each control revealed below it keeps its own focus and role. */
@Composable
fun ExpandableRow(title: String, summary: String?, icon: ImageVector?, content: @Composable ColumnScope.() -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    val visible = remember { MutableTransitionState(open) }
    visible.targetState = open
    val turn by animateFloatAsState(if (open) 180f else 0f, motionSpec())
    val colors = QuranTheme.colors
    val type = QuranTheme.typography
    val reveal = remember { BringIntoViewRequester() }
    // A row near the foot of the screen can expand entirely below it. Reveal only after a tap, never on restoration.
    var requested by remember { mutableStateOf(false) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val window = LocalWindowInfo.current
    LaunchedEffect(visible.isIdle, open, size) {
        if (requested && visible.isIdle && open && size.height > 0) {
            // Reveal the first controls. Asking for an oversized panel can scroll its heading offscreen.
            val height = minOf(size.height.toFloat(), window.containerSize.height / 2f)
            reveal.bringIntoView(Rect(0f, 0f, size.width.toFloat(), height))
            requested = false
        }
    }
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = Spacing.controlHeight)
                .clickable(role = Role.Button, onClickLabel = if (open) SharedControlsText.collapse else SharedControlsText.expand) {
                    open = !open
                    requested = open
                    if (!open) size = IntSize.Zero
                }
                .semantics { stateDescription = if (open) SharedStatesText.expanded else SharedStatesText.collapsed }
                .padding(vertical = Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.l),
        ) {
            if (icon != null) LucideIcon(icon, colors.accent, size = IconSize.action)
            RowLabels(Modifier.weight(1f)) {
                QuranText(title, type.body)
                if (summary != null) QuranText(summary, type.caption, color = colors.textSecondary)
            }
            LucideIcon(LucideIcons.ChevronDown, colors.textSecondary, Modifier.graphicsLayer { rotationZ = turn }, size = IconSize.small)
        }
        AnimatedVisibility(
            visibleState = visible,
            enter = expandVertically(motionSpec(), expandFrom = Alignment.Top) + fadeIn(motionSpec()),
            exit = shrinkVertically(motionSpec(), shrinkTowards = Alignment.Top) + fadeOut(motionSpec()),
        ) {
            Column(
                Modifier.fillMaxWidth().onSizeChanged { size = it }.bringIntoViewRequester(reveal).padding(bottom = Spacing.l),
                verticalArrangement = Arrangement.spacedBy(Spacing.s), content = content,
            )
        }
    }
}
