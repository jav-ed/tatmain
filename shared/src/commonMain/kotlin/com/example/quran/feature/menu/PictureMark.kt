package com.example.quran.feature.menu

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.layout.ControlStyle
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

internal val PORTRAIT_SIDE = 28.dp

/** The still includes space around the cap and hands. Seat the cropped shirt on the bottom edge. */
@Composable
internal fun PictureMark(picture: DrawableResource) {
    Image(
        painter = painterResource(picture),
        contentDescription = null,
        alignment = Alignment.BottomCenter,
        contentScale = ContentScale.Fit,
        modifier = Modifier.size(PORTRAIT_SIDE).clip(ControlStyle.inline),
    )
}
