package com.example.quran.feature.prayer.adhan.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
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
import androidx.compose.ui.layout.ContentScale
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.core.design.theme.SystemBarsFor
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.PackState
import com.example.quran.core.home.HomeSettings
import com.example.quran.core.prayer.adhan.background.PlayerBackgrounds
import com.example.quran.core.prayer.adhan.look.AdhanLook
import com.example.quran.core.scene.drawing.LocalDrawings
import kotlinx.coroutines.CancellationException

/** These inks belong to the illustrated night sky, independently of the library's paper theme. */
internal object Dusk {
    val sky = Color(0xFF022128)
    val lake = Color(0xFF00171E)
    val ink = Color(0xFFFFFAF0)
    val line = Color(0xFFD4E3E4)
    val quiet = Color(0xFFC2D8D8)
    val gold = Color(0xFFFFDA90)
}

/** Only user-initiated screens request art. The call always reads local state, even on first launch. */
@Composable
internal fun RequestPresets(center: DownloadCenter) {
    val policy = center.policy?.state?.collectAsState()?.value
    LaunchedEffect(center, policy) { center.backgrounds?.open(center) }
}

internal data class AdhanScene(val center: DownloadCenter?, val look: AdhanLook, val home: HomeSettings, val sky: SkyNow)

/** One edge-to-edge surface for a call, the editor and a voice. Keep decoding out of the playback clock. */
@Composable
internal fun AdhanStage(
    scene: AdhanScene, quiet: Boolean = false, running: Boolean = true, modifier: Modifier = Modifier,
    compactFlag: Boolean = false, content: @Composable BoxScope.() -> Unit,
) {
    SystemBarsFor(true)
    val (center, look, home, sky) = scene
    val art = center?.backgrounds
    val chosen = art?.selection?.collectAsState()?.value
    val states = center?.states?.collectAsState()
    val installed by remember(chosen, center) { derivedStateOf { chosen != null && states?.value?.get(chosen) == PackState.Ready } }
    val pack = if (installed) center?.packsByKind?.get(AssetKind.Background)?.singleOrNull { it.id == chosen } else null
    val custom = art == null || chosen == PlayerBackgrounds.CUSTOM
    val shadeStrength by animateFloatAsState(if (quiet) 0f else 1f, motionSpec(if (quiet) Motion.TRAVEL_MILLIS else Motion.STANDARD_MILLIS))
    BoxWithConstraints(modifier.fillMaxSize().background(Dusk.sky)) {
        val portrait = maxHeight > maxWidth
        val extended = isLargeText() || maxWidth < Spacing.narrowScreenBelow
        if (custom) CustomScene(look.sceneOf(home, LocalDrawings.current.keys), sky.moment, sky.moon, running)
        if (art != null && pack != null) key(pack.id, portrait) {
            val image by produceState<ImageBitmap?>(null) {
                try {
                    value = art.bitmap(pack, portrait)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    art.reportUnreadable(pack, failure)
                }
            }
            image?.let {
                Image(it, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                LandscapeLight(pack.id, running && look.animatePresets, compactFlag)
            }
        }
        // A permanent veil protects the words. Only the extra shade beneath controls fades away.
        Spacer(Modifier.fillMaxSize().drawWithCache {
            val ink = Dusk.lake
            // Al-Aqsa needs contrast behind the words without tinting the flag or the stone below.
            if (chosen?.startsWith("background:aqsa") == true && installed) {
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
            val bright = custom || chosen !in DARK_SKIES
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

private val DARK_SKIES = setOf("background:dusk", "background:fjord", "background:java")
