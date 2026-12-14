package com.javedab.motionlab

import android.content.Context
import android.view.Choreographer
import android.view.TextureView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.filament.Renderer
import com.google.android.filament.utils.ModelViewer
import java.nio.ByteBuffer
import kotlin.math.*

private class JournalView(context: Context, bytes: ByteArray) : TextureView(context), Choreographer.FrameCallback {
    // ModelViewer owns the engine and destroys it on view detach.
    private val viewer = ModelViewer(textureView = this, manipulator = null)
    private val clock = Choreographer.getInstance()
    private var remaining = 20
    private var position = 0f
    private var yaw = 0f
    private var requested = false

    init {
        viewer.autoPlayAnimations = false
        viewer.loadModelGlb(ByteBuffer.allocateDirect(bytes.size).apply { put(bytes); rewind() })
        val animator = checkNotNull(viewer.animator) { "Filament rejected journal.glb" }
        check(animator.animationCount == 1 && animator.getAnimationName(0) == "Open") {
            "Expected one Blender action named Open in journal.glb"
        }
        viewer.renderer.clearOptions = Renderer.ClearOptions().apply {
            clear = true
            clearColor = doubleArrayOf(.016, .046, .052, 1.0)
        }
        val lights = viewer.engine.lightManager
        lights.setIntensity(lights.getInstance(viewer.light), 112_000f)
        lights.setDirection(lights.getInstance(viewer.light), .4f, -1f, -.35f)
        viewer.cameraFocalLength = 42f
    }

    fun seek(t: Float, turn: Float) {
        if (position == t && yaw == turn) return
        position = t
        yaw = turn
        remaining = max(remaining, 3)
        requestFrame()
    }

    private fun requestFrame() {
        if (requested || !isAttachedToWindow || !isShown) return
        requested = true
        clock.postFrameCallback(this)
    }

    override fun doFrame(nanos: Long) {
        requested = false
        if (!isAttachedToWindow || !isShown) return
        val animator = checkNotNull(viewer.animator)
        animator.applyAnimation(0, animator.getAnimationDuration(0) * position)
        animator.updateBoneMatrices()
        val open = .5 - .5 * cos(position * 2 * PI)
        val center = -.69 + .59 * open
        val angle = yaw.toDouble() - .36
        viewer.camera.lookAt(
            center + 2.95 * sin(angle), 5.12 + .5 * open, 2.95 * cos(angle),
            center, .20 + .36 * sin(PI * open), 0.0, 0.0, 1.0, 0.0
        )
        if (viewer.render(nanos)) remaining--
        if (remaining > 0 || viewer.progress < 1f) requestFrame()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility == VISIBLE && isAttachedToWindow) {
            remaining = 10
            requestFrame()
        }
    }

    override fun onDetachedFromWindow() {
        clock.removeFrameCallback(this)
        super.onDetachedFromWindow()
    }
}

@Composable
fun Journal(art: Artwork, time: State<Float>, yaw: Float, modifier: Modifier) {
    AndroidView(
        factory = { JournalView(it, art.journal) }, modifier = modifier,
        update = { it.seek(time.value, yaw) }
    )
}
