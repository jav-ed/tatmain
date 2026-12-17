@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.example.quran.feature.home.settings.picture

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.scene.SceneCamera
import com.example.quran.core.scene.ScenePicture
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PreviewGesturesTest {
    @Test
    fun waterAndDraggingLeaveTheControlsAlone() = preview(ScenePicture.Stillwater) {
        tap(150f, 410f)
        assertEquals(0, toggles)
        tap(8f, 512f) // On the bank.
        assertEquals(1, toggles)
        dragRight()
        assertTrue(camera.position() > .5f)
        assertEquals(1, toggles)
        tap(150f, 110f)
        assertEquals(2, toggles)
    }

    @Test
    fun reducedMotionKeepsTheCameraStillAndWaterStillRecognizesATap() = preview(ScenePicture.Stillwater, reduced = true) {
        dragRight()
        assertEquals(0f, camera.position())
        tap(150f, 410f)
        assertEquals(0, toggles)
        tap(150f, 110f)
        assertEquals(1, toggles)
    }

    @Test
    fun dryGroundJustTogglesControls() = preview(ScenePicture.Dunes) {
        tap(150f, 410f)
        assertEquals(1, toggles)
    }

    private fun preview(picture: ScenePicture, reduced: Boolean = false, check: Surface.() -> Unit) {
        val surface = Surface()
        val window = ImageComposeScene(300, 600, Density(1f), LayoutDirection.Ltr) {
            CompositionLocalProvider(LocalSystemReducesMotion provides reduced) {
                Box(Modifier.fillMaxSize()) {
                    PreviewGestures(picture, paused = false, controls = true, { surface.toggles++ }) { surface.camera = it }
                }
            }
        }
        try {
            surface.window = window
            window.render(0L).close()
            window.render(16_000_000L).close()
            surface.check()
        } finally {
            window.close()
        }
    }

    private class Surface {
        lateinit var window: ImageComposeScene
        lateinit var camera: SceneCamera
        var toggles = 0

        private fun event(kind: PointerEventType, x: Float, y: Float) {
            window.sendPointerEvent(kind, Offset(x, y), type = PointerType.Touch)
        }

        fun tap(x: Float, y: Float) {
            event(PointerEventType.Press, x, y)
            event(PointerEventType.Release, x, y)
        }

        fun dragRight() {
            event(PointerEventType.Press, 40f, 300f)
            repeat(10) { event(PointerEventType.Move, 60f + 20f * it, 300f) }
            event(PointerEventType.Release, 240f, 300f)
        }
    }
}
