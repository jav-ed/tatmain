package com.example.quran.feature.home.settings

import com.example.quran.core.language.words.HomeText
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.calendar.DateLines
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.components.rows.RowGroup
import com.example.quran.core.design.components.rows.parts.RowLabels
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.gestures.FingerDirection
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.home.HomeSettings
import com.example.quran.feature.home.PrayerLineText
import com.example.quran.core.design.scene.SkyNow

// The directions in the order a reader thinks of them: the ones the owner named first, up and right, then left and down.
private val DIRECTIONS = listOf(FingerDirection.Up, FingerDirection.Right, FingerDirection.Left, FingerDirection.Down)

// The chips at the sides stand in a column of this width, the gap to the copy of the home is Spacing.s, and the copy takes what is left, up to its own width.
private val SIDE_CHIP_WIDTH = 84.dp
private val MINIATURE_WIDTH = 150.dp

// Under this width a copy of the home says nothing (its date is a smudge), and the chips at its sides need the text to fit their width: with less room, or with text larger than this, the slides are a list.
private val MIN_MINIATURE_WIDTH = 110.dp
private const val MAP_MAX_TEXT_SCALE = 1.2f

/**
 * The home as it opens, with the four slides standing round it where they come from: what comes up from the bottom is under it, what comes down from the top is over it, and the two sides
 * are at its sides. Each chip has an arrow in the way of the finger, which points at the home, says the way in words and says what it brings now; a tap on a chip opens the choice of that slide
 * ([onOpenSlide]). A tap on the home itself opens the page of the starting picture ([onOpenPicture]). The copy of the home ([HomeMiniature]) shows every choice of the page as it is made. With
 * text larger than the chips can hold, or on a window too narrow for them, the home stands alone over a list of the four slides, which says the same in rows.
 */
@Composable
internal fun HomeMap(settings: HomeSettings, sky: SkyNow, day: DateLines, prayerLine: PrayerLineText, onOpenPicture: () -> Unit, onOpenSlide: (FingerDirection) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Read here: inside the columns below the scope of the box cannot be reached by its implicit receiver.
        val available = maxWidth
        val width = (available - (SIDE_CHIP_WIDTH + Spacing.s) * 2).coerceAtMost(MINIATURE_WIDTH)
        val roomy = LocalDensity.current.fontScale <= MAP_MAX_TEXT_SCALE && width >= MIN_MINIATURE_WIDTH
        val home: @Composable (Dp) -> Unit = { homeWidth ->
            HomeMiniature(settings, sky, day, prayerLine, homeWidth, Modifier.pointerInput(onOpenPicture) { detectTapGestures { onOpenPicture() } })
        }
        // Only the diagram represents physical positions. The list and its navigation chevrons follow the UI.
        if (roomy) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    EdgeChip(FingerDirection.Down, settings, { onOpenSlide(FingerDirection.Down) }, Modifier.width(width), wide = true)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                        EdgeChip(FingerDirection.Right, settings, { onOpenSlide(FingerDirection.Right) }, Modifier.width(SIDE_CHIP_WIDTH), wide = false)
                        home(width)
                        EdgeChip(FingerDirection.Left, settings, { onOpenSlide(FingerDirection.Left) }, Modifier.width(SIDE_CHIP_WIDTH), wide = false)
                    }
                    EdgeChip(FingerDirection.Up, settings, { onOpenSlide(FingerDirection.Up) }, Modifier.width(width), wide = true)
                }
            }
        } else {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    home(MINIATURE_WIDTH.coerceAtMost(available))
                }
                RowGroup(HomeText.slidesTitle) {
                    DIRECTIONS.forEach { direction ->
                        row { SlideRow(direction, settings.contentOf(direction).label, onClick = { onOpenSlide(direction) }) }
                    }
                }
            }
        }
    }
}

// One slide as a chip: the arrow in a gold ring, the way of the finger in words and what it brings now. At the top and the bottom it is a row as wide as the home, at the sides a short column.
@Composable
private fun EdgeChip(direction: FingerDirection, settings: HomeSettings, onClick: () -> Unit, modifier: Modifier, wide: Boolean) {
    val shape = ControlStyle.card
    val base = modifier.clip(shape).border(HAIRLINE, QuranTheme.colors.divider, shape).clickable(role = Role.Button, onClick = onClick).padding(Spacing.s)
    val brings = settings.contentOf(direction).label
    if (wide) {
        Row(base, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            ArrowRing(direction)
            Words(direction, brings, TextAlign.Start, Alignment.Start)
        }
    } else {
        Column(base, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            ArrowRing(direction)
            Words(direction, brings, TextAlign.Center, Alignment.CenterHorizontally)
        }
    }
}

@Composable
private fun ArrowRing(direction: FingerDirection) {
    val colors = QuranTheme.colors
    Box(Modifier.size(28.dp).border(HAIRLINE, colors.ornament, CircleShape), contentAlignment = Alignment.Center) {
        LucideIcon(arrowOf(direction), colors.accent, size = IconSize.small, mirrors = false)
    }
}

@Composable
private fun Words(direction: FingerDirection, brings: String, align: TextAlign, horizontal: Alignment.Horizontal) {
    Column(horizontalAlignment = horizontal) {
        QuranText(direction.label, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary, textAlign = align)
        QuranText(brings, QuranTheme.typography.body.copy(fontWeight = FontWeight.SemiBold), textAlign = align)
    }
}

// One slide as a row, for the list that stands in for the chips: the arrow in a gold ring, the way of the finger in words, what it brings now and a chevron to the choice.
@Composable
private fun SlideRow(direction: FingerDirection, brings: String, onClick: () -> Unit) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        Box(Modifier.size(36.dp).border(HAIRLINE, colors.ornament, CircleShape), contentAlignment = Alignment.Center) {
            LucideIcon(arrowOf(direction), colors.accent, size = IconSize.inline, mirrors = false)
        }
        RowLabels(Modifier.weight(1f)) {
            QuranText(direction.label, typography.body.copy(fontWeight = FontWeight.SemiBold))
            QuranText(brings, typography.caption, color = colors.textSecondary)
        }
        LucideIcon(LucideIcons.ChevronRight, colors.ornament, size = IconSize.large)
    }
}

internal fun arrowOf(direction: FingerDirection): ImageVector = when (direction) {
    FingerDirection.Up -> LucideIcons.ArrowUp
    FingerDirection.Down -> LucideIcons.ArrowDown
    FingerDirection.Right -> LucideIcons.ArrowRight
    FingerDirection.Left -> LucideIcons.ArrowLeft
}
