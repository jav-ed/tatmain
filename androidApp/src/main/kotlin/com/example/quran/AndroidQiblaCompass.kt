package com.example.quran

import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import android.view.Surface
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.qibla.CompassReading
import com.example.quran.core.prayer.qibla.CompassReading.Issue
import com.example.quran.core.prayer.qibla.QiblaCompass
import com.example.quran.core.prayer.qibla.CompassGuard
import com.example.quran.core.prayer.qibla.turnTo
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlin.math.abs
import kotlin.math.sqrt

/** Screen-relative azimuth. The game rotation vector has no north reference and cannot be used. */
class AndroidQiblaCompass(private val activity: ComponentActivity) : QiblaCompass {
    override fun readings(place: Coordinates): Flow<CompassReading> = channelFlow {
        val manager = activity.getSystemService(SensorManager::class.java)
        val rotation = manager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val magnet = manager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        if (manager == null || rotation == null || magnet == null) {
            send(Issue.Unavailable)
            return@channelFlow
        }
        activity.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val earth = GeomagneticField(place.latitude.toFloat(), place.longitude.toFloat(), 0f, System.currentTimeMillis())
            val listener = HeadingListener(activity, earth) { trySend(it) }
            try {
                if (!manager.registerListener(listener, magnet, SensorManager.SENSOR_DELAY_UI) ||
                    !manager.registerListener(listener, rotation, SensorManager.SENSOR_DELAY_UI)) {
                    send(Issue.Unavailable)
                    return@repeatOnLifecycle
                }
                while (isActive) {
                    delay(500)
                    listener.checkFreshness()
                }
            } finally {
                manager.unregisterListener(listener)
                trySend(Issue.Starting)
            }
        }
    }.conflate().distinctUntilChanged()
}

private const val FRESH_NANOS = 2_000_000_000L

private class HeadingListener(
    private val activity: ComponentActivity,
    private val earth: GeomagneticField,
    private val emit: (CompassReading) -> Unit,
) : SensorEventListener {
    private val matrix = FloatArray(9)
    private val screen = FloatArray(9)
    private val orientation = FloatArray(3)
    private val guard = CompassGuard()
    private var fieldStrength = 0.0
    private var displayed: CompassReading.Heading? = null
    private var fieldReliable = false
    private var fieldTime = 0L
    private var rotationTime = 0L
    private val started = SystemClock.elapsedRealtimeNanos()
    private var filtered: Double? = null
    private var previousRotation = -1

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit

    fun checkFreshness() {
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
        val now = SystemClock.elapsedRealtimeNanos()
        if (now - event.timestamp > FRESH_NANOS) return
        val values = event.values
        if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
            fieldTime = event.timestamp
            val (x, y, z) = values
            // Sensor readings are microtesla. Android's field model reports nanotesla.
            fieldStrength = sqrt(x*x + y*y + z*z).toDouble() * 1000.0
            fieldReliable = event.accuracy >= SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM
            return
        }
        rotationTime = event.timestamp
        if (fieldTime == 0L || now - fieldTime > FRESH_NANOS) return
        SensorManager.getRotationMatrixFromVector(matrix, values)
        val display = activity.window.decorView.display?.rotation ?: return stop(guard.stale())
        val (x, y) = when (display) {
            Surface.ROTATION_0 -> SensorManager.AXIS_X to SensorManager.AXIS_Y
            Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
            Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
            Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
            else -> error("Unknown display rotation $display while finding the Qibla")
        }
        check(SensorManager.remapCoordinateSystem(matrix, x, y, screen)) { "Cannot map compass to screen rotation $display" }
        // Android reports -1 when the rotation vector has no angular error estimate.
        val error = values.getOrNull(4)?.takeIf { it.isFinite() && it >= 0f }?.let { Math.toDegrees(it.toDouble()) }
        val reliable = fieldReliable && event.accuracy >= SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM
        val fieldRatio = fieldStrength / earth.fieldStrength
        guard.check(now, screen[8].toDouble(), fieldRatio, reliable, error)?.let { return stop(it) }
        val azimuth = SensorManager.getOrientation(screen, orientation)[0]
        val heading = Math.toDegrees(azimuth.toDouble()) + earth.declination
        if (!heading.isFinite()) return stop(Issue.Uncertain)
        val previous = filtered?.takeIf { display == previousRotation }
        val angle = if (previous == null) heading else previous + turnTo(previous, heading) * 0.38
        filtered = angle.mod(360.0)
        previousRotation = display
        val next = CompassReading.Heading(angle.mod(360.0), error)
        val last = displayed
        // Ignore sub-degree noise when the phone is resting. Always deliver changes in accuracy.
        if (last != null && abs(turnTo(last.northDegrees, next.northDegrees)) < 0.5 &&
            last.errorDegrees == next.errorDegrees) return
        displayed = next
        emit(next)
    }
}
