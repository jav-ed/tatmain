package com.example.quran.feature.settings.about.news

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.example.quran.core.language.words.SettingsAboutNewsText
import com.example.quran.core.release.UpdateStore

/** The words of an update, the same in the notice on Home and on its line in About the app. They speak of the app, never of the Quran. */
internal fun updateReady(version: String) = SettingsAboutNewsText.updateReady(version)
internal val UPDATE_LINK: String get() = SettingsAboutNewsText.viewUpdate

/**
 * The newer published version this app knows of, or null. The GitHub build reads what its daily check found ([UpdateStore.waiting]); a test build never checks
 * and shows only the version it was started with ([updatePreview]); every other build has none. [githubVersion] is the installed version of a GitHub build, else null.
 */
@Composable
internal fun waitingUpdate(updatePreview: String?, githubVersion: String?, updates: UpdateStore): String? {
    updatePreview?.let { return it }
    val installed = githubVersion ?: return null
    val waiting by remember(updates, installed) { updates.waiting(installed) }.collectAsState(null)
    return waiting
}
