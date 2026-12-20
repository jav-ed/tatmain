package com.example.quran.adhan

import android.app.Activity
import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import com.example.quran.core.prayer.adhan.look.AdhanDisplay
import com.example.quran.core.prayer.adhan.look.AdhanDisplayAccess
import kotlinx.coroutines.flow.MutableStateFlow

internal fun Context.canShowAdhan(): Boolean =
    Build.VERSION.SDK_INT < 34 || getSystemService(NotificationManager::class.java).canUseFullScreenIntent()

class AndroidAdhanDisplay(private val activity: Activity) : AdhanDisplayAccess {
    private fun read() = AdhanDisplay(activity.canShowAdhan(), Settings.canDrawOverlays(activity))
    override val allowed = MutableStateFlow(read())

    fun refresh() { allowed.value = read() }

    override fun openLockSettings() {
        if (Build.VERSION.SDK_INT >= 34) open(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT)
    }

    override fun openOverAppsSettings() = open(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)

    private fun open(action: String) {
        val uri = Uri.fromParts("package", activity.packageName, null)
        try {
            activity.startActivity(Intent(action, uri))
        } catch (_: android.content.ActivityNotFoundException) {
            activity.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri))
        }
    }
}

internal fun Context.playerIntent(token: Long, locked: Boolean) =
    Intent(this, AdhanLockActivity::class.java).putExtra("token", token).putExtra("locked", locked)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

/** Android's user-granted background activity exception. No overlay window or foreground app lookup. */
internal fun Context.openOverApps(token: Long, display: AdhanDisplay): Boolean {
    if (!display.overApps || AdhanStatus.foreground || token != AdhanStatus.generation) return false
    if (!getSystemService(PowerManager::class.java).isInteractive ||
        getSystemService(KeyguardManager::class.java).isKeyguardLocked || !Settings.canDrawOverlays(this)) return false
    return try {
        startActivity(playerIntent(token, locked = false))
        true
    } catch (denied: SecurityException) {
        // Permission may have been withdrawn after the check. Playback still owns its notification.
        Log.w("AdhanPlayback", "Android refused to open the Adhan over other apps", denied)
        false
    }
}
