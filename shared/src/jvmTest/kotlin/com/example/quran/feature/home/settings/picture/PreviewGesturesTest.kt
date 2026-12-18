@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.example.quran.feature.home.settings.picture

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.example.quran.core.scene.ScenePicture
import kotlin.test.Test
import kotlin.test.assertEquals

/** A tap on the preview shows or hides its controls; a drag does not, so letting go after one leaves them as they were. */
class PreviewGesturesTest {
    @Test
    fun aTapTogglesTheControlsAndADragLeavesThemAlone() = preview(ScenePicture.Dunes) {
        tap(150f, 410f)
        assertEquals(1, toggles)
        dragRight()
        assertEquals(1, toggles)
        tap(150f, 110f)
        assertEquals(2, toggles)
    }

    private fun preview(picture: ScenePicture, check: Surface.() -> Unit) {
        val surface = Surface()
        val window = ImageComposeScene(300, 600, Density(1f), LayoutDirection.Ltr) {
            Box(Modifier.fillMaxSize()) {
                PreviewGestures(picture, controls = true, { surface.toggles++ }) {}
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
