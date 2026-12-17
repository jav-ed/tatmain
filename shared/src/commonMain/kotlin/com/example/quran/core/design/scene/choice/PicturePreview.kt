package com.example.quran.core.design.scene.choice

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.scene.Scene
import com.example.quran.core.design.scene.SceneLook
import com.example.quran.core.design.scene.SceneBackdrop
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.core.design.scene.sceneLook
import com.example.quran.core.design.scene.shownSky

/**
 * The shape of a phone held upright, width to height. A part of a picture is drawn from a picture of this shape, as the home is, so its land stands to the sun and the sky as it does on the home
 * (a wider picture has its land taller against the sky).
 */
internal const val PHONE_RATIO = 0.46f

/**
 * A scene in small, drawn by the same code as the home with the sky and the moon of this moment, so a choice shows what the home would look like now. It has no words, so nothing keeps clear
 * of them, and it stands still: the small pictures of the choices never move. A change of the hour or of the choice shows at once ([sceneLook]). A [veiled] picture has the veil the home
 * lays under its words; a window onto a part of a picture has no words, and its part may lie where the veil is.
 */
@Composable
internal fun PicturePreview(scene: Scene, sky: SkyNow, modifier: Modifier = Modifier, corner: Dp = 14.dp, veiled: Boolean = true) {
    Box(modifier.clip(RoundedCornerShape(corner)).background(QuranTheme.colors.background)) {
        // The sky, the veil and the place of the sun are chosen here exactly as the home chooses them.
        val shown = shownSky(scene, sky.moment)
        val look = sceneLook(scene.picture, shown, wordsBottom = 0f, atOnce = true)
        SceneBackdrop(scene, shown, sky.moon, if (veiled) look else SceneLook(look.ink, look.inkQuiet, look.background, look.barsDark, veil = null), wordsBottom = 0f, animate = false, card = true)
    }
}
