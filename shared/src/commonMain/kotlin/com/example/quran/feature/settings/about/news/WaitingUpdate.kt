package com.example.quran.feature.settings.about.news

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.example.quran.PlatformServices
import com.example.quran.core.release.UpdateStore

/** The words of an update, the same in the notice on Home and on its line in About the app. They speak of the app, never of the Quran. */
internal fun updateReady(version: String) = "Tatmain $version is ready"
internal const val UPDATE_LINK = "View the update on GitHub"

/**
 * The newer published version this app knows of, or null. The GitHub build reads what its daily check found ([UpdateStore.waiting]); a test build never checks
 * and shows only the version it was started with ([PlatformServices.updatePreview]); every other build has none.
 */
@Composable
internal fun waitingUpdate(platform: PlatformServices, updates: UpdateStore): String? {
    platform.updatePreview?.let { return it }
    val installed = platform.githubVersion ?: return null
    val waiting by remember(updates, installed) { updates.waiting(installed) }.collectAsState(null)
    return waiting
}
