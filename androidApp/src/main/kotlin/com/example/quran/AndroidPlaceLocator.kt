package com.example.quran

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.provider.Settings
import android.os.Build
import android.os.CancellationSignal
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.util.Consumer
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.flowWithLifecycle
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.place.LocationSwitches
import com.example.quran.core.prayer.place.LocationSwitches.Gps
import com.example.quran.core.prayer.place.LocateProblem
import com.example.quran.core.prayer.place.LocateResult
import com.example.quran.core.prayer.place.PlaceLocator
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * One reading of the phone's approximate place for "Use my place" (feature Z7), made with the platform's own LocationManager: no library and no Google Play Services. The app
 * asks for the approximate permission only (ACCESS_COARSE_LOCATION, never the exact one and never in the background, PrivacyClaimTest holds that), so the sources are the
 * fused provider (Android 12 and newer) and the network place, never GPS. Like [BackupFileChooser] it must be made while the activity is being created, because the activity
 * wants to know its result handler before it starts. A turn of the phone while the question is open loses that answer, and the reader taps the button again.
 */
class AndroidPlaceLocator(private val activity: ComponentActivity) : PlaceLocator {
    // The answer to the question that is open now: the permission was given or not.
    private var answer: CompletableDeferred<Boolean>? = null

    private val question = activity.registerForActivityResult(ActivityResultContracts.RequestPermission()) { answer?.complete(it) }

    private val manager = checkNotNull(activity.getSystemService(LocationManager::class.java)) { "Android location service missing" }

    override val switches = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                trySend(readSwitches())
            }
        }
        val filter = IntentFilter(LocationManager.MODE_CHANGED_ACTION).apply {
            addAction(LocationManager.PROVIDERS_CHANGED_ACTION)
        }
        ContextCompat.registerReceiver(activity, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        trySend(readSwitches())
        awaitClose { activity.unregisterReceiver(receiver) }
    }.flowWithLifecycle(activity.lifecycle, Lifecycle.State.RESUMED).distinctUntilChanged()

    private fun readSwitches(): LocationSwitches {
        val enabled = LocationManagerCompat.isLocationEnabled(manager)
        val gps = when {
            !LocationManagerCompat.hasProvider(manager, LocationManager.GPS_PROVIDER) -> Gps.Unavailable
            enabled && manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> Gps.Enabled
            else -> Gps.Disabled
        }
        return LocationSwitches(enabled, gps, hasPermission())
    }

    override val openPermissionSettings: () -> Unit = {
        val uri = Uri.fromParts("package", activity.packageName, null)
        activity.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri))
    }

    override val openLocationSettings: () -> Unit = {
        activity.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
    }

    override suspend fun locate(): LocateResult {
        if (!LocationManagerCompat.isLocationEnabled(manager)) return LocateResult.Failed(LocateProblem.LocationOff)
        if (!hasPermission()) {
            if (!ask()) {
                // After a first no the phone still shows the question next time (rationale), after a refusal for good it does not.
                val blocked = !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.ACCESS_COARSE_LOCATION)
                return LocateResult.Failed(if (blocked) LocateProblem.PermissionBlocked else LocateProblem.PermissionDenied)
            }
        }
        if (!LocationManagerCompat.isLocationEnabled(manager)) return LocateResult.Failed(LocateProblem.LocationOff)
        val provider = sources().firstOrNull(manager::isProviderEnabled) ?: return LocateResult.Failed(LocateProblem.NoSource)
        return try {
            val reading = withTimeoutOrNull(TIMEOUT_MILLIS) { read(provider) }
            if (reading == null || SystemClock.elapsedRealtimeNanos() - reading.elapsedRealtimeNanos !in 0L..60_000_000_000L) {
                LocateResult.Failed(LocateProblem.TimedOut)
            } else {
                LocateResult.Found(Coordinates(reading.latitude, reading.longitude), reading.accuracy.toDouble().takeIf { reading.hasAccuracy() })
            }
        } catch (revoked: SecurityException) {
            // The reader took the permission away between the question and the reading.
            LocateResult.Failed(LocateProblem.PermissionDenied)
        }
    }

    private fun hasPermission() = ContextCompat.checkSelfPermission(activity, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    // The question of the phone. The result handler gives the answer to whoever waits.
    private suspend fun ask(): Boolean {
        val pending = CompletableDeferred<Boolean>()
        answer = pending
        question.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        return pending.await()
    }

    // The sources the approximate permission reaches, the better one first. GPS is not among them: asking it needs the exact permission.
    private fun sources(): List<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) listOf(LocationManager.FUSED_PROVIDER, LocationManager.NETWORK_PROVIDER) else listOf(LocationManager.NETWORK_PROVIDER)

    // One fix from the source, null when it could not give one. Cancelling the coroutine (the time ran out) cancels the request at the phone too.
    private suspend fun read(provider: String): Location? = suspendCancellableCoroutine { continuation ->
        val signal = CancellationSignal()
        continuation.invokeOnCancellation { signal.cancel() }
        LocationManagerCompat.getCurrentLocation(manager, provider, signal, ContextCompat.getMainExecutor(activity), Consumer { location ->
            continuation.resume(location)
        })
    }

    private companion object {
        const val TIMEOUT_MILLIS = 20_000L
    }
}
