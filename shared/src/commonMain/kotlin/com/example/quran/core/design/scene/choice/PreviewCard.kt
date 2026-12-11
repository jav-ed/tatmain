package com.example.quran.core.design.scene.choice

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

private val CORNER = 12.dp

/** The shape of the picture of a card: a phone held upright, so a small one shows what the home looks like. */
internal const val PREVIEW_RATIO = 0.62f

/** The width of a card at the normal text size. The row of cards widens it with the text, so the name under a picture still fits. */
internal val CARD_WIDTH = 72.dp

/**
 * A choice shown as a small picture with its name under it, for the rows of pictures, looks, lights and movements: the [preview] is drawn by the same code as the home, the chosen card is ringed
 * in gold with a check, and one that is not chosen has only a hairline so none looks pressed. The card takes its size from [modifier] (a width, or a share of a row) and its picture is [ratio]
 * wide for each unit of height: a phone held upright, or a window onto the horizon.
 */
@Composable
internal fun PreviewCard(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier, ratio: Float = PREVIEW_RATIO, preview: @Composable (Modifier) -> Unit) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    Column(
        modifier.clickable(role = Role.RadioButton, onClick = onClick).semantics(mergeDescendants = true) { this.selected = selected },
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(ratio)) {
            preview(Modifier.fillMaxWidth().aspectRatio(ratio))
            Box(Modifier.fillMaxWidth().aspectRatio(ratio).border(if (selected) 2.dp else 1.dp, if (selected) colors.ornament else colors.divider, RoundedCornerShape(CORNER)))
            if (selected) {
                Box(Modifier.align(Alignment.TopEnd).padding(Spacing.xs).size(20.dp).background(colors.ornament, CircleShape), contentAlignment = Alignment.Center) {
                    LucideIcon(LucideIcons.Check, colors.background, size = 14.dp)
                }
            }
        }
        QuranText(label, typography.caption.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

/** The corner of the small pictures of the cards. */
internal val CARD_CORNER = CORNER
