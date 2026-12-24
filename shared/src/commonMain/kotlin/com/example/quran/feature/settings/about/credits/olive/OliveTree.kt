package com.example.quran.feature.settings.about.credits.olive

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.resources.Res
import com.example.quran.resources.thanks_olive_tree
import org.jetbrains.compose.resources.imageResource
import kotlin.math.roundToInt

/**
 * The painted olive tree of the thanks pages (owner, 2026-12-24): we rest in the shade of a tree others planted. It is our own painting, one of the landscapes of the home, and it is in the app
 * (thanks_art.py), so the page is whole without a connection. One picture serves every place: the crown opens a page, the meadow under the same tree closes it, and between them is the
 * [paper] of the theme, into which the picture fades. It is an ornament and says nothing to a screen reader.
 */
internal class OliveTree(private val picture: ImageBitmap, private val paper: Color, isDark: Boolean, private val mirrored: Boolean) {
    // The painting is a bright evening. On dark paper it is the same evening a little later, so it does not glare.
    private val grade = if (isDark) LATER else null

    /**
     * The sky and the crown, as wide as [zoom] times the page, with the first leaves at [crownTop]. Above the painting its own sky goes on, however tall the words over it are.
     * [center] is the part of the painting's width that stands in the middle of the page.
     */
    fun DrawScope.crown(crownTop: Float, zoom: Float = 1f, center: Float = .5f) {
        drawRect(SKY, colorFilter = grade)
        val width = size.width * zoom
        painting(left = size.width / 2f - width * center, top = crownTop - heightAt(width) * CROWN, width = width)
    }

    /** The foot of the tree and the flowers, standing on the lower edge. */
    fun DrawScope.meadow() {
        painting(left = 0f, top = size.height - heightAt(size.width), width = size.width)
        drawRect(Brush.verticalGradient(0f to paper, .46f to paper.copy(alpha = 0f)))
    }

    /** Darkens the sky down to [until], so light words on it read at 4.5 to 1 and more in every theme, and lets go of it by [gone]. */
    fun DrawScope.veil(strength: Float, until: Float, gone: Float) =
        drawRect(Brush.verticalGradient(0f to VEIL.copy(alpha = strength), until / gone to VEIL.copy(alpha = strength * .93f), 1f to VEIL.copy(alpha = 0f), endY = gone))

    /** The picture becomes the paper between [from] and [to]. */
    fun DrawScope.fade(from: Float, to: Float) = drawRect(Brush.verticalGradient(listOf(paper.copy(alpha = 0f), paper), startY = from, endY = to))

    private fun heightAt(width: Float) = width * picture.height / picture.width

    // The tree stands at the end of the lines, so it is mirrored where they run from right to left and the words keep the open sky.
    private fun DrawScope.painting(left: Float, top: Float, width: Float) = scale(if (mirrored) -1f else 1f, 1f) {
        drawImage(
            picture, dstOffset = IntOffset(left.roundToInt(), top.roundToInt()), dstSize = IntSize(width.roundToInt(), heightAt(width).roundToInt()),
            colorFilter = grade, filterQuality = FilterQuality.Medium,
        )
    }

    companion object {
        /** What is written on the sky, in every theme. */
        val INK = Color(0xFFFFFAEC)

        // Where the leaves begin, as a share of the painting's height.
        private const val CROWN = .385f

        // The upper edge of the painting.
        private val SKY = Color(0xFF3D5471)
        private val VEIL = Color(0xFF0C1C32)
    }
}

@Composable
internal fun rememberOliveTree(): OliveTree {
    val picture = imageResource(Res.drawable.thanks_olive_tree)
    val colors = QuranTheme.colors
    val mirrored = LocalLayoutDirection.current == LayoutDirection.Rtl
    return remember(picture, colors, mirrored) { OliveTree(picture, colors.background, colors.isDark, mirrored) }
}

/** How much of the tree shows under the words on the sky, and how tall the meadow is: they grow with the [page], and stop where a wide window would be all tree. */
internal fun treeRoom(page: Dp): Dp = (page * .88f).coerceIn(280.dp, 460.dp)

internal fun meadowRoom(page: Dp): Dp = (page * .85f).coerceAtMost(440.dp)

// Two thirds of the light, a little less color, a little more contrast.
private val LATER = ColorFilter.colorMatrix(
    ColorMatrix().apply {
        setToSaturation(.92f)
        val contrast = 1.06f
        for (row in 0..2) {
            for (column in 0..2) this[row, column] = this[row, column] * .66f * contrast
            this[row, 4] = 127.5f * (1f - contrast)
        }
    },
)
