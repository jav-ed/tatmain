package com.example.quran.feature.menu

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.theme.QuranTheme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

internal val PORTRAIT_SIDE = 34.dp

/** The still includes space around the cap and hands. Seat the cropped shirt on the bottom edge. */
@Composable
internal fun PictureMark(picture: DrawableResource) {
    Image(
        painter = painterResource(picture),
        contentDescription = null,
        alignment = Alignment.BottomCenter,
        contentScale = ContentScale.Fit,
        modifier = Modifier.size(PORTRAIT_SIDE).clip(ControlStyle.inline)
            .background(QuranTheme.colors.accent.copy(alpha = PORTRAIT_WASH)),
    )
}

private const val PORTRAIT_WASH = .15f
