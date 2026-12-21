package com.example.quran.core.design.components.sheets

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranIndication
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.theme.quietOpacity

/** What a sheet's one action is doing, drawn as the foot of the sheet ([SheetFoot]). */
sealed interface FootAction {
    val label: String

    /** Ready to be tapped. [detail] is a small fact beside the word. Use a close icon when the action only dismisses the sheet. */
    data class Ready(
        override val label: String,
        val onClick: () -> Unit,
        val detail: String? = null,
        val icon: ImageVector = LucideIcons.ArrowRight,
        /** For a secondary dismissal when the main action is in the content. */
        val quiet: Boolean = false,
    ) : FootAction

    /** It cannot be done now, and [reason] says why, where the fact stood. */
    data class Blocked(override val label: String, val reason: String) : FootAction

    /** The work runs: the foot fills with [progress] and there is nothing to tap. */
    data class Working(override val label: String, val progress: Float, val detail: String? = null) : FootAction
}

/**
 * The one action of a sheet as its foot (the buttons pick of 2026-12-11): a ground of softened ink from edge to edge, running under the navigation bar, with the word in the title voice and a
 * small fact and an icon at its end. The action of a sheet is always in the same place, under the thumb, and it is the only filled button of the sheet.
 */
@Composable
fun SheetFoot(action: FootAction) {
    val colors = QuranTheme.colors
    when (action) {
        is FootAction.Ready -> {
            val ink = if (action.quiet) colors.text else colors.onFoot
            if (action.quiet) HairlineDivider(Modifier.padding(horizontal = SHEET_SIDES))
            FootRow(
                action.label, action.detail, ink, icon = action.icon,
                Modifier.background(if (action.quiet) colors.surface else colors.foot).clickable(
                    interactionSource = null,
                    indication = remember(ink) { QuranIndication(ink) },
                    role = Role.Button,
                    onClick = action.onClick,
                ),
            )
        }
        // Said as a button that is off, so a screen reader and a switch user know the action is there and waiting.
        is FootAction.Blocked -> FootRow(
            action.label, action.reason, colors.onHighlightSecondary, icon = null,
            Modifier.background(colors.highlight).semantics(mergeDescendants = true) {
                role = Role.Button
                disabled()
            },
        )
        is FootAction.Working -> WorkingFoot(action)
    }
}

// The ground fills from the side the reader starts at. The words are drawn twice, each copy clipped to its own ground, so they are readable on both while the edge passes through them.
@Composable
private fun WorkingFoot(action: FootAction.Working) {
    val colors = QuranTheme.colors
    val filled by animateFloatAsState(action.progress.coerceIn(0f, 1f), motionSpec(Motion.FOLLOW_MILLIS))
    val fill = colors.foot
    Box(Modifier.background(colors.highlight).semantics(mergeDescendants = true) {
        progressBarRangeInfo = ProgressBarRangeInfo(action.progress.coerceIn(0f, 1f), 0f..1f)
    }) {
        FootRow(action.label, action.detail, colors.text, icon = null, Modifier.drawWithContent { clipToSide(filled, rest = true, ground = null) })
        FootRow(action.label, action.detail, colors.onFoot, icon = null, Modifier.clearAndSetSemantics {}.drawWithContent { clipToSide(filled, rest = false, ground = fill) })
    }
}

// The filled part grows from the side the reader starts at; [rest] is what is left of the width.
private fun ContentDrawScope.clipToSide(filled: Float, rest: Boolean, ground: Color?) {
    val edge = size.width * filled
    val ltr = layoutDirection == LayoutDirection.Ltr
    val (left, right) = when {
        ltr && !rest -> 0f to edge
        ltr -> edge to size.width
        !rest -> size.width - edge to size.width
        else -> 0f to size.width - edge
    }
    clipRect(left = left, right = right) {
        if (ground != null) drawRect(ground)
        this@clipToSide.drawContent()
    }
}

@Composable
private fun FootRow(label: String, detail: String?, ink: Color, icon: ImageVector?, ground: Modifier) {
    val typography = QuranTheme.typography
    Row(
        ground.fillMaxWidth().navigationBarsPadding().heightIn(min = FOOT_HEIGHT).padding(horizontal = Spacing.pageSide, vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        // Keep the action whole. A reason that cannot stand beside it gets the next line.
        FlowRow(
            Modifier.weight(1f),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            QuranText(label, typography.entry, if (detail != null) Modifier.padding(end = Spacing.l) else Modifier, color = ink)
            if (detail != null) {
                val colors = QuranTheme.colors
                val quiet = when (ink) {
                    colors.onFoot -> ink.copy(alpha = remember(ink, colors.foot) { quietOpacity(ink, colors.foot, DETAIL_ALPHA) })
                    else -> colors.onHighlightSecondary
                }
                QuranText(detail, typography.caption, color = quiet)
            }
        }
        if (icon != null) LucideIcon(icon, ink, size = IconSize.large)
    }
}

private val FOOT_HEIGHT = 64.dp
private const val DETAIL_ALPHA = 0.75f
