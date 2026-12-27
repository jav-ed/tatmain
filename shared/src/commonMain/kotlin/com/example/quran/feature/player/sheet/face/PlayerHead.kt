package com.example.quran.feature.player.sheet.face

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.sheets.SHEET_SIDES
import com.example.quran.core.design.components.sheets.SHEET_TOP
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.scene.window.SceneBand
import com.example.quran.core.design.scene.window.SceneView
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.PlayerControlsText
import com.example.quran.feature.player.sheet.pages.heard.WHAT_YOU_HEAR

/** What a screen reader says for the way down from the face of the player to the player bar. */
val CLOSE_PLAYER: String get() = PlayerControlsText.close

/** What a screen reader says for the door to the full view: one ayah at a time over the whole scene. */
val FULL_SCREEN: String get() = PlayerControlsText.fullScreen

/** What a screen reader says for the reciter's face and name, which open the page of the reciters (one tap from the player; "Options" offers the same row). */
val CHANGE_RECITER: String get() = PlayerControlsText.changeReciter

/**
 * The head of the face of the player: the name of the surah over where the recitation is, the way down in the corner, and under them the face of the reciter beside the name (owner's pick "B tight", 2026-12-11).
 * With a [scene] the words stand on the land of the home's picture at this hour (owner, 2026-12-05) in the ink of the sky behind them; the band ends at one fine rule and the face of the reciter stands on that
 * rule, half over the band and half over the paper, so a person's face or a mark sits between the hour and the name. Without one (the reader turned it off in Options, or the home's picture is paper) it is the
 * same head on the paper of the sheet, the face beside the name with nothing to stand on.
 *
 * Under the name one quiet line says what is heard and leads to the other languages (feature A14, option C of four drawn, 2026-12-22): seen at once, without a second row of controls.
 */
@Composable
internal fun PlayerHead(voice: HeadVoice, surahName: String, line: String, onClose: () -> Unit, onFullScreen: () -> Unit, scene: SceneView?) {
    val colors = QuranTheme.colors
    if (scene == null) {
        Words(surahName, line, colors.text, colors.textSecondary, onClose, onFullScreen, onScene = false)
        VoiceLine(voice, straddles = false)
        return
    }
    // The band reaches to the edges of the sheet (the sheet is not padded, SheetSurface `padded` false), so it asks for no room beyond itself, and ends hard at its rule.
    // Overlap the two rows in layout so the entire portrait stays inside its touch target.
    Column(verticalArrangement = Arrangement.spacedBy(-PORTRAIT / 2)) {
        Column {
            SceneBand(scene, sides = 0.dp, top = 0.dp, land = LAND, intoPaper = false) { ink -> Words(surahName, line, ink.ink, ink.inkQuiet, onClose, onFullScreen, onScene = true) }
            HairlineDivider()
        }
        VoiceLine(voice, straddles = true)
    }
}

@Composable
private fun Words(surahName: String, line: String, ink: Color, inkQuiet: Color, onClose: () -> Unit, onFullScreen: () -> Unit, onScene: Boolean) {
    val typography = QuranTheme.typography
    Box(Modifier.fillMaxWidth()) {
        // The name does not run under the badges: it keeps the room of their targets at the end, which is the right side in a left to right layout and the left in a mirrored one.
        Column(Modifier.padding(start = SHEET_SIDES, top = SHEET_TOP, end = SHEET_SIDES + BADGE_ROOM * 2)) {
            QuranText(surahName, typography.title, color = ink)
            QuranText(line, typography.caption, color = inkQuiet)
        }
        Row(Modifier.align(Alignment.TopEnd).padding(top = BADGE_TOP, end = SHEET_SIDES - BADGE_MARGIN)) {
            Badge(FULL_SCREEN, LucideIcons.Maximize2, FULL_GLYPH, onScene, onFullScreen)
            Badge(CLOSE_PLAYER, LucideIcons.ChevronDown, BADGE_GLYPH, onScene, onClose)
        }
    }
}

