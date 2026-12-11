package com.example.quran.feature.reader.actions.bars

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.audio.CANNOT_START_AT_AYAH
import com.example.quran.core.design.components.cards.paper
import com.example.quran.core.design.components.controls.IconSymbolButton
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.theme.QuranTheme

/**
 * The small bar over the bottom of the reader after a tap on an ayah (feature R14), on the veil of the page ([BarVeil]): one big button, "Listen from here", then Save and More. The ayah itself is marked
 * in the list, so the bar does not repeat its number. Holding an ayah still opens the whole sheet at once, and More opens it from here. It is for the most common
 * wish, to start the recitation at the ayah being read, which used to need a hidden long press and a search in a tall sheet. A voice that cannot start at an ayah (a recording in one file whose times are missing or do not
 * fit) would start at the beginning of the surah, so the button says that, "Listen from the start", and a line over it says why: the offer never promises what the recording cannot do. With a large text the button
 * goes across the width and Save and More stand under it, as the bar of a pick does ([com.example.quran.core.design.components.downloads.PickBar]), so no word of the button breaks into pieces.
 */
@Composable
fun AyahQuickBar(
    saved: Boolean,
    /** False when the voice cannot start this surah at an ayah: the button then listens from the start and the bar says why. */
    startsAtAyah: Boolean,
    onListenFromHere: () -> Unit,
    onToggleSaved: () -> Unit,
    /** Opens the whole sheet of this ayah. */
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = QuranTheme.colors
    val shape = RoundedCornerShape(16.dp)
    val listen: @Composable (Modifier) -> Unit = { modifier ->
        Row(
            modifier = modifier
                .heightIn(min = TARGET_HEIGHT)
                .clip(CircleShape)
                .background(colors.accent)
                .clickable(role = Role.Button, onClick = onListenFromHere)
                // The vertical room keeps the words off the edge of the button when they take more than one line.
                .padding(horizontal = Spacing.l, vertical = Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.CenterHorizontally),
        ) {
            LucideIcon(LucideIcons.PlayFilled, colors.onAccent, size = 18.dp)
            QuranText(if (startsAtAyah) "Listen from here" else "Listen from the start", QuranTheme.typography.body, color = colors.onAccent)
        }
    }
    val save: @Composable () -> Unit = {
        IconSymbolButton(if (saved) LucideIcons.StarFilled else LucideIcons.Star, if (saved) "Remove from saved" else "Save this ayah", onToggleSaved, tint = colors.accent)
    }
    val more: @Composable () -> Unit = {
        Box(
            modifier = Modifier.heightIn(min = TARGET_HEIGHT).clip(CircleShape).clickable(role = Role.Button, onClick = onMore).padding(horizontal = Spacing.m),
            contentAlignment = Alignment.Center,
        ) {
            QuranText("More", QuranTheme.typography.body, color = colors.accent)
        }
    }
    BarVeil(modifier) {
        Column(
            modifier = Modifier
                .widthIn(max = Spacing.readingColumn)
                .fillMaxWidth()
                // Without the player bar below, nothing else keeps the bar off the system's navigation bar or gesture handle.
                .navigationBarsPadding()
                .padding(Spacing.m)
                .paper(shape)
                .padding(horizontal = Spacing.s, vertical = Spacing.s),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            // English words read left to right in any layout, like the rows of the sheets.
            if (!startsAtAyah) NoWidowText(CANNOT_START_AT_AYAH, QuranTheme.typography.caption.copy(textDirection = TextDirection.ContentOrLtr), color = colors.textSecondary, modifier = Modifier.padding(horizontal = Spacing.s))
            if (isLargeText()) {
                listen(Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    save()
                    more()
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    listen(Modifier.weight(1f))
                    save()
                    more()
                }
            }
        }
    }
}

// The smallest height of a thing to touch on the bar.
private val TARGET_HEIGHT = 48.dp
