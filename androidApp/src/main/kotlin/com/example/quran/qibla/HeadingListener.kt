package com.example.quran.qibla

import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.os.SystemClock
import android.view.Surface
import androidx.activity.ComponentActivity
import com.example.quran.core.prayer.qibla.CompassReading
import com.example.quran.core.prayer.qibla.CompassReading.Issue
import com.example.quran.core.prayer.qibla.CompassGuard
import com.example.quran.core.prayer.qibla.headingErrorDegrees
import com.example.quran.core.prayer.qibla.turnTo
import kotlin.math.abs
import kotlin.math.sqrt

private const val FRESH_NANOS = 2_000_000_000L

internal class HeadingListener(
    private val activity: ComponentActivity,
    private val earth: GeomagneticField,
    private val emit: (CompassReading) -> Unit,
) : SensorEventListener, DisplayManager.DisplayListener {
    private val matrix = FloatArray(9)
    private val screen = FloatArray(9)
    private val orientation = FloatArray(3)
    private val guard = CompassGuard()
    private var fieldStrength = 0.0
    private var displayed: CompassReading.Heading? = null
    private var fieldReliable = false
    private var fieldTime = 0L
    private var rotationTime = 0L
    private var started = SystemClock.elapsedRealtimeNanos()
    private var closed = false
    private var filtered: Double? = null
    private var rotation = activity.window.decorView.display?.rotation

    // A half-turn can change the screen axes without recreating the Activity.
    override fun onDisplayAdded(displayId: Int) = Unit
    override fun onDisplayRemoved(displayId: Int) = onDisplayChanged(displayId)
    override fun onDisplayChanged(displayId: Int) {
        if (!closed) refreshAxes()
    }

    private fun refreshAxes(): Int? {
        val current = activity.window.decorView.display?.rotation
        if (rotation != current) {
            rotation = current
            started = SystemClock.elapsedRealtimeNanos()
            rotationTime = 0L
            fieldTime = 0L
            stop(Issue.Starting)
        }
        return current
    }

    fun close() {
        // Ignore callbacks already queued when the activity paused or the user switched to the diagram.
        closed = true
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit

    fun checkFreshness() {
        if (closed) return
        val now = SystemClock.elapsedRealtimeNanos()
        if (now - started > FRESH_NANOS && now - minOf(fieldTime, rotationTime) > FRESH_NANOS) {
            stop(guard.stale())
        }
    }

    private fun stop(reason: Issue) {
        filtered = null
        displayed = null
        emit(reason)
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (closed) return
        val display = refreshAxes() ?: return stop(guard.stale())
        val now = SystemClock.elapsedRealtimeNanos()
        // Only a new pair from this subscription and screen orientation can restore a turn.
        if (event.timestamp < started || now - event.timestamp > FRESH_NANOS) return
        val values = event.values
        if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
            if (event.timestamp <= fieldTime) return
            fieldTime = event.timestamp
            val (x, y, z) = values
            // Sensor readings are microtesla. Android's field model reports nanotesla.
            fieldStrength = sqrt(x*x + y*y + z*z).toDouble() * 1000.0
            fieldReliable = event.accuracy >= SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM
            return
        }
        if (event.timestamp <= rotationTime) return
        rotationTime = event.timestamp
        if (fieldTime == 0L || now - fieldTime > FRESH_NANOS) return
        SensorManager.getRotationMatrixFromVector(matrix, values)
        val (x, y) = when (display) {
            Surface.ROTATION_0 -> SensorManager.AXIS_X to SensorManager.AXIS_Y
            Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
            Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
            Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
            else -> error("Unknown display rotation $display while finding the Qibla")
        }
        check(SensorManager.remapCoordinateSystem(matrix, x, y, screen)) { "Cannot map compass to screen rotation $display" }
        val error = headingErrorDegrees(values.getOrNull(4))
        val reliable = fieldReliable && event.accuracy >= SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM
        val fieldRatio = fieldStrength / earth.fieldStrength
        guard.check(now, screen[8].toDouble(), fieldRatio, reliable, error)?.let { return stop(it) }
        val azimuth = SensorManager.getOrientation(screen, orientation)[0]
        val heading = Math.toDegrees(azimuth.toDouble()) + earth.declination
        if (!heading.isFinite()) return stop(Issue.Uncertain)
        val previous = filtered
        val angle = if (previous == null) heading else previous + turnTo(previous, heading) * 0.38
        filtered = angle.mod(360.0)
        val next = CompassReading.Heading(angle.mod(360.0), error)
        val last = displayed
        // Ignore sub-degree noise when the phone is resting. Always deliver changes in accuracy.
        if (last != null && abs(turnTo(last.northDegrees, next.northDegrees)) < 0.5 &&
            last.errorDegrees == next.errorDegrees) return
        displayed = next
        emit(next)
    }
}
