package com.example.quran.notifications

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.quran.core.notifications.NoticeAnswer
import kotlinx.coroutines.CompletableDeferred

/** One Android permission question, shared by prayer and calendar; channel checks belong to each service. */
class NoticeAccess(private val activity: ComponentActivity) {
    // The answer to the phone's question that is open now (Android 13 and newer).
    private var answer: CompletableDeferred<Boolean>? = null
    private val listeners = mutableListOf<() -> Unit>()
    private val question = activity.registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        answer?.complete(it)
        // A recreated activity can receive an older dialog's result without a waiting coroutine.
        listeners.forEach { changed -> changed() }
    }

    fun onResult(changed: () -> Unit) { listeners += changed }

    suspend fun ask(channelAllowed: () -> Boolean): NoticeAnswer {
        if (channelAllowed()) return NoticeAnswer.Allowed
        // Without the phone's question (before Android 13, or the permission is there and the reader switched notices or a channel off in the settings) only the settings help.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || hasPermission()) return NoticeAnswer.Blocked
        check(answer == null) { "A notice-permission question is already open; wait for the phone's answer before asking again" }
        val pending = CompletableDeferred<Boolean>()
        answer = pending
        try {
            question.launch(Manifest.permission.POST_NOTIFICATIONS)
            if (!pending.await()) {
                // After a first no the phone still shows its question next time (rationale), after a refusal for good it does not.
                return if (ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS)) NoticeAnswer.Denied else NoticeAnswer.Blocked
            }
            return if (channelAllowed()) NoticeAnswer.Allowed else NoticeAnswer.Blocked
        } finally { answer = null }
    }

    fun openSettings() {
        // The page of this app's notices exists from Android 8, before that the page of the app holds the switch.
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, activity.packageName)
        else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", activity.packageName, null))
        activity.startActivity(intent)
    }

    private fun hasPermission() = ContextCompat.checkSelfPermission(activity, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
}
