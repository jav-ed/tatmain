package com.example.quran.qibla

import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.qibla.CompassReading
import com.example.quran.core.prayer.qibla.CompassReading.Issue
import com.example.quran.core.prayer.qibla.QiblaCompass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive

/** Screen-relative azimuth. The game rotation vector has no north reference and cannot be used. */
class AndroidQiblaCompass(private val activity: ComponentActivity) : QiblaCompass {
    override fun readings(place: Coordinates): Flow<CompassReading> = channelFlow {
        activity.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val manager = activity.getSystemService(SensorManager::class.java)
            val displays = activity.getSystemService(DisplayManager::class.java)
            if (manager == null || displays == null) {
                send(Issue.StartFailed)
                return@repeatOnLifecycle
            }
            val rotation = manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            val magnet = manager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
            if (rotation == null || magnet == null) {
                send(Issue.Unavailable)
                return@repeatOnLifecycle
            }
            send(Issue.Starting)
            val earth = GeomagneticField(place.latitude.toFloat(), place.longitude.toFloat(), 0f, System.currentTimeMillis())
            val listener = HeadingListener(activity, earth) { trySend(it) }
            try {
                val started = try {
                    manager.registerListener(listener, magnet, SensorManager.SENSOR_DELAY_UI) &&
                        manager.registerListener(listener, rotation, SensorManager.SENSOR_DELAY_UI)
                } catch (_: SecurityException) {
                    // Android may refuse access to a sensor that is present.
                    false
                }
                if (!started) {
                    send(Issue.StartFailed)
                    return@repeatOnLifecycle
                }
                displays.registerDisplayListener(listener, null)
                while (isActive) {
                    delay(500)
                    listener.checkFreshness()
                }
            } finally {
                // A failed second registration still leaves the first listener active.
                listener.close()
                displays.unregisterDisplayListener(listener)
                manager.unregisterListener(listener)
                // Clear a paused heading, but never overwrite a failed start with a loading state.
                if (!isActive) trySend(Issue.Starting)
            }
        }
    }.flowOn(Dispatchers.Main.immediate).conflate().distinctUntilChanged()
}
