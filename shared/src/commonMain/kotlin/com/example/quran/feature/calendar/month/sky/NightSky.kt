package com.example.quran.feature.calendar.month.sky

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import kotlin.random.Random

/** The night at its top, where the bar of the page stands. */
internal val SKY_TOP = Color(0xFF07131F)

/** The inks on the night sky. The sky is night in every theme, so its words do not take the colors of the page. */
internal object SkyInk {
    val text = Color(0xFFF3EEDF)
    val quiet = text.copy(alpha = .78f)
    val gold = Color(0xFFE2C074)
}

/**
 * A still night sky behind [content]. In a dark theme it runs out into the page without an edge; on a light page it ends in the rounded foot of the picture on Overview.
 */
@Composable
internal fun NightSky(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val colors = QuranTheme.colors
    val stars = remember { Random(SKY_SEED).let { random -> List(STARS) { Star(random.nextFloat(), random.nextFloat(), SIZES.random(random), .25f + .6f * random.nextFloat()) } }.filterNot { it.x < WORDS_WIDTH && it.y > WORDS_TOP } }
    val shape = if (colors.isDark) Modifier else Modifier.clip(RoundedCornerShape(bottomStart = Spacing.xl, bottomEnd = Spacing.xl))
    val sky = if (colors.isDark) Brush.verticalGradient(0f to Color(0xFF050A16), .5f to Color(0xFF0B1A2A), 1f to colors.background)
    else Brush.verticalGradient(0f to SKY_TOP, .7f to Color(0xFF12324A), 1f to Color(0xFF1D4A5E))
    Box(
        modifier.then(shape).drawBehind {
            drawRect(sky)
            // The stars thin out towards the foot, where the page begins.
            stars.forEach { drawCircle(STARLIGHT, it.size.dp.toPx(), Offset(it.x * size.width, it.y * size.height), alpha = it.light * (1 - it.y)) }
        },
        content = content,
    )
}

private class Star(val x: Float, val y: Float, val size: Float, val light: Float)

private val STARLIGHT = Color(0xFFDCE6F5)
private val SIZES = listOf(.45f, .45f, .6f, .6f, .9f)
private const val STARS = 90

// Where the words stand there is no star: beside a word it reads as a full stop.
private const val WORDS_WIDTH = .72f
private const val WORDS_TOP = .2f

// A fixed seed: the same sky every time the page opens.
private const val SKY_SEED = 5
