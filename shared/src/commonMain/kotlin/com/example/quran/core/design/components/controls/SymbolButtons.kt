package com.example.quran.core.design.components.controls

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.TextStyle
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons

/** The side of a [SymbolButton]: a finger's width. A symbol that stands where a button would, without answering a tap (a picture of a screen), takes the same room. */
val SYMBOL_BUTTON_SIZE = 44.dp

/** A round-cornered square that shows a symbol and answers a tap: the base of the small icon buttons. */
@Composable
fun SymbolButton(description: String, onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .size(SYMBOL_BUTTON_SIZE)
            .clip(RoundedCornerShape(14.dp))
            .semantics { contentDescription = description }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** A [SymbolButton] that shows a Lucide icon in [tint], the one way a plain icon button is made. */
@Composable
fun IconSymbolButton(icon: ImageVector, description: String, onClick: () -> Unit, modifier: Modifier = Modifier, tint: Color = QuranTheme.colors.textSecondary) {
    SymbolButton(description = description, onClick = onClick, modifier = modifier) { LucideIcon(icon, tint) }
}

/**
 * The sign for the choices of text and view: "Aa", which readers know from every reading app. It opens the sheet where the size, the theme and what is shown are chosen, in the reader and on the page of a dua,
 * and it is one name for one thing ([description]). It has no ring round it: a ring drew the eye to the button and away from the text (owner, 2026-11-04), so it is set a little larger to carry the weight of the
 * 20 dp glyph beside it on a bar.
 */
@Composable
fun AaButton(onClick: () -> Unit, modifier: Modifier = Modifier, description: String = CHANGE_VIEW) {
    SymbolButton(description = description, onClick = onClick, modifier = modifier) {
        QuranText("Aa", QuranTheme.typography.label.copy(fontSize = AA_SIZE, lineHeight = AA_LINE), color = QuranTheme.colors.text)
    }
}

/** What a screen reader says for the [AaButton]: the choices change how the Quran is shown. */
const val CHANGE_VIEW = "Change how the Quran is shown"

private val AA_SIZE = 17.sp
private val AA_LINE = 22.sp

/** A chevron pointing back (towards the start of the line). */
@Composable
fun BackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconSymbolButton(LucideIcons.ChevronLeft, "Back", onClick, modifier, tint = QuranTheme.colors.text)
}

/**
 * The way from a view that shows a part (a sheet, a panel) to the full page of the same thing: Lucide's two arrows that move apart, in a target of a finger's width. Every view that has a
 * full page uses this one button, so the way is learnt once and looks the same wherever it is met. It only says "bigger": the page it opens is the caller's. [description] is what a screen
 * reader says ("Open in full screen"). [pull] is how near a finger that pulls the view on is to opening the page, 0 to 1: the arrows grow and take the accent colour as it nears 1, so the button says
 * what lifting the finger will do. It is read where the icon is drawn, so a pull recomposes nothing.
 */
@Composable
fun FullScreenButton(onClick: () -> Unit, modifier: Modifier = Modifier, description: String = FULL_SCREEN, pull: () -> Float = NO_PULL) {
    val colors = QuranTheme.colors
    SymbolButton(description = description, onClick = onClick, modifier = modifier.size(FULL_SCREEN_TARGET)) {
        Box(Modifier.graphicsLayer { (1f + PULL_GROWTH * pull()).let { scaleX = it; scaleY = it } }, contentAlignment = Alignment.Center) {
            LucideIcon(LucideIcons.Maximize2, colors.textSecondary)
            LucideIcon(LucideIcons.Maximize2, colors.accent, Modifier.graphicsLayer { alpha = pull() })
        }
    }
}

private val NO_PULL: () -> Float = { 0f }

// The arrows grow by this much at most, a third more than they are.
private const val PULL_GROWTH = 0.35f

/** What a screen reader says for [FullScreenButton] unless the caller names the view more closely. */
const val FULL_SCREEN = "Open in full screen"
private val FULL_SCREEN_TARGET = 48.dp

/**
 * An arrow that steps to the month or year before or after. Without a place to go it stays, dimmed and switched off for a screen reader, so the name beside it does not move.
 * Where the arrow stands beside a title, [besideText] is the style of that title: the arrow is then centred on the first line of it and not left at the top of its own 48dp, so a name and its arrows are level.
 */
@Composable
fun StepArrow(icon: ImageVector, description: String, enabled: Boolean, onClick: () -> Unit, besideText: TextStyle? = null) {
    val level = if (besideText == null) Modifier else Modifier.offset(y = (with(LocalDensity.current) { besideText.lineHeight.toDp() } - STEP_ARROW_SIZE) / 2)
    if (enabled) IconSymbolButton(icon, description, onClick, level.size(STEP_ARROW_SIZE), tint = QuranTheme.colors.text)
    else IconSymbolButton(icon, description, {}, level.size(STEP_ARROW_SIZE).alpha(DISABLED_ALPHA).semantics { disabled() }, tint = QuranTheme.colors.text)
}

private val STEP_ARROW_SIZE = 48.dp
private const val DISABLED_ALPHA = 0.38f
