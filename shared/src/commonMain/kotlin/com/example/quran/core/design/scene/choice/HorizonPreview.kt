package com.example.quran.core.design.scene.choice

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.quran.core.scene.BodyPlace
import com.example.quran.core.scene.Scene
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.core.design.scene.light.BodyPath
import com.example.quran.core.design.scene.light.bodyX
import com.example.quran.core.design.scene.pictures.skyScene
import com.example.quran.core.design.scene.time.Arc
import com.example.quran.core.design.scene.time.SkyMoment
import com.example.quran.core.design.scene.time.SkyTone
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

// In front of the land a sun fades in over the first 7 % of its path, so it stands whole from there: the window shows it at 8 %, in the sky over the land. Behind the land it shows the sun where the
// land of the picture cuts it in half ([com.example.quran.core.design.scene.pictures.SkyScene.cutShare]). The two are not the same moment of the path, as the two places are not the same path.
private const val FRONT_SHARE = 0.08f

// Dawn, whatever the hour of the reader is, so the difference can be seen at any time of the day.
private fun demoMoment(place: BodyPlace, cutShare: Float): SkyMoment =
    SkyMoment(SkyTone.Dawn, sun = Arc(if (place == BodyPlace.InFront) FRONT_SHARE else cutShare), moon = null, dayShare = 0.27f)

// The picture is drawn at the shape of a phone held upright (PHONE_RATIO), and this many times as wide as the window, so the sun is large enough to see how the land stands to it.
private const val ZOOM = 1.25f

/** The shape of the window of a card: a little wider than tall, so the horizon has room on both sides of the sun and the sun in front stands in the sky over it. */
internal const val HORIZON_RATIO = 1.3f

// How high (a share of the height of the picture, from the top) the middle of the sun stands at [share] of the path that rises from [foot] to the top of the path.
private fun sunHeight(foot: Float, path: BodyPath, share: Float): Float = foot - (foot - path.apex) * sin(PI.toFloat() * share)

/**
 * A window onto the horizon of the picture of [scene], drawn by the same code as the home, at dawn with the sun just up and where the scene puts the sun and the moon ([Scene.place]): behind
 * the land the sun is cut by it; in front it stands whole above it. It shows what "behind" and "in front" mean, which no word does as clearly. The scene must be a picture with a sky, and it
 * stands still. The [sky] gives the moon and the day, which the window does not use for anything else.
 */
@Composable
internal fun HorizonPreview(scene: Scene, sky: SkyNow, modifier: Modifier = Modifier, corner: Dp = CARD_CORNER) {
    val drawn = scene.picture.skyScene()
    val path = drawn.path
    // Both cards show the same window, centred between the sun behind the land and the sun in front of it, so both places stand inside it whatever the picture is.
    val focusY = (sunHeight(path.base, path, drawn.cutShare) + sunHeight(path.frontBase, path, FRONT_SHARE)) / 2
    val focusX = bodyX((drawn.cutShare + FRONT_SHARE) / 2)
    val demo = SkyNow(demoMoment(scene.place, drawn.cutShare), sky.moon, sky.day)
    Box(modifier.clip(RoundedCornerShape(corner))) {
        PicturePreview(
            scene, demo,
            Modifier.layout { measurable, constraints ->
                // The picture is larger than the window and is placed so that the suns stand in its middle, never so far that the edge of the picture shows inside the window.
                val width = (constraints.maxWidth * ZOOM).roundToInt()
                val height = (width / PHONE_RATIO).roundToInt()
                val picture = measurable.measure(Constraints.fixed(width, height))
                val x = (constraints.maxWidth / 2f - width * focusX).roundToInt().coerceIn(constraints.maxWidth - width, 0)
                val y = (constraints.maxHeight / 2f - height * focusY).roundToInt().coerceIn(constraints.maxHeight - height, 0)
                layout(constraints.maxWidth, constraints.maxHeight) { picture.place(x, y) }
            },
            corner = 0.dp,
            veiled = false,
        )
    }
}
