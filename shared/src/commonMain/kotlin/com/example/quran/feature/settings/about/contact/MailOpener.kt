package com.example.quran.feature.settings.about.contact

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalUriHandler
import com.example.quran.core.contact.MailDraft

/**
 * Opens a draft in the reader's own email app through the platform's link opener, and remembers whether the last try found no app to open it. "No email app" is a state the page says in words
 * and answers with the address to copy, like "no connection" in the downloads; it is not hidden and not a crash. Only the two failures the platform openers document are caught: Compose on
 * Android throws an IllegalArgumentException when no app handles the link, and the desktop opener an UnsupportedOperationException where the system has no such action. Anything else stops.
 */
@Stable
class MailOpener internal constructor(private val openLink: (String) -> Unit, private val lastTryFailed: MutableState<Boolean>) {
    val failed: Boolean get() = lastTryFailed.value

    fun open(draft: MailDraft) {
        val link = draft.link()
        lastTryFailed.value = try {
            openLink(link)
            false
        } catch (_: IllegalArgumentException) {
            true
        } catch (_: UnsupportedOperationException) {
            true
        }
    }
}

@Composable
fun rememberMailOpener(): MailOpener {
    val handler = LocalUriHandler.current
    // Saved, so that turning the phone does not take the notice away: the activity is made again, the result of the last try is not lost.
    val lastTryFailed = rememberSaveable { mutableStateOf(false) }
    return remember(handler) { MailOpener(handler::openUri, lastTryFailed) }
}
