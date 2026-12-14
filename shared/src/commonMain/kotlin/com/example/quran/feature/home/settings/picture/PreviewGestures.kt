package com.example.quran.feature.home.settings.picture

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.toSize
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.motion.canvas.Parallax
import com.example.quran.core.design.motion.canvas.RipplePlayback
import com.example.quran.core.design.scene.SceneCamera
import com.example.quran.core.design.scene.WaterSurface
import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.scene.drawing.LocalDrawings

/** This layer sits below the controls. A drag consumes the tap, leaving both chrome and weather alone. */
@Composable
internal fun BoxScope.PreviewGestures(
    picture: ScenePicture,
    paused: Boolean,
    controls: Boolean,
    toggleControls: () -> Unit,
    render: @Composable (SceneCamera) -> Unit,
) {
    val reduced = LocalSystemReducesMotion.current
    val canPan = picture.hasSky && !reduced
    val drawing = picture.drawing?.let { LocalDrawings.current[it] }
    val surface = remember(picture, drawing) { WaterSurface.of(picture, drawing) }
    val rings = remember(surface) { surface?.let { RipplePlayback() } }
    rings?.Play(paused, reduced)
    var pan by rememberSaveable(picture) { mutableFloatStateOf(0f) }
    val camera = remember(canPan, rings) { SceneCamera(rings) { if (canPan) pan else 0f } }
    render(camera)

    val toggle by rememberUpdatedState(toggleControls)
    var viewport by remember { mutableStateOf(Size.Zero) }
    fun splash(point: Offset): Boolean {
        val water = surface?.point(point, viewport, camera.position()) ?: return false
        checkNotNull(rings).tap(water.x, water.y, paused || reduced)
        return true
    }
    // Even a fixed camera must consume drags so the tap detector does not toggle the controls on release.
    val drag = Modifier.pointerInput(camera) {
        detectDragGestures { event, delta ->
            event.consume()
            if (canPan) pan = Parallax.drag(pan, delta, size.toSize(), verticalWeight = .65f)
        }
    }
    Box(Modifier.matchParentSize().onSizeChanged { viewport = it.toSize() }
        .then(drag)
        .pointerInput(camera, paused, reduced) {
            detectTapGestures { if (!splash(it)) toggle() }
        }
        .semantics {
            contentDescription = picture.label
            onClick(if (controls) "Hide preview controls" else "Show preview controls") { toggle(); true }
            customActions = buildList {
                if (canPan) {
                    if (pan > -1f) add(CustomAccessibilityAction("Pan left") { pan = (pan - .5f).coerceAtLeast(-1f); true })
                    if (pan < 1f) add(CustomAccessibilityAction("Pan right") { pan = (pan + .5f).coerceAtMost(1f); true })
                    if (pan != 0f) add(CustomAccessibilityAction("Center scene") { pan = 0f; true })
                }
                if (surface != null) {
                    val point = Offset(viewport.width * .5f, viewport.height * if (picture == ScenePicture.Coast) .82f else .69f)
                    if (surface.point(point, viewport, camera.position()) != null) {
                        add(CustomAccessibilityAction("Ripple the water") { splash(point) })
                    }
                }
            }
        })
}
