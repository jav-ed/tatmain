package com.example.quran.core.design.signature

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.example.quran.core.design.signature.art.*
import com.example.quran.core.design.signature.art.dawn.DawnTerrain
import com.example.quran.core.design.signature.art.dawn.dawn
import com.example.quran.core.design.signature.art.garden.garden
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import com.example.quran.core.design.marks.tatmain.DROP_ANCHOR_FRACTION
import com.example.quran.core.design.marks.tatmain.TatmainDrop

private const val WIDTH = 400f
private const val HEIGHT = 354f
internal const val SIGNATURE_ASPECT = WIDTH / HEIGHT
internal const val SIGNATURE_SECONDS = 7f

/** The drawing and the mark use one coordinate space. Time is read only in draw and layer callbacks. */
@Composable
internal fun SignatureArtwork(
    scene: WelcomeScene,
    modifier: Modifier = Modifier,
    seconds: () -> Float
) {
    Box(modifier.aspectRatio(SIGNATURE_ASPECT), contentAlignment = Alignment.Center) {
        val terrain = if (scene == WelcomeScene.Dawn) remember { DawnTerrain() } else null
        Canvas(Modifier.matchParentSize()) {
            val t = seconds()
            scale(size.width / WIDTH, pivot = Offset.Zero) {
                clipRect(0f, 0f, WIDTH, HEIGHT) {
                    when (scene) {
                        WelcomeScene.Water -> water(t)
                        WelcomeScene.Garden -> garden(t)
                        WelcomeScene.Dawn -> dawn(t, checkNotNull(terrain))
                    }
                }
            }
        }
        val mark = if (scene == WelcomeScene.Dawn) 64f else 76f
        val ink = when (scene) {
            WelcomeScene.Water -> hex(0xffedc2)
            WelcomeScene.Garden -> hex(0x075853)
            WelcomeScene.Dawn -> hex(0xfff8de)
        }
        TatmainDrop(ink, Modifier.fillMaxWidth(mark / WIDTH).aspectRatio(1f).graphicsLayer {
            val t = seconds()
            val reveal = when (scene) {
                WelcomeScene.Water -> ease(t, 2.1f, 3.8f)
                WelcomeScene.Garden -> ease(t, 1.15f, 3.55f)
                WelcomeScene.Dawn -> ease(t, 3.35f, 5.25f)
            }
            val dot = when (scene) {
                WelcomeScene.Water -> mix(232f, 151f, ease(t, 1.63f, 3.25f))
                WelcomeScene.Garden -> 172f
                WelcomeScene.Dawn -> 131f
            }
            alpha = reveal
            scaleX = if (scene == WelcomeScene.Dawn) 1f else .82f + .18f * reveal
            scaleY = scaleX
            translationY =
                (dot - HEIGHT / 2 - mark * scaleY * (DROP_ANCHOR_FRACTION - .5f)) * size.width / mark
        })
    }
}
