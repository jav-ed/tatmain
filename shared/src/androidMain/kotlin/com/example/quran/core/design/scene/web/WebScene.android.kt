package com.example.quran.core.design.scene.web

import com.example.quran.core.design.scene.web.flag.FlagLayout
import com.example.quran.core.design.scene.web.flag.flagRoom
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.AndroidEmbeddedExternalSurface
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.gl.FULL_PACE
import com.example.quran.core.design.gl.GlThread
import com.example.quran.core.design.gl.HALF_PACE
import com.example.quran.core.design.scene.LocalAtmosphere
import com.example.quran.core.design.scene.web.gl.SceneRenderer
import com.example.quran.core.design.scene.web.SceneFile
import com.example.quran.core.scene.web.WebPlace
import com.example.quran.core.design.scene.web.loadSceneFile
import kotlinx.coroutines.flow.combine

/**
 * The website's scene on OpenGL ES 3, in a TextureView-backed surface so it fades and slides with the sheets around it.
 * The painting shows as a plain Image until the scene's first frame is on screen, so opening never flashes empty.
 */
@Composable
internal actual fun WebScene(pack: String, image: ImageBitmap, moving: Boolean, flag: FlagLayout, halfPace: Boolean) {
    val place = WebPlace.of(pack)
        ?: error("The background $pack has no scene of Tatmain_Web in the app; run Code/Development/Design/Web_Scenes/import_into_app.py")
    val scene by produceState<SceneFile?>(null, place) { value = loadSceneFile(place.file) }
    var drawn by remember(pack, image) { mutableStateOf(false) }
    if (!drawn) Image(image, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    val data = scene ?: return
    // A stage in the background, or a reader who removed animations, holds the scene still.
    val visible by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val atmosphere by rememberUpdatedState(LocalAtmosphere.current)
    val running by rememberUpdatedState(moving && !LocalSystemReducesMotion.current && visible.isAtLeast(Lifecycle.State.STARTED))
    val density = LocalDensity.current
    val smallestRoom = with(density) { Spacing.xl.toPx() }
    key(pack, image) {
        val painting = remember(image) { drawable(image.asAndroidBitmap()) }
        AndroidEmbeddedExternalSurface(Modifier.fillMaxSize(), isOpaque = true) {
            onSurface { surface, width, height ->
                val main = Handler(Looper.getMainLooper())
                val thread = GlThread("Adhan scene ${place.file}", surface, if (halfPace) HALF_PACE else FULL_PACE, onFirstFrame = { main.post { drawn = true } }) {
                    SceneRenderer(place, data, painting, density.density)
                }
                thread.resize(width, height)
                var size by mutableStateOf(width to height)
                surface.onChanged { w, h ->
                    size = w to h
                    thread.resize(w, h)
                }
                surface.onDestroyed { thread.stop() }
                snapshotFlow { running to atmosphere }.combine(snapshotFlow { flagRoom(flag, size.first.toFloat(), size.second.toFloat(), smallestRoom) }) { on, room -> on to room }
                    .collect { (on, room) ->
                        thread.moving(on.first, on.second)
                        thread.update { it.hoist = room }
                    }
            }
        }
    }
}

// GL uploads only software pixels; a painting decoded into graphics memory is copied once.
private fun drawable(bitmap: Bitmap): Bitmap =
    if (bitmap.config == Bitmap.Config.ARGB_8888) bitmap else bitmap.copy(Bitmap.Config.ARGB_8888, false)
        ?: error("The adhan painting (${bitmap.width}×${bitmap.height}, ${bitmap.config}) could not be copied for OpenGL")
