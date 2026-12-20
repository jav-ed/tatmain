package com.example.quran.qibla

import android.app.Application
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorManager
import android.hardware.SensorEventListener
import android.os.Looper
import android.os.SystemClock
import android.view.Surface
import androidx.activity.ComponentActivity
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.qibla.CompassReading
import com.example.quran.core.prayer.qibla.CompassReading.Issue
import com.example.quran.core.prayer.qibla.turnTo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowSensorManager
import org.robolectric.shadows.SensorEventBuilder
import org.robolectric.shadows.SensorBuilder
import java.time.Duration

@Implements(SensorManager::class)
class TestSensors : ShadowSensorManager() {
    var rejectRotation = false
    var registeredMagnet = false

    @Implementation
    public override fun registerListener(listener: SensorEventListener, sensor: Sensor, rate: Int): Boolean {
        if (rejectRotation && sensor.type == Sensor.TYPE_ROTATION_VECTOR) return false
        return super.registerListener(listener, sensor, rate).also {
            if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD) registeredMagnet = it
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, shadows = [TestSensors::class])
class AndroidQiblaCompassTest {
    private val host = Robolectric.buildActivity(ComponentActivity::class.java).setup()
    private val activity = host.get()
    private val manager = shadowOf(activity.getSystemService(SensorManager::class.java)!!)
    private val loop = shadowOf(Looper.getMainLooper())
    private val magnet = SensorBuilder.newBuilder().setType(Sensor.TYPE_MAGNETIC_FIELD).build()
    private val rotation = SensorBuilder.newBuilder().setType(Sensor.TYPE_ROTATION_VECTOR).build()
    private val place = Coordinates(52.524, 13.411)
    private val earth = GeomagneticField(place.latitude.toFloat(), place.longitude.toFloat(), 0f, System.currentTimeMillis())
    private val readings = mutableListOf<CompassReading>()

    private fun start() = AndroidQiblaCompass(activity).readings(place)
        .onEach { readings += it }.launchIn(CoroutineScope(Dispatchers.Main.immediate)).also { loop.idle() }

    @After fun close() {
        host.pause().stop().destroy()
        loop.idle()
        assertTrue(manager.listeners.isEmpty())
    }

    @Test fun eitherMissingSensorMeansDiagramOnly() {
        for (sensor in listOf(magnet, rotation)) {
            manager.addSensor(sensor)
            val job = start()
            assertEquals(Issue.Unavailable, readings.last())
            assertTrue(manager.listeners.isEmpty())
            job.cancel()
            loop.idle()
            manager.removeSensor(sensor)
        }
    }

    @Test
    fun aPartialStartReleasesTheMagnetometer() {
        manager.addSensor(magnet)
        manager.addSensor(rotation)
        (manager as TestSensors).rejectRotation = true
        start()
        assertTrue(manager.registeredMagnet)
        assertEquals(Issue.StartFailed, readings.last())
        assertTrue(manager.listeners.isEmpty())
    }

    @Test fun rejectedStartRemainsRetryableAndResumeResubscribes() {
        manager.addSensor(magnet)
        manager.addSensor(rotation)
        manager.setForceListenersToFail(true)
        start()
        assertEquals(Issue.StartFailed, readings.last())
        assertTrue(manager.listeners.isEmpty())
        host.pause()
        manager.setForceListenersToFail(false)
        host.resume()
        loop.idle()
        assertEquals(Issue.Starting, readings.last())
        val listener = manager.listeners.distinct().single()
        assertTrue(manager.hasListener(listener, magnet))
        assertTrue(manager.hasListener(listener, rotation))
        loop.idleFor(Duration.ofMillis(2600))
        assertEquals(Issue.Stale, readings.last())
    }

    @Test fun pauseAndCancellationRejectQueuedEventsAndRequireFreshSamples() {
        manager.addSensor(magnet)
        manager.addSensor(rotation)
        val job = start()
        val old = manager.listeners.distinct().single()
        val previous = SystemClock.elapsedRealtimeNanos()
        old.onSensorChanged(field(previous))
        old.onSensorChanged(north(previous))
        loop.idle()
        assertTrue(readings.last() is CompassReading.Heading)
        host.pause()
        loop.idle()
        assertTrue(manager.listeners.isEmpty())
        assertEquals(Issue.Starting, readings.last())
        loop.idleFor(Duration.ofMillis(50))
        host.resume()
        loop.idle()
        val fresh = manager.listeners.distinct().single()
        assertNotSame(old, fresh)
        val now = SystemClock.elapsedRealtimeNanos()
        old.onSensorChanged(field(now))
        old.onSensorChanged(north(now))
        fresh.onSensorChanged(field(previous))
        fresh.onSensorChanged(north(previous))
        loop.idle()
        assertEquals(Issue.Starting, readings.last())
        fresh.onSensorChanged(field(now))
        fresh.onSensorChanged(north(now))
        loop.idle()
        assertTrue(readings.last() is CompassReading.Heading)
        job.cancel()
        loop.idle()
        assertTrue(manager.listeners.isEmpty())
    }

    // Same physical orientation, four different top edges. A rotation must invalidate the old filtered turn.
    @Test fun displayChangesInvalidateTheHeadingAndRemapAllFourAxes() {
        manager.addSensor(magnet)
        manager.addSensor(rotation)
        start()
        val listener = manager.listeners.distinct().single()
        val display = activity.window.decorView.display
        val initial = display.rotation
        for (angle in listOf(Surface.ROTATION_0, Surface.ROTATION_90, Surface.ROTATION_270, Surface.ROTATION_180)) {
            shadowOf(display).setRotation(angle)
            loop.idle()
            assertEquals(Issue.Starting, readings.last())
            loop.idleFor(Duration.ofMillis(20))
            val now = SystemClock.elapsedRealtimeNanos()
            listener.onSensorChanged(north(now))
            loop.idle()
            assertEquals(Issue.Starting, readings.last())
            listener.onSensorChanged(field(now))
            loop.idleFor(Duration.ofMillis(20))
            listener.onSensorChanged(north(SystemClock.elapsedRealtimeNanos(), if (angle == 0) -1f else .1f))
            loop.idle()
            val heading = readings.last() as CompassReading.Heading
            assertEquals(0.0, turnTo(90.0 * angle + earth.declination, heading.northDegrees), .01)
            if (angle == 0) assertNull(heading.errorDegrees) else assertNotNull(heading.errorDegrees)
        }
        shadowOf(display).setRotation(initial)
    }

    private fun field(time: Long) = SensorEventBuilder.newBuilder(magnet, floatArrayOf(earth.fieldStrength / 1000f, 0f, 0f))
        .setTimestamp(time).setAccuracy(SensorManager.SENSOR_STATUS_ACCURACY_HIGH).build()

    private fun north(time: Long, error: Float = .1f) =
        SensorEventBuilder.newBuilder(rotation, floatArrayOf(0f, 0f, 0f, 1f, error))
            .setTimestamp(time).setAccuracy(SensorManager.SENSOR_STATUS_ACCURACY_HIGH).build()
}
