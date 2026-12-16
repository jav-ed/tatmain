package com.example.quran.core.design.scene

import com.example.quran.core.design.gestures.FingerDirection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SceneCameraTest {
    @Test
    fun pageTravelMovesOnlyTheLayerAndTracksReversal() {
        var direction: FingerDirection? = null
        var progress = 0f
        val camera = SceneCamera.following({ direction }, { progress })
        for (way in FingerDirection.entries) {
            direction = way
            progress = 1f
            val travel = way.along(camera.horizontal(), camera.vertical())
            assertTrue(travel > 0f)
            assertEquals(0f, camera.position())
            progress = .5f
            assertEquals(travel / 2, way.along(camera.horizontal(), camera.vertical()))
            progress = 0f
            assertTrue(camera.horizontal() == 0f && camera.vertical() == 0f)
        }
    }
}
