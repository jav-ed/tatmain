package com.example.quran.core.design.scene.light

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import com.example.quran.core.design.motion.canvas.Parallax
import com.example.quran.core.design.scene.pictures.sky.lakeLight
import com.example.quran.core.design.scene.stillwater.SkyLife
import com.example.quran.core.design.scene.time.SkyTone
import com.example.quran.core.scene.ScenePicture

/** Keep the flock below the date. A short band on the adhan screen can have too little sky for birds. */
@Composable
internal fun HorizonLayer(
    tone: SkyTone, time: FloatState, clearance: Float, horizon: Float, picture: ScenePicture, clouds: Boolean,
) {
    Spacer(Modifier.fillMaxSize().drawWithCache {
        val life = SkyLife(size)
        val light = tone.lakeLight()
        val camera = Parallax(0f, size.minDimension / 400f)
        val flight = maxOf(clearance + .020f, horizon * .61f)
        val shift = maxOf(clearance - .186f, (horizon - .57f) * .46f)
        val flock = picture == ScenePicture.Stillwater || picture == ScenePicture.Oasis ||
            picture == ScenePicture.Coast || picture == ScenePicture.Valley
        onDrawBehind {
            if (shift + .21f < horizon) {
                val seconds = time.floatValue
                life.draw(this, light, if (clouds) seconds * 1.65f else seconds, camera, 0f,
                    flight = flight, cloudShift = shift, birds = flock && flight < horizon - .085f)
            }
        }
    })
}
