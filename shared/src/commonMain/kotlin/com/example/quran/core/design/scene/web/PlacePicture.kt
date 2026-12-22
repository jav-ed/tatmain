package com.example.quran.core.design.scene.web

import com.example.quran.core.design.scene.web.flag.FlagLayout
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.example.quran.core.scene.web.LocalPlaces
import com.example.quran.core.scene.web.WebPlace
import kotlinx.coroutines.CancellationException

/**
 * A website background behind the home (owner, 2026-12-18: the home offers the adhan's backgrounds too): its scene shader over the frame that fits the screen, with a shade under the
 * prayer line where a bright floor stands ([HOME_SHADE_AT_LINE]); its sky is dark behind the date, so the date needs none. A [card] among the choices shows the small still copy.
 * Nothing shows until the picture is read, and a frame that no longer decodes shows nothing while the catalogue offers it again. The adhan's screens draw these backgrounds
 * themselves, under their own shades (ListeningStage).
 */
@Composable
internal fun PlacePicture(place: WebPlace, moving: Boolean, card: Boolean, behindText: Boolean) {
    val shelf = LocalPlaces.current
    check(place in shelf.ready) { "The background ${place.pack} is drawn before it is on the phone; a page draws a choice through HomeSettings.drawableWith" }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val portrait = card || maxHeight >= maxWidth
        val image by key(place, portrait, card) {
            produceState<ImageBitmap?>(null, shelf) {
                value = try {
                    if (card) shelf.still(place) else shelf.frame(place, portrait)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    // A frame that no longer reads: the shelf reported it to the catalogue, which offers the background again.
                    null
                }
            }
        }
        val shown = image ?: return@BoxWithConstraints
        if (card) {
            val (x, y) = place.focus(portrait = true)
            Image(shown, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = BiasAlignment(x * 2f - 1f, y * 2f - 1f))
            return@BoxWithConstraints
        }
        key(place, portrait) { WebScene(place.pack, shown, moving, FlagLayout.Full, behindText) }
        if (!behindText) Spacer(Modifier.fillMaxSize().drawWithCache {
            val shade = Brush.verticalGradient(.60f to Color.Transparent, .80f to Dusk.lake.copy(alpha = HOME_SHADE_AT_LINE), 1f to Dusk.lake.copy(alpha = .85f))
            onDrawBehind { drawRect(shade) }
        })
    }
}

/** The plain sky: the night of the adhan's screen, which needs no download (on the home since 2026-12-18). */
@Composable
internal fun PlainSkyLook() {
    Spacer(Modifier.fillMaxSize().drawWithCache {
        val sky = Brush.verticalGradient(listOf(Dusk.sky, Dusk.lake))
        onDrawBehind { drawRect(sky) }
    })
}
