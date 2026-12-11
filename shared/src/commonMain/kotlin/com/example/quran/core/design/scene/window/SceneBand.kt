package com.example.quran.core.design.scene.window

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.scene.choice.PHONE_RATIO
import com.example.quran.core.design.scene.choice.PicturePreview
import com.example.quran.core.design.scene.pictures.skyScene
import com.example.quran.core.design.scene.shownSky
import com.example.quran.core.design.scene.time.SceneInk
import com.example.quran.core.design.theme.QuranTheme
import kotlin.math.roundToInt

/**
 * The head of a sheet standing on the land of a scene (the player, owner 2026-12-05): the scene fills the band behind [content], its horizon at the foot of the band, so the sky stands behind
 * the words and the land rises under them, and the band ends in a short step into the paper of the sheet. The band reaches out over the padding of the sheet by [sides] and [top], so it fills
 * the sheet to its edges and its corners are the sheet's own. With [intoPaper] false the band is a card that ends at its own edge. [land] is the room under the words where the land shows. The words are written in the ink the band gives them, chosen for the
 * sky where they stand ([SceneInk.chooseOver]), with the veil it asks for laid under them.
 */
@Composable
fun SceneBand(view: SceneView, sides: Dp, top: Dp, land: Dp, modifier: Modifier = Modifier, intoPaper: Boolean = true, content: @Composable (SceneInk) -> Unit) {
    val drawn = view.scene.picture.skyScene()
    val tone = shownSky(view.scene, view.sky.moment).tone
    val density = LocalDensity.current
    // The height of the words, known after their first layout; until then the head of a phone at the normal text size, so the first frame already has its ink.
    var wordsHeight by remember { mutableIntStateOf(0) }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val (sidesPx, topPx, landPx) = with(density) { Triple(sides.toPx(), top.toPx(), land.toPx()) }
        val width = constraints.maxWidth + 2 * sidesPx
        val pictureHeight = width / PHONE_RATIO
        val words = if (wordsHeight > 0) wordsHeight.toFloat() else with(density) { WORDS_GUESS.toPx() }
        val bandHeight = topPx + words + landPx
        // The foot of the band stands just under the horizon, so the land rises into it and its own foot is under the paper.
        val foot = drawn.horizon + FOOT_UNDER_HORIZON
        val bandTop = foot - bandHeight / pictureHeight
        // The lines are checked from the top of the words to their foot, as shares of the whole picture.
        val shares = List(SPOTS) { bandTop + (topPx + words * it / (SPOTS - 1)) / pictureHeight }
        val ink = remember(view.scene.picture, tone, shares) {
            SceneInk.chooseOver({ drawn.ground.behind(tone, it) }, shares, drawn.ground.subjectIn(tone))
        }
        val paper = QuranTheme.colors.surface
        Box(
            Modifier.matchParentSize().layout { measurable, constraints ->
                // The backdrop reaches over the padding of the sheet at the sides and the top.
                val placeable = measurable.measure(Constraints.fixed(width.roundToInt(), constraints.maxHeight + topPx.roundToInt()))
                layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(-sidesPx.roundToInt(), -topPx.roundToInt()) }
            }.clipToBounds(),
        ) {
            PicturePreview(
                view.scene, view.sky,
                Modifier.layout { measurable, constraints ->
                    val picture = measurable.measure(Constraints.fixed(constraints.maxWidth, pictureHeight.roundToInt()))
                    layout(constraints.maxWidth, constraints.maxHeight) { picture.place(0, (constraints.maxHeight - foot * pictureHeight).roundToInt()) }
                },
                corner = 0.dp,
                veiled = false,
            )
            if (ink.topVeil > 0f) Box(Modifier.fillMaxSize().background(ink.veil.copy(alpha = ink.topVeil)))
            // The land ends in a short step into the paper of the sheet: short enough that the picture has an edge and no haze lies over it. A band that is a card of its own ends at its edge.
            if (intoPaper) Box(Modifier.fillMaxSize().drawBehind {
                val fade = FADE.toPx()
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, paper), startY = size.height - fade, endY = size.height), topLeft = Offset(0f, size.height - fade), size = Size(size.width, fade))
            })
        }
        Box(Modifier.padding(bottom = land).onSizeChanged { wordsHeight = it.height }) { content(ink) }
    }
}

// The head of the player at the normal text size: the name of the surah over the line of where it is.
private val WORDS_GUESS = 56.dp

// How far under the horizon the foot of the band stands, a share of the picture.
private const val FOOT_UNDER_HORIZON = 0.01f

// The lines are checked at this many places, evenly from the top of the words to their foot.
private const val SPOTS = 4

// The height of the step from the land into the paper at the foot of the band.
private val FADE = 10.dp
