package com.example.quran.core.design.components.text

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SharedActionsText
import com.example.quran.core.language.words.SharedControlsText

/**
 * A short text with a longer one hidden behind it until the reader asks (owner, 2026-10-10: the short one first, the long one hidden by default). It
 * serves everything that needs to explain itself in two sizes: the terms of a download, and later the ways to calculate the prayer times and the
 * Islamic calendar. The long text opens with a short slide, the arrow turns, and it is remembered across a rotation.
 */
@Composable
fun ExplainedText(
    short: String,
    long: String,
    modifier: Modifier = Modifier,
    moreLabel: String = SharedActionsText.readMore,
    lessLabel: String = SharedActionsText.readLess,
    /** The size of both texts: the body of a sheet by default, the caption where the text is a detail of a page (the credits). */
    textStyle: TextStyle = QuranTheme.typography.body,
    shortColor: Color = QuranTheme.colors.text,
    /** A line that belongs with the short text and is always shown, in the quiet ink of the long one (the years a count of the calendar can state). */
    detail: String? = null,
    /** [TextAlign.Center] centres the texts and the "Read more" under them, for a sheet whose words are centred (the ask before a download). */
    textAlign: TextAlign = TextAlign.Unspecified,
    /** False sets the short text plainly, so its lines run to the full measure: the last two words are not held together, and a lone word may end the text. */
    noWidow: Boolean = true,
) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    var open by rememberSaveable(short) { mutableStateOf(false) }
    val turn by animateFloatAsState(if (open) HALF_TURN else 0f, motionSpec())
    val across = if (textAlign == TextAlign.Center) Alignment.CenterHorizontally else Alignment.Start
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs), horizontalAlignment = across) {
        if (noWidow) NoWidowText(short, textStyle, textAlign = textAlign, color = shortColor) else QuranText(short, textStyle, color = shortColor, textAlign = textAlign)
        if (detail != null) QuranText(detail, textStyle, color = colors.textSecondary, textAlign = textAlign)
        Row(
            modifier = Modifier
                .heightIn(min = Spacing.compactTarget)
                .clickable(role = Role.Button) { open = !open }
                .semantics { stateDescription = if (open) SharedControlsText.shown else SharedControlsText.hidden }
                .padding(vertical = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            QuranText(if (open) lessLabel else moreLabel, typography.label, color = colors.accent)
            LucideIcon(LucideIcons.ChevronDown, colors.accent, Modifier.graphicsLayer { rotationZ = turn }, size = IconSize.inline)
        }
        AnimatedVisibility(open, enter = expandVertically(motionSpec()) + fadeIn(motionSpec()), exit = shrinkVertically(motionSpec()) + fadeOut(motionSpec())) {
            QuranText(long, textStyle, color = colors.textSecondary, textAlign = textAlign)
        }
    }
}

private const val HALF_TURN = 180f
