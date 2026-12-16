package com.example.quran.core.download.transfer

import okio.Path

/**
 * What the common code needs from the network: one address into one file. The only implementation that ships is [KtorFileFetcher]. It is an interface
 * so the transfer can be replaced (Project_Manag/Docs/Decisions/downloads.md says how) and so tests can serve files without a network.
 *
 * Cancelling the coroutine stops the transfer and leaves what arrived in [FetchRequest.target]. Anything else that goes wrong is a [DownloadFailure].
 */
interface FileFetcher {
    suspend fun fetch(request: FetchRequest): FetchResult
}

/**
 * [expectedBytes] bounds the response to the catalogue's size, or with [sizeIsHint] is only the catalogue's guess: the answer may then be any size up to [limitBytes],
 * and it is never continued (a body of unknown length cannot be told from a complete one, so a cut file is fetched again whole). [resumeFrom] is the number of bytes already in [target] from an earlier try, and [ifRange] the strong ETag that
 * the server gave for them: the server then continues the same file or, when it changed, sends it all again. [onStart] is told the validator
 * when the answer begins, so it can be kept next to the partial file before any byte arrives. [onBytes] is told how many bytes [target] holds.
 */
class FetchRequest(
    val url: String,
    val target: Path,
    val expectedBytes: Long,
    val resumeFrom: Long = 0,
    val ifRange: String? = null,
    /** Self-hosted fonts must never redirect a reader to an upstream font host. Other existing asset contracts retain their policy. */
    val allowRedirects: Boolean = true,
    val onStart: (validator: String?) -> Unit = {},
    val onBytes: (Long) -> Unit = {},
    /** Android binds these requests to its verified physical Wi-Fi network, with a separate connection pool and DNS. */
    val requiresWifi: Boolean = false,
    /** The size in [expectedBytes] is a guess, see [com.example.quran.core.download.model.PackFile.sizeIsHint]. */
    val sizeIsHint: Boolean = false,
    /** Told before the same request is sent again by itself (PacedFileFetcher), so the reader can be told why it waits. */
    val onRetry: (Retry) -> Unit = {},
    /** Called right before the request leaves, which may be a while after it was made: the permission of the connection is asked again there. */
    val beforeSend: () -> Unit = {},
) {
    init {
        require(expectedBytes > 0) { "A file transfer needs a positive catalogue size: url=$url, expected=$expectedBytes" }
        require(resumeFrom in 0 until expectedBytes) { "Transfer offset must be within the expected file: url=$url, offset=$resumeFrom, expected=$expectedBytes" }
        require(resumeFrom == 0L || isStrongEtag(ifRange)) { "Continuing a file requires its strong ETag: url=$url, offset=$resumeFrom, validator=$ifRange" }
        require(!sizeIsHint || resumeFrom == 0L) { "A file of unknown size is always fetched whole: url=$url, offset=$resumeFrom" }
    }

    /** The most the answer may hold: the catalogue's size, or for a guess a wide margin that only stops an answer without an end from filling the phone. */
    val limitBytes: Long get() = if (sizeIsHint) expectedBytes * HINT_LIMIT_FACTOR else expectedBytes

    /** The same request with other listeners or another route, for a fetcher around a fetcher. */
    fun copy(
        onStart: (validator: String?) -> Unit = this.onStart,
        onBytes: (Long) -> Unit = this.onBytes,
        requiresWifi: Boolean = this.requiresWifi,
        beforeSend: () -> Unit = this.beforeSend,
    ) = FetchRequest(url, target, expectedBytes, resumeFrom, ifRange, allowRedirects, onStart, onBytes, requiresWifi, sizeIsHint, onRetry, beforeSend)
}

internal const val HINT_LIMIT_FACTOR = 8L

/** [bytes] is the size of [FetchRequest.target] when the transfer ended, [resumed] says the server continued the old file instead of sending it again. */
class FetchResult(val bytes: Long, val resumed: Boolean)

/** Why a download did not happen. The words the reader sees are in InstallWords, never the message here. */
sealed class DownloadFailure(message: String, cause: Throwable? = null) : Exception(message, cause) {
    /** The phone could not reach the server. */
    class NoConnection(cause: Throwable? = null) : DownloadFailure("No connection", cause)

    /** The server did not answer in time. */
    class TimedOut(cause: Throwable? = null) : DownloadFailure("Timed out", cause)

    /** The server answered with a number that is not a file. */
    class ServerSaid(val code: Int) : DownloadFailure("The server answered $code")

    /** The phone has less free room than the pack needs. */
    class NoRoom(val neededBytes: Long) : DownloadFailure("Not enough room, $neededBytes bytes are needed")

    /**
     * What arrived is not the file this app knows: the provider changed it, or something changed it on the way. Nothing was installed.
     * [why] is the exact reason when a content check found it (which line, which surah); the reader never sees it, the log does.
     */
    class ChangedAtSource(val fileName: String, val why: String? = null) : DownloadFailure("$fileName is not the file this app knows" + (why?.let { ": $it" } ?: ""))

    /** Anything else, with what it was. */
    class Other(cause: Throwable) : DownloadFailure("The download failed: ${cause.message}", cause)
}
