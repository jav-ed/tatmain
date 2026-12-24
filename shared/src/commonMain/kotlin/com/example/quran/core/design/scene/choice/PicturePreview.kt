package com.example.quran.core.design.scene.choice

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.scene.Scene
import com.example.quran.core.design.scene.SceneBackdrop
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.core.design.scene.shownSky

/**
 * The shape of a phone held upright, width to height. A part of a picture is drawn from a picture of this shape, as the home is, so its land stands to the sun and the sky as it does on the home
 * (a wider picture has its land taller against the sky).
 */
internal const val PHONE_RATIO = 0.46f

/**
 * A scene in small, drawn by the same code as the home with the sky and the moon of this moment, so a choice shows what the home would look like now. It has no words and it stands still:
 * the small pictures of the choices never move, and a painting shows one still frame of its shader. A change of the hour or of the choice shows at once.
 * [ground] shows until the picture is read: the page of the theme, or for words that stand on the picture already the color their ink was chosen for.
 */
@Composable
internal fun PicturePreview(scene: Scene, sky: SkyNow, modifier: Modifier = Modifier, corner: Dp = 14.dp, ground: Color = QuranTheme.colors.background) {
    Box(modifier.clip(RoundedCornerShape(corner)).background(ground)) {
        // The sky is chosen here exactly as the home chooses it.
        SceneBackdrop(scene, shownSky(scene, sky.moment), sky.moon, animate = false, card = true)
    }
}
