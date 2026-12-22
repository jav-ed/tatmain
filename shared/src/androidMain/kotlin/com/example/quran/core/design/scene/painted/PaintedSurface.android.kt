package com.example.quran.core.design.scene.painted

import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.AndroidEmbeddedExternalSurface
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.layout.ContentScale
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.example.quran.core.design.gl.FULL_PACE
import com.example.quran.core.design.gl.GlThread
import com.example.quran.core.design.gl.HALF_PACE
import com.example.quran.core.design.scene.LocalAtmosphere
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.scene.painted.PaintedImages
import com.example.quran.core.scene.painted.PaintedLandscape
import kotlinx.coroutines.flow.combine
import kotlin.math.roundToInt

/**
 * The painted landscape on OpenGL ES 3, in a TextureView-backed surface so it fades and slides with the views around it (the adhan player's way,
 * core/design/gl). The painting shows as a plain Image until the shader's first frame is on screen, so opening never flashes empty.
 */
@Composable
internal actual fun PaintedSurface(landscape: PaintedLandscape, images: PaintedImages, light: PaintedLight, moving: Boolean, halfPace: Boolean) {
    val shaders = rememberShaders(landscape)
    var drawn by remember(landscape, images) { mutableStateOf(false) }
    if (!drawn) images.painting?.let { Image(it, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
    val (vertex, fragment) = shaders?.let { it.vertex to it.fragment } ?: return
    // A Home in the background, or a reader who removed animations, holds the picture still.
    val visible by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val atmosphere by rememberUpdatedState(LocalAtmosphere.current)
    val running by rememberUpdatedState(moving && !LocalSystemReducesMotion.current && visible.isAtLeast(Lifecycle.State.STARTED))
    val shownLight by rememberUpdatedState(light)
    key(landscape, images) {
        val painting = remember(images) { images.painting?.let { uploadable(it, landscape) } }
        val guide = remember(images) { images.guide?.let { uploadable(it, landscape) } }
        AndroidEmbeddedExternalSurface(Modifier.fillMaxSize(), isOpaque = true) {
            onSurface { surface, width, height ->
                val main = Handler(Looper.getMainLooper())
                val thread = GlThread("Home landscape ${landscape.id}", surface, if (halfPace) HALF_PACE else FULL_PACE, onFirstFrame = { main.post { drawn = true } }) {
                    PaintedRenderer(landscape, vertex, fragment, painting, guide)
                }
                thread.resize(width, height)
                surface.onChanged { w, h -> thread.resize(w, h) }
                surface.onDestroyed { thread.stop() }
                snapshotFlow { running to atmosphere }.combine(snapshotFlow { shownLight }) { on, shown -> on to shown }.collect { (on, shown) ->
                    thread.moving(on.first, on.second)
                    thread.update { it.light = shown }
                }
            }
        }
    }
}

/** A card of the choices: the shader's still frame at the card's size, in the card's hour and weather; nothing until it is drawn (a few ms). */
@Composable
internal actual fun PaintedCard(landscape: PaintedLandscape, images: PaintedImages, light: PaintedLight) {
    val shaders = rememberShaders(landscape)
    var size by remember { mutableStateOf(IntSize.Zero) }
    // The last still stays while the next is drawn, so a change of the hour never blinks.
    var still by remember(landscape) { mutableStateOf<ImageBitmap?>(null) }
    // The light moves slowly: a new still every few minutes of the hour is enough for a card.
    val shown = light.copy(hour = (light.hour * HOUR_STEPS).roundToInt() / HOUR_STEPS)
    LaunchedEffect(landscape, images, shaders, size, shown) {
        val sources = shaders ?: return@LaunchedEffect
        if (size.width == 0 || size.height == 0) return@LaunchedEffect
        still = PaintedStills.render(landscape, images, sources, shown, size.width, size.height).asImageBitmap()
    }
    Box(Modifier.fillMaxSize().onSizeChanged { size = it }) {
        still?.let { Image(it, contentDescription = null, modifier = Modifier.fillMaxSize()) }
    }
}

private const val HOUR_STEPS = 20f
