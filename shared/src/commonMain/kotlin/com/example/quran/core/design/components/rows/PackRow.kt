package com.example.quran.core.design.components.rows

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.loading.MarkKind
import com.example.quran.core.design.components.text.NameText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme

/**
 * One row of something that can be fetched, installed or turned on: its name, a line under it and, at the end, the one thing the reader can do with it ("Get", "Pause", "Continue",
 * "Try again") or a tick when it is here. Nothing stands in front of the name, so it sits on the margin with the labels and the lines of the page, and the word is the only sign that a row can
 * be fetched (a glyph in front and the word "Get" at the end said it twice, a hundred and fourteen times on the page of a reciter). The work that is going on shows as a thin line under the text.
 * Everything is plain values, so the same row serves the download lists, the pickers and the page of a reciter. A change of the line or the word fades instead of jumping.
 */
@Composable
fun PackRow(
    title: String,
    line: String,
    /** Where the pack stands. Only a pack that is here is marked (a tick at the end of the row), the rest say it with their line and their word. */
    mark: MarkKind,
    modifier: Modifier = Modifier,
    /** The part of the work that is done, from 0 to 1, shown as a thin line under the text while there is something to show. */
    progress: Float? = null,
    /** The word of the one action at the end ("Get", "Pause", "Continue", "Try again"), or null for none. */
    action: String? = null,
    /** A long list of the same offer (the 114 surahs of a reciter) shows this in place of the word, which a screen reader still reads with the [title]. */
    actionIcon: ImageVector? = null,
    onAction: () -> Unit = {},
    onClick: () -> Unit = {},
    lineStyle: TextStyle? = null,
    /** What stands at the end of the row in place of the word and the tick, for a row whose one thing to do is not a word (the play ring of an adhan voice). It is the row's own click target. */
    end: (@Composable () -> Unit)? = null,
) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val fade = motionSpec<Float>()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            NameText(title, typography.body.copy(fontWeight = FontWeight.SemiBold))
            // The line may hold a name: no word alone at its end and no break after the hyphen of a name ("Jalal ad-Din al-Mahalli"). A screen reader and a test read it as it was made.
            AnimatedContent(line, transitionSpec = { fadeIn(fade) togetherWith fadeOut(fade) }, label = "pack line") { shown ->
                NameText(shown, lineStyle ?: typography.caption, color = colors.textSecondary, noWidow = true)
            }
            if (progress != null) ProgressLine(progress)
        }
        if (end != null) {
            end()
        } else if (action != null) {
            // The word ends on the margin, so the room for the finger is on the side of the name; the target stays 44 dp high.
            Box(
                Modifier.heightIn(min = Spacing.compactTarget).clip(ControlStyle.compact).clickable(role = Role.Button, onClick = onAction).padding(start = Spacing.l),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(action, transitionSpec = { fadeIn(fade) togetherWith fadeOut(fade) }, label = "pack action") { word ->
                    if (actionIcon == null) QuranText(word, typography.label, color = colors.accent)
                    else LucideIcon(actionIcon, colors.accent, Modifier.semantics { contentDescription = "$word $title" }, size = 22.dp)
                }
            }
        } else if (mark == MarkKind.Done) {
            LucideIcon(LucideIcons.Check, colors.accent, size = 20.dp)
        }
    }
}

// The work that is done, as a thin line that grows under the text.
@Composable
private fun ProgressLine(progress: Float) {
    val colors = QuranTheme.colors
    val filled by animateFloatAsState(progress.coerceIn(0f, 1f), motionSpec(Motion.FOLLOW_MILLIS))
    Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(colors.divider)) {
        Box(Modifier.fillMaxWidth(filled).height(3.dp).background(colors.accent))
    }
}
