package com.example.quran.core.notifications

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

enum class NoticeDestination { PrayerTimes, Calendar, ActiveAdhan }

/** A notification tap waits for Ready and is consumed once, without rebuilding the reader's back stack. */
class NoticeNavigation {
    private val pending = Channel<NoticeDestination>(Channel.UNLIMITED)
    val incoming = pending.receiveAsFlow()

    fun open(destination: NoticeDestination) {
        check(pending.trySend(destination).isSuccess) { "The notice navigation channel is closed; cannot open $destination" }
    }
}
