package com.example.quran.core.design.scene.pictures.painted

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.core.calendar.MoonShape
import com.example.quran.core.scene.SceneMovement
import com.example.quran.core.scene.painted.LocalPainted
import com.example.quran.core.scene.painted.PaintedLandscape
import com.example.quran.core.scene.painted.PaintedImages

/** The movements a painted landscape's shader draws itself; the app's other movements fall over the painting. */
internal val PAINTED_WEATHER = setOf(SceneMovement.Breeze, SceneMovement.Rain)

/**
 * A painted landscape of ours (owner, 2026-12-17) in the hour of [hour] (SkyMoment.paintedHour) and the weather of [movement]: on a phone its shader
 * draws the light, the wind and the rain over the painting; a [card] among the choices shows the shader's still frame in the same hour and weather,
 * as the small pictures never move. Nothing shows until both images are read, and a file that changed on the phone shows nothing while
 * the download center takes it off the phone and offers it again.
 */
@Composable
internal fun PaintedPicture(landscape: PaintedLandscape, hour: Float, moon: MoonShape, movement: SceneMovement, moving: Boolean, card: Boolean) {
    val shelf = LocalPainted.current
    val images by produceState<PaintedImages?>(null, landscape, shelf) {
        value = try {
            shelf.images(landscape)
        } catch (changed: DownloadFailure.ChangedAtSource) {
            null
        }
    }
    val shown = images ?: return
    val weather = when (movement) {
        SceneMovement.Breeze -> 1f
        SceneMovement.Rain -> 2f
        else -> 0f
    }
    val light = PaintedLight(hour, weather, moon)
    if (card) return PaintedCard(landscape, shown, light)
    PaintedSurface(landscape, shown, light, moving && movement != SceneMovement.None)
}

/**
 * What a painted landscape is drawn in: the [hour] (SkyMoment.paintedHour), the [weather] (0 clear, 1 breeze, 2 the scene's own: rain, showers, dust)
 * and the moon of the month, which only the Moon's shader reads (its true phase, as the drawn moon has it).
 */
internal data class PaintedLight(val hour: Float, val weather: Float, val moon: MoonShape)

/** The painting with its shader where the platform has OpenGL ES (Android), else the painting alone. */
@Composable
internal expect fun PaintedSurface(landscape: PaintedLandscape, images: PaintedImages, light: PaintedLight, moving: Boolean)

/** One still frame of the shader for a card of the choices, where the platform has OpenGL ES; else the painting alone. */
@Composable
internal expect fun PaintedCard(landscape: PaintedLandscape, images: PaintedImages, light: PaintedLight)
