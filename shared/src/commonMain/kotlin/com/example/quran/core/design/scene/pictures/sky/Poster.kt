package com.example.quran.core.design.scene.pictures.sky

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import com.example.quran.core.design.scene.light.BodyPath
import com.example.quran.core.design.scene.light.BodyStyle
import com.example.quran.core.design.scene.light.SHEET_HEIGHT
import com.example.quran.core.design.scene.light.bandAt
import com.example.quran.core.design.scene.pictures.PictureGround
import com.example.quran.core.design.scene.pictures.SkyScene
import com.example.quran.core.design.scene.pictures.ellipse
import com.example.quran.core.design.scene.pictures.onSheet
import com.example.quran.core.design.scene.time.SkyTone

/** The horizon of the poster as a share of the height: the sun and the moon rise from here, behind the first hill. */
internal const val POSTER_HORIZON = 280f / SHEET_HEIGHT

private val POSTER_PATH = BodyPath(base = POSTER_HORIZON, apex = 0.4f, frontBase = 222f / SHEET_HEIGHT)

// The words stand on the flat bands of the sky; the prayer line stands on the nearest hill.
internal val POSTER_GROUND = PictureGround(behind = { tone, share -> tone.bandAt(share) }, underPrayerLine = { tone -> tone.nearLand })

// A flat picture: bands for a sky and flat discs for the sun and the moon, with nothing blended anywhere. Its path starts on the horizon itself, not under the land, and the first hill rises a little
// over it, so the sun is half behind the hill a little further up its path than for the pictures whose path starts under the land.
internal val POSTER_SCENE = SkyScene(
    POSTER_HORIZON, POSTER_PATH, POSTER_GROUND, land = { tone, _, _, _ -> PosterLand(tone) }, banded = true, bodyStyle = BodyStyle.Flat, cutShare = 0.03f,
)

/** The land of the picture "Poster": two wide flat hills, the far one lighter than the near one, each one ellipse. */
@Composable
internal fun PosterLand(tone: SkyTone, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize()) {
        onSheet(POSTER_HORIZON, 280f) {
            ellipse(tone.farLand, Offset(90f, 351f), 171f, 85.8f)
            // A thin cut edge separates the two overlapping paper shapes.
            ellipse(tone.horizon, Offset(144f, 390f), 162f, 79.4f)
            ellipse(tone.nearLand, Offset(144f, 390f), 162f, 78f)
        }
    }
}
