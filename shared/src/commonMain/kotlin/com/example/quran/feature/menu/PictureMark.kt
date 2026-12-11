package com.example.quran.feature.menu

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.theme.QuranTheme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/**
 * A picture of the app's own at the start of a menu line, as a small portrait: a rounded square washed with the accent, the picture standing on its lower edge, a fine ring
 * like the reciters' faces have. The picture is a bust that is cut at the bottom, so the edge of the square is where it ends. It says nothing the line's name does not, so a
 * screen reader skips it.
 */
@Composable
internal fun PictureMark(picture: DrawableResource, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    val shape = RoundedCornerShape(SIDE * CORNER_OF_SIDE)
    Box(modifier.size(SIDE).clip(shape).background(lerp(colors.background, colors.accent, WASH)).border(RING_WIDTH, colors.ornament.copy(alpha = RING_ALPHA), shape)) {
        Image(painterResource(picture), contentDescription = null, contentScale = ContentScale.Fit, alignment = Alignment.BottomCenter, modifier = Modifier.fillMaxSize())
    }
}

// Wide enough for the hands, the crescent and the nose to read, and still lighter than a line of two rows: the line stays at its usual height.
private val SIDE = 34.dp
private const val CORNER_OF_SIDE = 0.22f
private const val WASH = 0.14f
private val RING_WIDTH = 1.dp
private const val RING_ALPHA = 0.55f
