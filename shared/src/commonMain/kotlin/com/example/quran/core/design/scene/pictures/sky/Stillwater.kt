package com.example.quran.core.design.scene.pictures.sky

import com.example.quran.core.design.scene.SceneCamera
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.quran.core.design.motion.canvas.cacheStrip
import com.example.quran.core.design.motion.canvas.breeze
import com.example.quran.core.design.scene.stillwater.Highlights
import com.example.quran.core.design.motion.canvas.Parallax
import com.example.quran.core.design.scene.stillwater.LakeLights
import com.example.quran.core.design.scene.light.BodyPath
import com.example.quran.core.design.scene.light.bodyX
import com.example.quran.core.design.scene.pictures.SkyScene
import com.example.quran.core.design.scene.pictures.skyGround
import com.example.quran.core.design.scene.stillwater.HORIZON
import com.example.quran.core.design.scene.stillwater.LakeLandscape
import com.example.quran.core.design.scene.stillwater.Light
import com.example.quran.core.design.scene.time.Body
import com.example.quran.core.design.scene.time.SkyTone

private const val BASIN_TOP = .36f

internal val STILLWATER_SCENE = SkyScene(
    horizon = HORIZON,
    path = BodyPath(base = .48f, apex = .351f, frontBase = .452f),
    ground = skyGround(HORIZON, underPrayerLine = { it.lakeLight().deep },
        subject = { it.lakeLight().ink }, subjectTop = .30f),
    land = { tone, body, time, swaying, view -> StillwaterLand(tone, body, time, swaying, view) },
    cutShare = .19f,
)

internal fun SkyTone.lakeSky(): SkyTone {
    if (this === SkyTone.Unset) return this
    val light = lakeLight()
    return SkyTone(light.zenith, light.rim, light.distant, light.near, light.sun, night, lit,
        maxOf(stars, (1f - light.day) * .22f), middle = light.sky, lowerSky = light.haze)
}

// At dawn and dusk the land is half lit. Unknown time has no reflection and a cool, muted shore.
internal fun SkyTone.lakeLight(): Light {
    val hour = (2f * (1f - lit)).coerceAtMost(1f) + night
    return Light(hour.coerceIn(0f, 2f), if (this === SkyTone.Unset) 1f else cloudCover)
}

@Composable
private fun StillwaterLand(tone: SkyTone, body: Body?, time: FloatState, swaying: Boolean, view: SceneCamera) {
    val light = remember(tone) { tone.lakeLight() }
    Spacer(Modifier.fillMaxSize().drawWithCache {
        val landscape = LakeLandscape(size, quiet = true)
        val lights = LakeLights()
        // Read the live pan only inside onDrawBehind. A snapshot read here would invalidate all four strips.
        var camera = Parallax(0f, size.minDimension / 400f)
        val x = body?.let { bodyX(it.arc.share) * size.width }
        // The ambient picture keeps the detailed vector work out of the frame loop.
        // Each set of highlights travels at its own speed beneath the trees.
        val opacity = body?.opacity ?: 0f
        // Home lowers the ridges around the horizon. Start just above the highest distant peak.
        var basin = cacheStrip(BASIN_TOP) { landscape.basin(this, light, camera, x, opacity) }
        val marks = Highlights(
            cacheStrip(HORIZON) { landscape.glints(this, light, x, opacity * .70f, 0f) },
            cacheStrip(HORIZON) { landscape.glints(this, light, x, opacity * .46f, 2.3f) },
        )
        var trees = cacheStrip(.30f) { landscape.foreground(this, light, camera, 0f, 0f) }
        var cached = camera.position
        var settled = 0
        onDrawBehind {
            val t = time.floatValue
            // Render the ridges directly under a moving finger. Rebuild the two strips only at rest.
            val pan = view.position()
            if (pan != camera.position) {
                camera = Parallax(pan, size.minDimension / 400f)
                settled = 0
            } else if (cached != pan && ++settled == 3) {
                basin = cacheStrip(BASIN_TOP) { landscape.basin(this, light, camera, x, opacity) }
                trees = cacheStrip(.30f) { landscape.foreground(this, light, camera, 0f, 0f) }
                cached = pan
            }
            if (cached == pan) basin.draw(this) else landscape.basin(this, light, camera, x, opacity)
            marks.draw(this, t)
            val lean = if (swaying) .28f * breeze(t, .5f) else 0f
            view.water?.draw(this, size.height * HORIZON, light.sun)
            rotate(lean, Offset(size.width * .5f, size.height * .77f)) {
                if (cached == pan) trees.draw(this) else landscape.foreground(this, light, camera, 0f, 0f)
            }
            if (swaying && light.day < .9f) lights.draw(this, light, t, camera)
        }
    })
}
