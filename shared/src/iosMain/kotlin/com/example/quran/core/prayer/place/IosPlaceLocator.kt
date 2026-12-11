package com.example.quran.core.prayer.place

import com.example.quran.core.prayer.model.Coordinates
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import platform.CoreLocation.CLAuthorizationStatus
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLAuthorizationStatusNotDetermined
import platform.CoreLocation.kCLLocationAccuracyKilometer
import platform.Foundation.NSBundle
import platform.Foundation.NSError
import platform.darwin.NSObject

/**
 * One reading of the phone's approximate place for "Use my place" (feature Z7), made with CoreLocation and no library: the question of the phone about the place while the app
 * is in use, then one reading at the accuracy of a kilometre, which is all the prayer times need and what the phone can give without the exact place. Not built or run yet: there
 * is no Mac here, only the klib compile on Linux (Project_Manag/Docs/Azan/Prayer_Times/place_Sources.md). The delegate is made and driven on the main thread, where CoreLocation delivers.
 */
@OptIn(ExperimentalForeignApi::class)
class IosPlaceLocator : PlaceLocator {
    private val delegate = PlaceDelegate()

    override suspend fun locate(): LocateResult = withContext(Dispatchers.Main) {
        if (!CLLocationManager.locationServicesEnabled()) return@withContext LocateResult.Failed(LocateProblem.LocationOff)
        val status = delegate.status()
        if (status == kCLAuthorizationStatusNotDetermined) {
            // Without this text in Info.plist the phone shows no question and reports nothing, so the reader would wait for ever: a build mistake, not something to hide.
            checkNotNull(NSBundle.mainBundle.objectForInfoDictionaryKey("NSLocationWhenInUseUsageDescription")) {
                "iosApp/iosApp/Info.plist has no NSLocationWhenInUseUsageDescription, the phone cannot ask the reader about the place"
            }
        }
        val granted = if (status == kCLAuthorizationStatusNotDetermined) delegate.ask() else status
        if (granted != kCLAuthorizationStatusAuthorizedWhenInUse && granted != kCLAuthorizationStatusAuthorizedAlways) {
            // On iOS a no is final until the reader changes it in the settings of the phone, so the question is never shown again.
            return@withContext LocateResult.Failed(LocateProblem.PermissionBlocked)
        }
        val reading = withTimeoutOrNull(TIMEOUT_MILLIS) { delegate.read() }
        if (reading == null) LocateResult.Failed(LocateProblem.TimedOut) else LocateResult.Found(reading)
    }

    private companion object {
        const val TIMEOUT_MILLIS = 20_000L
    }
}

@OptIn(ExperimentalForeignApi::class)
private class PlaceDelegate : NSObject(), CLLocationManagerDelegateProtocol {
    private val manager = CLLocationManager().also { it.desiredAccuracy = kCLLocationAccuracyKilometer }
    private var authorization: CompletableDeferred<CLAuthorizationStatus>? = null
    private var reading: CompletableDeferred<Coordinates?>? = null

    init {
        manager.delegate = this
    }

    fun status(): CLAuthorizationStatus = manager.authorizationStatus

    /** Shows the question of the phone and waits for the answer. The phone also reports "not decided" when the delegate is attached and while the question is on screen, which is no answer. */
    suspend fun ask(): CLAuthorizationStatus {
        val pending = CompletableDeferred<CLAuthorizationStatus>()
        authorization = pending
        manager.requestWhenInUseAuthorization()
        return pending.await()
    }

    /** One reading, null when the phone could not give a place. */
    suspend fun read(): Coordinates? {
        val pending = CompletableDeferred<Coordinates?>()
        reading = pending
        manager.requestLocation()
        return pending.await()
    }

    override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) {
        val status = manager.authorizationStatus
        if (status == kCLAuthorizationStatusNotDetermined) return
        authorization?.complete(status)
        authorization = null
    }

    override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) {
        val location = didUpdateLocations.lastOrNull() as? CLLocation
        reading?.complete(location?.coordinate?.useContents { Coordinates(latitude, longitude) })
        reading = null
    }

    override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) {
        reading?.complete(null)
        reading = null
    }
}
