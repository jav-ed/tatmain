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
import com.example.quran.core.design.scene.behindWords
import com.example.quran.core.design.scene.shownSky
import com.example.quran.core.design.scene.time.SceneInk
import com.example.quran.core.design.scene.web.BAND_SHADE_END
import com.example.quran.core.design.scene.web.BAND_SHADE_WHOLE
import com.example.quran.core.design.scene.web.bandShade
import com.example.quran.core.design.theme.QuranTheme
import kotlin.math.roundToInt

/**
 * The head of a sheet standing on the home's picture (the player, owner 2026-12-05; a painting since 2026-12-18): the top of the painting fills the band behind [content], as the home shows it
 * behind its date, and the band ends in a short step into the paper of the sheet. The band reaches out over the padding of the sheet by [sides] and [top], so it fills the sheet to its edges
 * and its corners are the sheet's own. With [intoPaper] false the band is a card that ends at its own edge. [land] is the room under the words. The words are written in the ink the band
 * gives them, chosen for the painting where they stand ([SceneInk.chooseOver]), with the veil it asks for laid under them.
 */
@Composable
fun SceneBand(view: SceneView, sides: Dp, top: Dp, land: Dp, modifier: Modifier = Modifier, intoPaper: Boolean = true, content: @Composable (SceneInk) -> Unit) {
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
        // The band is the top of the home's picture, where the home's date stands: the painting calms itself there behind words (its shader's `home`) and a website background has its
        // dark sky there, so the band's words read as the home's do, in the same ink.
        // A band taller than the picture above that line (the prayer card with its day line) goes down with its foot, so the picture still reaches the top edge (2026-12-24).
        val foot = maxOf(BAND_FOOT, bandHeight / pictureHeight)
        val bandTop = foot - bandHeight / pictureHeight
        // The lines are checked from the top of the words to their foot, as shares of the whole picture.
        val shares = List(SPOTS) { bandTop + (topPx + words * it / (SPOTS - 1)) / pictureHeight }
        val behind = behindWords(view.scene.picture, tone).first
        val ink = remember(behind, shares) { SceneInk.chooseOver({ behind }, shares) }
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
                // The words are there before the picture is read. On the paper of a light theme their light ink could not be seen (2026-12-24).
                ground = behind,
            )
            val shade = view.scene.picture.place?.bandShade() ?: 0f
            if (shade > 0f) Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(BAND_SHADE_WHOLE to behind.copy(alpha = shade), BAND_SHADE_END to behind.copy(alpha = 0f))))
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

// Where the foot of the band stands on the picture, a share of its height: about where the home's date ends on a phone at the normal text size, inside the part the painting calms.
private const val BAND_FOOT = 0.30f

// The lines are checked at this many places, evenly from the top of the words to their foot.
private const val SPOTS = 4

// The height of the step from the land into the paper at the foot of the band.
private val FADE = 10.dp
