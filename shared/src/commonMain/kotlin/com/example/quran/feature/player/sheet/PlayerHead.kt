package com.example.quran.feature.player.sheet

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.example.quran.core.audio.Reciter
import com.example.quran.core.design.components.controls.SymbolButton
import com.example.quran.core.design.components.pages.SHEET_SIDES
import com.example.quran.core.design.components.pages.SHEET_TOP
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.quran.QuranMark
import com.example.quran.core.design.scene.window.SceneBand
import com.example.quran.core.design.scene.window.SceneView
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.model.PageNames

/**
 * The head of the player: the face of the reciter, the name of the surah over where the recitation is, and the way to all surahs. With a [scene] it stands on the land of the home's picture
 * at this hour (owner, 2026-12-05): the words take the ink of the sky behind them, and the two marks sit on small discs of the sheet's paper, so a face or a book reads on any sky. Without one
 * (the reader turned it off in Options, or the home's picture is paper) it is the plain head on the paper of the sheet.
 */
@Composable
internal fun PlayerHead(reciter: Reciter, surahName: String, line: String, reciterMark: @Composable (Reciter) -> Unit, onShowAllSurahs: () -> Unit, scene: SceneView?) {
    val colors = QuranTheme.colors
    if (scene == null) {
        HeadRow(reciter, surahName, line, reciterMark, onShowAllSurahs, colors.text, colors.textSecondary, onScene = false)
        return
    }
    SceneBand(scene, sides = SHEET_SIDES, top = SHEET_TOP, land = LAND) { ink ->
        HeadRow(reciter, surahName, line, reciterMark, onShowAllSurahs, ink.ink, ink.inkQuiet, onScene = true)
    }
}

@Composable
private fun HeadRow(
    reciter: Reciter,
    surahName: String,
    line: String,
    reciterMark: @Composable (Reciter) -> Unit,
    onShowAllSurahs: () -> Unit,
    ink: Color,
    inkQuiet: Color,
    onScene: Boolean,
) {
    val typography = QuranTheme.typography
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
        OnDisc(onScene, RoundedCornerShape(MARK_DISC_CORNER)) { reciterMark(reciter) }
        Column(modifier = Modifier.weight(1f)) {
            QuranText(surahName, typography.title, color = ink)
            QuranText(line, typography.caption, color = inkQuiet)
        }
        // The sheet is pulled up into the full reader at the ayah that plays and pulled down to close (SheetHost), so the corner holds what a listener wants most often instead:
        // the way to another surah (owner, 2026-12-03). Its sign is the Quran mark, the sign of All surahs wherever a door leads there (owner, 2026-12-04; a list icon before).
        OnDisc(onScene, CircleShape) { SymbolButton(PageNames.ALL_SURAHS, onShowAllSurahs) { QuranMark() } }
    }
}

// A mark on the scene sits on a disc of the sheet's paper with a soft shadow, as the boards drew it; on paper it stands as it is.
@Composable
private fun OnDisc(onScene: Boolean, shape: Shape, mark: @Composable () -> Unit) {
    if (!onScene) {
        mark()
        return
    }
    Box(Modifier.shadow(DISC_SHADOW, shape).background(QuranTheme.colors.surface, shape).padding(DISC_PADDING)) { mark() }
}

// The room under the words where the land shows before it melts into the paper: the head is this much taller than on paper (the boards' slimmer head).
private val LAND = 40.dp
private val MARK_DISC_CORNER = 14.dp
private val DISC_PADDING = 4.dp
private val DISC_SHADOW = 3.dp
