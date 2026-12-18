package com.example.quran.feature.prayer.adhan.player

import com.example.quran.core.design.scene.web.Dusk
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.core.design.scene.WithAtmosphere
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.theme.SystemBarsFor
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.home.HomeSettings
import com.example.quran.core.scene.web.LocalPlaces
import com.example.quran.core.scene.web.WebPlace
import com.example.quran.core.prayer.adhan.look.AdhanLook
import com.example.quran.core.scene.painted.readyPlaces
import com.example.quran.core.design.scene.web.flag.FlagLayout
import com.example.quran.core.design.scene.web.WebScene
import kotlinx.coroutines.CancellationException

internal data class AdhanScene(val center: DownloadCenter?, val look: AdhanLook, val home: HomeSettings, val sky: SkyNow)

/**
 * One edge-to-edge surface for a call, the editor and a voice: the adhan's background from the list it shares with the home (owner, 2026-12-18), or the home's while the adhan has none of its
 * own or its own is not on the phone. A website background is drawn here under the adhan's own shades; every other picture through the home's renderer. Keep decoding out of the playback clock.
 */
@Composable
internal fun AdhanStage(
    scene: AdhanScene, quiet: Boolean = false, running: Boolean = true, modifier: Modifier = Modifier,
    flag: FlagLayout = FlagLayout.Full, content: @Composable BoxScope.() -> Unit,
) {
    SystemBarsFor(true)
    val (_, look, home, sky) = scene
    val choices = look.sceneOf(home, readyPlaces())
    val place = choices.picture.place
    val shelf = LocalPlaces.current
    val shadeStrength by animateFloatAsState(if (quiet) 0f else 1f, motionSpec(if (quiet) Motion.TRAVEL_MILLIS else Motion.STANDARD_MILLIS))
    BoxWithConstraints(modifier.fillMaxSize().background(Dusk.sky)) {
        val portrait = maxHeight > maxWidth
        val extended = isLargeText() || maxWidth < Spacing.narrowScreenBelow
        if (place == null) PaintedStage(choices, sky.moment, sky.moon, running)
        else key(place, portrait) {
            val image by produceState<ImageBitmap?>(null) {
                value = try {
                    shelf.frame(place, portrait)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    // A frame that no longer reads: the shelf reported it to the catalogue, which offers the background again.
                    null
                }
            }
            val shown = choices.sceneShown(LocalSystemReducesMotion.current)
            WithAtmosphere(shown) {
                image?.let { WebScene(place.pack, it, running && shown.moves, flag) }
            }
        }
        // A permanent veil protects the words. Only the extra shade beneath controls fades away.
        Spacer(Modifier.fillMaxSize().drawWithCache {
            val ink = Dusk.lake
            // Al-Aqsa needs contrast behind the words without tinting the flag or the stone below.
            if (place?.aqsa == true) {
                val shade = Brush.radialGradient(listOf(Color(0xb5090f2b), Color.Transparent),
                    center = androidx.compose.ui.geometry.Offset(size.width * (if (portrait) .52f else .60f), size.height * (if (portrait) .48f else .37f)),
                    radius = minOf(size.width * .8f, size.height * (if (portrait) .46f else .70f)))
                // Wrapped translations can cross the bright horizon on compact or enlarged layouts.
                val horizon = if (!extended) null else Brush.verticalGradient(
                    .30f to Color.Transparent, .57f to ink.copy(alpha = .46f),
                    .77f to ink.copy(alpha = .70f), 1f to Color.Transparent)
                return@drawWithCache onDrawBehind {
                    drawRect(shade)
                    if (horizon != null) drawRect(horizon)
                }
            }
            val bright = place == null || place !in DARK_SKIES
            val contrast = if (bright) .68f else .32f
            val skyShade = Brush.verticalGradient(
                0f to ink.copy(alpha = if (bright) .42f else .26f),
                .24f to ink.copy(alpha = if (bright) .25f else .22f),
                .39f to ink.copy(alpha = contrast), .53f to ink.copy(alpha = contrast),
                .72f to ink.copy(alpha = .08f), 1f to ink.copy(alpha = .14f),
            )
            onDrawBehind { drawRect(skyShade) }
        })
        Spacer(Modifier.fillMaxSize().graphicsLayer { alpha = shadeStrength }.drawWithCache {
            val shade = Brush.verticalGradient(
                0f to Dusk.lake.copy(alpha = .4f), .38f to Color.Transparent,
                (if (portrait) .60f else .42f) to Color.Transparent,
                .79f to Dusk.lake.copy(alpha = .78f), 1f to Dusk.lake,
            )
            onDrawBehind { drawRect(shade) }
        })
        content()
    }
}

private val DARK_SKIES = setOf(WebPlace.Dusk, WebPlace.Fjord, WebPlace.Java)
