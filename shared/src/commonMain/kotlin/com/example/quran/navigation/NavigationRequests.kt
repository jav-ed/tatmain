package com.example.quran.navigation

import com.example.quran.core.model.AyahRef
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/** Something outside the screens asks the back stack to open a place: the screens own the back stack, so the others ask and the screens do it. */
internal sealed interface NavigationRequest {
    /** The player went on to another surah: the reader shows it from its first ayah. */
    data class ReaderAt(val surah: Int) : NavigationRequest

    /** The player sheet asks for the reader at the ayah that plays (feature A20): the sheet can be opened over any screen. */
    data class ReaderAtAyah(val ref: AyahRef) : NavigationRequest

    /** The player sheet asks for the page of the reciters. */
    data object Reciters : NavigationRequest

    /** The player sheet asks for the downloads of the translation that is read aloud. */
    data class KeepTranslation(val voiceId: String) : NavigationRequest

    /** The player sheet asks for the list of all surahs, to choose another one from. */
    data object AllSurahs : NavigationRequest

    /** A link from outside the app (N9) that may name a place of the Quran. */
    data class Link(val text: String) : NavigationRequest

    /** A tap on a prayer/calendar notice while the app is already open. */
    data class Notice(val destination: com.example.quran.core.notifications.NoticeDestination) : NavigationRequest
}

/**
 * The requests to the back stack, in the order they were made and each taken once. They wait here until the screens collect them, so a request made while the screens are still
 * being built is not lost. Made once for the screens that are shown, and handed to whoever may ask.
 */
internal class NavigationRequests {
    private val channel = Channel<NavigationRequest>(Channel.UNLIMITED)

    /** The requests, for the one that owns the back stack. */
    val incoming: Flow<NavigationRequest> = channel.receiveAsFlow()

    fun ask(request: NavigationRequest) {
        // The channel has no limit and is never closed, so a refusal can only be a bug.
        channel.trySend(request).getOrThrow()
    }
}
