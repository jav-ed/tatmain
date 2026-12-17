package com.javedab.motionlab.scenes

import android.os.SystemClock
import android.util.Log

/** Frame counters the screen shows; written on the drawing thread, read on the main thread. */
internal class FrameStats {
    private val created = SystemClock.uptimeMillis()
    @Volatile var frames = 0
        private set
    @Volatile var drawMillis = 0f
        private set
    @Volatile var lightSize = ""
        private set

    // The first frame is logged for Device_Checks/MotionLab/scenes.py, which reads it to time each way's start.
    // `script` is the part of `millis` spent in ported per-frame JavaScript (Al-Aqsa's cloth), zero elsewhere.
    fun drew(millis: Float, size: String, script: Float = 0f) {
        if (frames == 0) Log.i("WebScenes", "first frame after ${SystemClock.uptimeMillis() - created} ms: $size")
        frames++
        // The probe derives frames per second from these marks, since a bare screen shows no counter.
        if (frames % 150 == 0) Log.i("WebScenes", "frames $frames draw ${"%.2f".format(millis)} ms script ${"%.2f".format(script)} ms")
        drawMillis = millis
        lightSize = size
    }
}