// The full view and the way down: a glyph in a circle of the sheet's paper with a fine ring, so it reads on any sky and on paper alike. The touch target is 48 dp, the circle 40 dp inside it. The sheet is also closed by
// pulling it down and by Back, so this is the visible way out, not the only one (manager, 2026-12-11).
@Composable
private fun Badge(label: String, icon: ImageVector, glyph: Dp, onScene: Boolean, onClick: () -> Unit) {
    val colors = QuranTheme.colors
    Box(
        Modifier.size(Spacing.touchTarget).semantics(mergeDescendants = true) { contentDescription = label }.clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(BADGE_DISC).then(if (onScene) Modifier.shadow(DISC_SHADOW, CircleShape) else Modifier).clip(CircleShape).background(colors.surface).border(HAIRLINE, colors.divider, CircleShape),
            contentAlignment = Alignment.Center,
        ) { LucideIcon(icon, colors.text, size = glyph) }
    }
}

/** Whose voice the head shows: the name with the face or the mark beside it, what a touch on them opens, and the line under the name that says what is heard ([heard], null where no translation can be played). */
internal class HeadVoice(val name: String, val opens: String, val onOpen: () -> Unit, val heard: String?, val onHeard: () -> Unit, val mark: @Composable (Dp) -> Unit)

// The voice: the face (or the mark) and the name beside it, one door to the page of the reciters, a target of 48 dp or more (manager, 2026-12-11: changing the reciter was too far from the player). A name that
// needs more than three lines is cut with an ellipsis, and a screen reader still hears all of it (the text keeps its full string) after the label of the door. The small arrow says it opens something.
@Composable
private fun VoiceLine(voice: HeadVoice, straddles: Boolean) {
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = voice.opens }
            .clickable(role = Role.Button, onClick = voice.onOpen)
            .padding(horizontal = SHEET_SIDES, vertical = if (straddles) 0.dp else Spacing.s),
        verticalAlignment = if (straddles) Alignment.Top else Alignment.CenterVertically,
    ) {
        voice.mark(PORTRAIT)
        Column(Modifier.weight(1f).padding(start = Spacing.m, top = if (straddles) PORTRAIT / 2 else 0.dp)) {
            VoiceName(voice.name, Modifier.heightIn(min = NAME_HEIGHT).padding(top = Spacing.xs))
            if (voice.heard != null) HeardLine(voice.heard, voice.onHeard)
        }
    }
}

@Composable
private fun VoiceName(name: String, modifier: Modifier) {
    val colors = QuranTheme.colors
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        QuranText(name, QuranTheme.typography.entry, Modifier.weight(1f, fill = false), maxLines = NAME_LINES, overflow = TextOverflow.Ellipsis)
        LucideIcon(LucideIcons.ChevronRight, colors.textSecondary, size = IconSize.regular)
    }
}

// What is heard. It stands inside the line of the voice and is a door of its own, to the page where the language is chosen.
@Composable
private fun HeardLine(words: String, onClick: () -> Unit) {
    val colors = QuranTheme.colors
    Row(
        Modifier.semantics(mergeDescendants = true) {}.clickable(role = Role.Button, onClickLabel = WHAT_YOU_HEAR, onClick = onClick).heightIn(min = Spacing.touchTarget),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        LucideIcon(LucideIcons.Languages, colors.ornamentText, size = IconSize.inline)
        QuranText(words, QuranTheme.typography.caption, Modifier.weight(1f, fill = false), color = colors.textSecondary)
        LucideIcon(LucideIcons.ChevronRight, colors.textSecondary, size = IconSize.inline)
    }
}

// The room under the words where the face stands over the band: half the face and a breath above it, so the band is a little taller than its words.
private val PORTRAIT = 88.dp
private val LAND = PORTRAIT / 2 + 28.dp
private val NAME_HEIGHT = 40.dp
private const val NAME_LINES = 3
private val BADGE_DISC = 40.dp
private val BADGE_GLYPH = 22.dp
private val FULL_GLYPH = 18.dp
private val BADGE_MARGIN = (Spacing.touchTarget - BADGE_DISC) / 2
private val BADGE_ROOM = Spacing.touchTarget - BADGE_MARGIN
// The disc stands where the old mark did: its centre 39 dp under the top of the sheet.
private val BADGE_TOP = 15.dp
private val DISC_SHADOW = 3.dp
