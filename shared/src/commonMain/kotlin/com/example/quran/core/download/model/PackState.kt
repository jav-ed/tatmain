package com.example.quran.core.download.model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.core.download.transfer.Retry

/** Where a running install is, as the screens show it. Every stage ends at a saved mark, so a stop in the middle loses nothing (see PackInstaller). */
sealed interface InstallProgress {
    /** The scene opened and the room is being checked. */
    data object Starting : InstallProgress

    /** A server that did not answer is asked again by itself. */
    data class TryingAgain(val retry: Retry) : InstallProgress

    /** [done] of [total] bytes of the whole pack are in, file number [fileNumber] of [fileCount] is arriving. */
    data class Fetching(val done: Long, val total: Long, val fileNumber: Int, val fileCount: Int) : InstallProgress

    /** Every file is held against the hash the build took from the manifest. */
    data class Checking(val fileNumber: Int, val fileCount: Int) : InstallProgress

    /** A kind that cannot be used as it arrives is made ready: step [step] of [steps], described in [words]. */
    data class Processing(val step: Int, val steps: Int, val words: String) : InstallProgress

    /** The files are moved to their places and the pack is marked ready. */
    data object Placing : InstallProgress
}

/** What the screens know about one pack. */
sealed interface PackState {
    /** Not on the phone. */
    data object NotYet : PackState

    /** In the queue for the next permitted network transfer or local preparation. */
    data object Waiting : PackState

    /** Already consented, held until the Wi-Fi-only policy allows the default connection. */
    data object WaitingForWifi : PackState

    /** One instance per attempt. Only the rows reading progress observe byte and verification updates. */
    class Working(progress: InstallProgress) : PackState {
        var progress by mutableStateOf(progress)
            internal set
    }

    /** Stopped by the reader or by the app closing, [keptBytes] of the files are kept and the install continues from them. */
    data class Paused(val keptBytes: Long) : PackState

    /** On the phone, checked, in place. */
    data object Ready : PackState

    /** It did not work: [failure] says why, [keptBytes] lets the reader explicitly discard a partial file before starting over. */
    data class Failed(val failure: DownloadFailure, val keptBytes: Long = 0, val hasRequest: Boolean = false) : PackState
}
