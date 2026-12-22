package com.example.quran.core.design.backdrop.grove

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import com.example.quran.core.design.motion.canvas.rememberFrameSeconds
import com.example.quran.core.design.theme.QuranTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * The olive grove on the theme's paper (redrawn on the owner's word, 2026-12-22): two near branches with their olives, soft ones far behind them, and one breeze that travels through all of it
 * ([GroveWind]). It is an animation and no shader, because leaves are shapes that bend and turn; water and light are the shaders' part. While [animate] is false it stands still where it is and goes on from there.
 */
@Composable
internal fun OliveGroveBackdrop(animate: Boolean, modifier: Modifier = Modifier) {
    // The time is read while drawing, so a new picture redraws without composing anything.
    val seconds = rememberFrameSeconds(animate, preservePhase = true)
    val theme = QuranTheme.colors
    val colors = remember(theme) { GroveColors(theme) }
    val sprites = remember(colors) { LeafSprites(colors) }
    Spacer(modifier.fillMaxSize().drawWithCache {
        val corner = Offset(size.width * .92f, 0f)
        val glow = if (colors.isDark) .17f else .22f
        val sun = Brush.radialGradient(listOf(colors.sun.copy(alpha = glow), colors.sun.copy(alpha = 0f)), corner, size.maxDimension * .62f)
        onDrawBehind {
            // The still picture is a moment in a light breeze, not the hanging leaves of no wind at all.
            val now = seconds.floatValue + FIRST_MOMENT
            drawRect(sun, alpha = .85f + .15f * GroveWind.gust(now, .6f))
            val grove = GrovePen(this, colors, sprites, now)
            OLIVE_BRANCHES.forEach(grove::branch)
        }
    })
}

private const val FIRST_MOMENT = 4f

/** Draws the branches of one moment. All lengths are shares of [page], so the grove looks the same on every screen. */
private class GrovePen(private val scope: DrawScope, private val colors: GroveColors, private val sprites: LeafSprites, private val now: Float) {
    private val size = scope.size
    // On a wide screen the branches do not grow with its length, or a few leaves would fill it.
    private val page = minOf(size.maxDimension, size.minDimension * 2.2f)
    private val unit = page / 2340f

    fun branch(branch: OliveBranch) {
        val strength = when {
            !branch.isFar -> .62f + .38f * branch.depth
            colors.isDark -> .34f
            else -> .30f
        }
        grow(branch, branch.stem, branch.x * size.width, branch.y * size.height, branch.angle, branch.length, if (branch.isFar) 8f else 11f * branch.depth, STEM_GIVES, strength)
    }

    // Walks along a stem or a twig and lets every step give a little to the wind, the tip most and last.
    private fun grow(branch: OliveBranch, nodes: List<OliveNode>, fromX: Float, fromY: Float, fromAngle: Float, length: Float, width: Float, gives: Float, strength: Float) {
        val step = length * page / nodes.size
        var x = fromX
        var y = fromY
        var angle = fromAngle
        nodes.forEachIndexed { i, node ->
            val along = i.toFloat() / nodes.size
            val place = x / size.width
            if (i > 0) angle += node.turn + gives * (.35f + along) * GroveWind.push(now - along * .55f, place) / nodes.size
            for (twig in node.twigs) {
                val lean = twig.side * twig.spread + .08f * GroveWind.push(now - .3f, place)
                grow(branch, twig.nodes, x, y, angle + lean, twig.length, width * .5f, gives * 1.7f, strength)
            }
            val nextX = x + cos(angle) * step
            val nextY = y + sin(angle) * step
            if (i < nodes.lastIndex) scope.drawLine(colors.wood, Offset(x, y), Offset(nextX, nextY), maxOf(1.6f, width * (1f - .75f * along)) * unit, StrokeCap.Round, alpha = strength)
            node.fruit?.let { olive(branch, it, x, y, place, strength) }
            for (leaf in node.leaves) leaf(branch, leaf, x, y, angle, place, strength)
            x = nextX
            y = nextY
        }
    }

    private fun leaf(branch: OliveBranch, leaf: OliveLeaf, x: Float, y: Float, angle: Float, place: Float, strength: Float) {
        val push = GroveWind.push(now, place)
        val flutter = GroveWind.flutter(now, place, leaf)
        // The wind also rolls a leaf about its own length: it grows narrow, and some show their silver side.
        val roll = cos((leaf.tint - .5f) * 1.5f + push * .55f + flutter * 3f)
        val scale = branch.leaf * page * leaf.size / LeafSprites.LENGTH
        val turned = if (leaf.showsUnderside) ((TURNS_AT - roll) / TURNS_OVER).coerceIn(0f, 1f) else 0f
        scope.withTransform({
            translate(x, y)
            rotate(degrees(angle + leaf.side * leaf.spread + push * .06f * (if (leaf.side == 0) 1 else leaf.side) + flutter), Offset.Zero)
            scale(scale, scale * (.45f + .55f * abs(roll)), Offset.Zero)
        }) {
            // The one side fades over the other, so no leaf flashes from green to silver.
            if (turned < 1f) drawImage(sprites.of(leaf, turned = false, branch.isFar), -LeafSprites.STALK, alpha = strength)
            if (turned > 0f) drawImage(sprites.of(leaf, turned = true, branch.isFar), -LeafSprites.STALK, alpha = strength * turned)
        }
    }

    // An olive hangs straight down from its stalk, whatever way the twig grows, and swings a little after the wind.
    private fun olive(branch: OliveBranch, ripeness: Float, x: Float, y: Float, place: Float, strength: Float) {
        val radius = branch.leaf * page * .115f
        val swing = GroveWind.push(now - .35f, place) * .22f + sin(now * 2.2f + ripeness * 9f) * .05f * GroveWind.gust(now, place)
        val skin = lerp(colors.greenOlive, colors.ripeOlive, if (ripeness > .55f) 1f else ripeness * .6f)
        val shine = Brush.radialGradient(
            0f to lerp(skin, HIGHLIGHT, .45f), .35f to skin, 1f to lerp(skin, if (colors.isDark) colors.paper else SHADE, .5f),
            center = Offset(radius * 2.15f, radius * .3f), radius = radius * 1.7f,
        )
        scope.withTransform({
            translate(x, y)
            rotate(degrees(PI.toFloat() / 2f + swing), Offset.Zero)
        }) {
            drawLine(colors.wood, Offset.Zero, Offset(radius * 1.3f, 0f), 2.4f * unit, alpha = strength)
            drawOval(shine, Offset(radius * 1.15f, -radius * .95f), Size(radius * 2.7f, radius * 1.9f), alpha = strength)
        }
    }
}

private fun degrees(radians: Float): Float = radians * 180f / PI.toFloat()

private const val STEM_GIVES = .26f
private const val TURNS_AT = .97f
private const val TURNS_OVER = .10f
private val HIGHLIGHT = Color(0xFFFFFAE6)
private val SHADE = Color(0xFF1E1E14)
